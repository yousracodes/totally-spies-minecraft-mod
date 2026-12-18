package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.MissionService;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Classic Totally Spies-style surprise WOOHPing:
 * 1. First-time recruitment: after 60 seconds of play time in the world, the first time the player
 *    opens a Crafting Table, Chest, or Door in the Overworld, a guaranteed one-time WOOHP suction
 *    chute pulls them straight into Jerry's Office (Floor 2) and hands them a starter Compowder.
 * 2. Ongoing dispatches: once recruited, when On Duty and Jerry has a new mission waiting,
 *    interacting with everyday Overworld blocks has a low chance to open a hidden WOOHP chute
 *    and suck the agent straight into WOOHP Headquarters.
 * Never triggers while on Vacation Mode, in combat, sneaking, or during an active mission.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpSurpriseEvents {
    private static final int FIRST_WOOHP_DELAY_TICKS = 1200; // 60 seconds of play time
    private static final float SURPRISE_CHANCE = 0.08F; // 8% chance when a mission is waiting
    private static final long SURPRISE_COOLDOWN_TICKS = 6000L; // 5 minutes between surprise WOOHPs
    private static final int COMBAT_LOCK_TICKS = 60; // 3 seconds

    private static final String FIRST_WOOHP_JERRY_LINE =
            "WHOOSH! A hidden WOOHP chute sucked you straight into Jerry's Office! Jerry: \"Welcome to WOOHP, agent! Here is your Compowder — use it anytime to beam back to the field or return to HQ.\"";

    private static final String[] JERRY_LINES = {
            "WHOOSH! A hidden WOOHP chute opened up! Jerry: \"Sorry for the sudden drop-in, agent — we have a situation!\"",
            "SCHLURP! You just got WOOHPed! Jerry: \"Ah, right on time! Head up to Floor 2 for your mission briefing.\"",
            "WHOOSH! The block gave way into a secret WOOHP tube! Jerry: \"No time to explain — a new mission awaits!\""
    };

    private WoohpSurpriseEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        if (player.isSpectator() || player.isShiftKeyDown() || player.isPassenger() || player.isSleeping()) {
            return;
        }

        BlockState state = level.getBlockState(event.getPos());
        if (!isEverydayBlock(state)) {
            return;
        }

        if (isInCombat(player)) {
            return;
        }

        AgentData data = AgentDataHelper.get(player).orElse(null);
        if (data == null || !data.isSpyAgentEnabled()) {
            return;
        }

        long now = level.getGameTime();

        // 1. Guaranteed one-time first WOOHP suction into Jerry's Office after 60s of play time
        if (!data.isFirstWoohpCompleted()) {
            if (!isFirstWoohpTriggerBlock(state)) {
                return;
            }
            int playTimeTicks = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
            if (playTimeTicks < FIRST_WOOHP_DELAY_TICKS) {
                return;
            }

            event.setCanceled(true);
            spawnSuctionVortex(level, event.getPos(), player);

            if (WoohpTeleportService.executeTeleport(player, false, true)) {
                data.setFirstWoohpCompleted(true);
                data.setLastSurpriseWoohpTick(now);
                data.setPendingJerryCall(true);
                giveStarterCompowderIfMissing(player);
                player.sendSystemMessage(Component.literal(FIRST_WOOHP_JERRY_LINE).withStyle(ChatFormatting.LIGHT_PURPLE));
                AgentDataSync.sync(player, data);
            }
            return;
        }

        // 2. Ongoing surprise-WOOHP when a new mission briefing is waiting
        if (data.hasActiveMission() || MissionService.nextAvailableMission(data).isEmpty()) {
            return;
        }

        long lastTrigger = data.getLastSurpriseWoohpTick();
        if (lastTrigger > 0L && (now - lastTrigger) < SURPRISE_COOLDOWN_TICKS) {
            return;
        }

        if (player.getRandom().nextFloat() >= SURPRISE_CHANCE) {
            return;
        }

        // Trigger the surprise WOOHP suction!
        event.setCanceled(true);
        data.setLastSurpriseWoohpTick(now);
        data.setPendingJerryCall(true);

        spawnSuctionVortex(level, event.getPos(), player);

        if (WoohpTeleportService.executeTeleport(player, false)) {
            String line = JERRY_LINES[player.getRandom().nextInt(JERRY_LINES.length)];
            player.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.LIGHT_PURPLE));
            AgentDataSync.sync(player, data);
        }
    }

    private static boolean isInCombat(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        int lastHurt = player.getLastHurtByMobTimestamp();
        int ticksSinceHurt = player.tickCount - lastHurt;
        return lastHurt > 0
                && ticksSinceHurt >= 0
                && ticksSinceHurt < COMBAT_LOCK_TICKS
                && player.getLastHurtByMob() != null
                && player.getLastHurtByMob().isAlive()
                && player.getLastHurtByMob().level() == player.level();
    }

    private static boolean isFirstWoohpTriggerBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CraftingTableBlock
                || block instanceof ChestBlock
                || block instanceof DoorBlock;
    }

    private static void giveStarterCompowderIfMissing(ServerPlayer player) {
        if (WoohpTeleportService.hasCompowder(player)) {
            return;
        }
        ItemStack compowder = new ItemStack(ModItems.COMPOWDER.get());
        if (!player.getInventory().add(compowder)) {
            player.drop(compowder, false);
        }
    }

    private static boolean isEverydayBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof ChestBlock
                || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock
                || block instanceof EnderChestBlock
                || block instanceof CraftingTableBlock
                || block instanceof AbstractFurnaceBlock
                || block instanceof AnvilBlock
                || block instanceof GrindstoneBlock
                || block instanceof StonecutterBlock
                || block instanceof LoomBlock
                || block instanceof CartographyTableBlock
                || block instanceof SmithingTableBlock
                || block instanceof BrewingStandBlock
                || block instanceof EnchantmentTableBlock
                || block instanceof BedBlock
                || block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof NoteBlock
                || block instanceof JukeboxBlock
                || block instanceof BellBlock
                || block instanceof LecternBlock
                || block instanceof ComposterBlock;
    }

    private static void spawnSuctionVortex(ServerLevel level, BlockPos clickedPos, ServerPlayer player) {
        double bx = clickedPos.getX() + 0.5D;
        double by = clickedPos.getY() + 0.5D;
        double bz = clickedPos.getZ() + 0.5D;

        level.playSound(null, clickedPos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.9F, 1.5F);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85F, 1.6F);

        for (int i = 0; i < 20; i++) {
            double angle = (Math.PI * 2.0D * i) / 20.0D;
            double radius = 0.55D;
            level.sendParticles(ParticleTypes.CLOUD,
                    bx + Math.cos(angle) * radius,
                    by + (i * 0.08D),
                    bz + Math.sin(angle) * radius,
                    1, 0.0D, 0.12D, 0.0D, 0.03D);
            level.sendParticles(ParticleTypes.END_ROD,
                    player.getX() + Math.cos(angle) * 0.6D,
                    player.getY() + (i * 0.12D),
                    player.getZ() + Math.sin(angle) * 0.6D,
                    1, 0.0D, 0.15D, 0.0D, 0.02D);
        }
    }
}
