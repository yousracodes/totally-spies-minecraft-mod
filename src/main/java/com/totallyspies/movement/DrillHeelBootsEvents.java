package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.DrillHeelBootsItem;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class DrillHeelBootsEvents {
    private static final ItemStack IRON_PICKAXE = new ItemStack(Items.IRON_PICKAXE);
    private static final Map<UUID, MiningProgress> ACTIVE_MINING = new HashMap<>();

    private DrillHeelBootsEvents() {
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            tick(player);
        }
    }

    @SubscribeEvent
    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            reset(player);
        }
    }

    static void tick(ServerPlayer player) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!canDrill(player, boots)) {
            reset(player);
            return;
        }

        ServerLevel level = player.serverLevel();
        BlockPos target = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 0.05D, player.getZ());
        BlockState state = level.getBlockState(target);
        float perTick = destroyProgress(state, level, target);
        if (state.isAir() || perTick <= 0.0F || !level.mayInteract(player, target)
                || WoohpProtectionEvents.isProtectedFromGadgets(level, target, player)
                || state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) {
            reset(player);
            return;
        }

        MiningProgress mining = ACTIVE_MINING.get(player.getUUID());
        if (mining == null || !mining.pos.equals(target) || mining.state != state) {
            reset(player);
            state.attack(level, target, player);
            mining = new MiningProgress(level, target, state);
            ACTIVE_MINING.put(player.getUUID(), mining);
        }

        mining.progress += perTick;
        int stage = Math.min(9, (int) (mining.progress * 10.0F));
        if (stage != mining.lastStage) {
            level.destroyBlockProgress(player.getId(), target, stage);
            mining.lastStage = stage;
        }
        if (mining.progress >= 1.0F) {
            level.destroyBlockProgress(player.getId(), target, -1);
            ACTIVE_MINING.remove(player.getUUID());
            breakBlock(player, boots, target, state);
        }
    }

    static float destroyProgress(BlockState state, BlockGetter level, BlockPos pos) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F) {
            return 0.0F;
        }
        boolean canHarvest = canHarvest(state);
        return IRON_PICKAXE.getDestroySpeed(state) / hardness / (canHarvest ? 30.0F : 100.0F);
    }

    static boolean canHarvest(BlockState state) {
        return !state.requiresCorrectToolForDrops() || IRON_PICKAXE.isCorrectToolForDrops(state);
    }

    private static boolean canDrill(ServerPlayer player, ItemStack boots) {
        return boots.getItem() instanceof DrillHeelBootsItem
                && !boots.isEmpty()
                && player.isShiftKeyDown()
                && player.onGround()
                && player.isAlive()
                && !player.isSpectator()
                && !player.isPassenger()
                && !player.getAbilities().flying
                && !player.isFallFlying();
    }

    private static void breakBlock(ServerPlayer player, ItemStack boots, BlockPos pos, BlockState expectedState) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state != expectedState) {
            return;
        }

        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
        event.setExpToDrop(state.getExpDrop(level, level.random, pos, 0, 0));
        if (MinecraftForge.EVENT_BUS.post(event)) {
            return;
        }

        boolean canHarvest = canHarvest(state);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!state.onDestroyedByPlayer(level, pos, player, canHarvest, level.getFluidState(pos))) {
            return;
        }
        state.getBlock().destroy(level, pos, state);
        level.levelEvent(player, 2001, pos, Block.getId(state));

        player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        player.causeFoodExhaustion(0.005F);
        if (canHarvest) {
            if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
                for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, player, IRON_PICKAXE)) {
                    if (!player.getInventory().add(drop) && !drop.isEmpty()) {
                        player.drop(drop, false);
                    }
                }
            }
            state.spawnAfterBreak(level, pos, IRON_PICKAXE, false);
        }
        if (event.getExpToDrop() > 0) {
            state.getBlock().popExperience(level, pos, event.getExpToDrop());
        }

        boots.hurtAndBreak(1, player, wearer -> wearer.broadcastBreakEvent(EquipmentSlot.FEET));
    }

    private static void reset(ServerPlayer player) {
        MiningProgress mining = ACTIVE_MINING.remove(player.getUUID());
        if (mining != null) {
            mining.level.destroyBlockProgress(player.getId(), mining.pos, -1);
        }
    }

    private static final class MiningProgress {
        private final ServerLevel level;
        private final BlockPos pos;
        private final BlockState state;
        private float progress;
        private int lastStage = -1;

        private MiningProgress(ServerLevel level, BlockPos pos, BlockState state) {
            this.level = level;
            this.pos = pos.immutable();
            this.state = state;
        }
    }
}
