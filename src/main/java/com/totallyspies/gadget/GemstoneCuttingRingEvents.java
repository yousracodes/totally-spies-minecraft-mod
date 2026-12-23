package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.GemstoneCuttingRingItem;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gameplay for the Gemstone Cutting Ring.
 * <ul>
 *   <li><b>Diamond Cut</b> - bare hand (ring worn) or the held ring mines like a diamond pickaxe.</li>
 *   <li><b>Precision Facet</b> - ores cut with the ring have a chance to drop a second set of loot.</li>
 *   <li><b>Cutting Laser</b> - select the ring on the Gadget Wheel and hold C: a continuous purple laser
 *       gradually cuts through the block you aim at (diamond pickaxe speed, with crack overlay).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class GemstoneCuttingRingEvents {
    public static final float PRECISION_CHANCE = 0.20F;
    public static final double LASER_RANGE = 16.0D;
    /** If no laser tick arrives for this many ticks the beam is considered released. */
    private static final int LASER_TIMEOUT_TICKS = 6;
    /** Ticks of progress credited per client laser packet at most (client sends every 2 ticks). */
    private static final int MAX_TICKS_PER_PACKET = 4;

    private static final DustParticleOptions LASER_DUST = new DustParticleOptions(new Vector3f(0.70F, 0.25F, 1.0F), 0.9F);
    private static final DustParticleOptions SPARKLE_DUST = new DustParticleOptions(new Vector3f(0.92F, 0.75F, 1.0F), 0.8F);

    private static final Map<UUID, LaserState> LASERS = new HashMap<>();

    private GemstoneCuttingRingEvents() {
    }

    private static final class LaserState {
        BlockPos target;
        float progress;
        int lastStage = -1;
        long lastTick = -1L;
    }

    @SubscribeEvent
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        if (event.canHarvest()) {
            return;
        }
        if (!GemstoneCuttingRingItem.getCuttingStack(event.getEntity()).isEmpty()
                && GemstoneCuttingRingItem.canCut(event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (GemstoneCuttingRingItem.getCuttingStack(event.getEntity()).isEmpty()) {
            return;
        }
        if (event.getState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            event.setNewSpeed(event.getNewSpeed() * GemstoneCuttingRingItem.CUT_SPEED);
        }
    }

    /** Runs last so protection/other mods have already had a chance to cancel the break. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer serverPlayer) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ItemStack ring = GemstoneCuttingRingItem.getCuttingStack(serverPlayer);
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (ring.isEmpty() || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return;
        }

        if (!serverPlayer.isCreative() && state.is(Tags.Blocks.ORES) && GemstoneCuttingRingItem.canCut(state)
                && level.random.nextFloat() < PRECISION_CHANCE) {
            precisionFacet(level, serverPlayer, pos, state);
        }

        if (state.getDestroySpeed(level, pos) != 0.0F) {
            ring.hurtAndBreak(1, serverPlayer, p -> p.level().playSound(null, p.blockPosition(),
                    SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F));
        }
    }

    private static void precisionFacet(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, player, ItemStack.EMPTY)) {
            Block.popResource(level, pos, drop);
        }
        level.sendParticles(SPARKLE_DUST, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                14, 0.35D, 0.35D, 0.35D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                4, 0.25D, 0.25D, 0.25D, 0.02D);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.5F);
    }

    /**
     * One tick of the continuous cutting laser (sent by the client every 2 ticks while C is held).
     * Accumulates mining progress on the aimed block at diamond-pickaxe speed and breaks it when full.
     */
    public static void laserTick(ServerPlayer player) {
        if (!GemstoneCuttingRingItem.isWearing(player)) {
            stopLaser(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        LaserState laser = LASERS.computeIfAbsent(player.getUUID(), id -> new LaserState());
        int elapsed = laser.lastTick < 0 ? 2 : (int) Math.max(1, Math.min(MAX_TICKS_PER_PACKET, now - laser.lastTick));
        laser.lastTick = now;

        Vec3 eye = player.getEyePosition();
        Vec3 aimEnd = eye.add(player.getLookAngle().scale(LASER_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, aimEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            resetTarget(level, player, laser);
            playHum(level, player, now);
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Vec3 hitLoc = hit.getLocation();
        if (!pos.equals(laser.target)) {
            resetTarget(level, player, laser);
            laser.target = pos;
        }
        playHum(level, player, now);

        float hardness = state.getDestroySpeed(level, pos);
        boolean cuttable = GemstoneCuttingRingItem.canCut(state)
                && hardness >= 0.0F
                && !WoohpProtectionEvents.isProtectedFromGadgets(level, pos, player);
        if (!cuttable) {
            // Beam glances off: sparks, no progress
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitLoc.x, hitLoc.y, hitLoc.z, 3, 0.08D, 0.08D, 0.08D, 0.05D);
            if (laser.lastStage >= 0) {
                level.destroyBlockProgress(crackId(player), pos, -1);
                laser.lastStage = -1;
            }
            laser.progress = 0.0F;
            return;
        }

        // Diamond pickaxe with the correct tool: speed / hardness / 30 per tick
        float perTick = hardness <= 0.0F ? 1.0F : GemstoneCuttingRingItem.CUT_SPEED / hardness / 30.0F;
        laser.progress += perTick * elapsed;

        level.sendParticles(LASER_DUST, hitLoc.x, hitLoc.y, hitLoc.z, 3, 0.06D, 0.06D, 0.06D, 0.0D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), hitLoc.x, hitLoc.y, hitLoc.z,
                2, 0.1D, 0.1D, 0.1D, 0.05D);
        if (now % 4 == 0) {
            level.playSound(null, pos, state.getSoundType(level, pos, player).getHitSound(), SoundSource.BLOCKS, 0.5F, 1.2F);
        }

        if (laser.progress >= 1.0F) {
            level.destroyBlockProgress(crackId(player), pos, -1);
            laser.lastStage = -1;
            laser.progress = 0.0F;
            laser.target = null;
            cutBlock(level, player, pos, state);
        } else {
            int stage = (int) (laser.progress * 10.0F);
            if (stage != laser.lastStage) {
                level.destroyBlockProgress(crackId(player), pos, stage);
                laser.lastStage = stage;
            }
        }
    }

    /** Breaks the block as if mined by the ring (fires BreakEvent, drops loot and XP, damages the ring). */
    private static void cutBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        GemstoneCuttingRingItem.LASER_CUTTING.set(Boolean.TRUE);
        try {
            int exp = ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos);
            if (exp == -1) {
                return;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            boolean removed = state.onDestroyedByPlayer(level, pos, player, !player.isCreative(), level.getFluidState(pos));
            if (!removed) {
                return;
            }
            state.getBlock().destroy(level, pos, state);
            // The breaking player is excluded from vanilla break particles; send them their own
            player.connection.send(new ClientboundLevelEventPacket(2001, pos, Block.getId(state), false));
            if (!player.isCreative()) {
                state.getBlock().playerDestroy(level, player, pos, state, blockEntity, ItemStack.EMPTY);
                if (exp > 0) {
                    state.getBlock().popExperience(level, pos, exp);
                }
            }
        } finally {
            GemstoneCuttingRingItem.LASER_CUTTING.set(Boolean.FALSE);
        }
    }

    private static void playHum(ServerLevel level, ServerPlayer player, long now) {
        if (now % 10 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.7F, 1.9F);
        }
        if (now % 16 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.35F, 1.7F);
        }
    }

    private static void resetTarget(ServerLevel level, ServerPlayer player, LaserState laser) {
        if (laser.target != null && laser.lastStage >= 0) {
            level.destroyBlockProgress(crackId(player), laser.target, -1);
        }
        laser.target = null;
        laser.progress = 0.0F;
        laser.lastStage = -1;
    }

    private static void stopLaser(ServerPlayer player) {
        LaserState laser = LASERS.remove(player.getUUID());
        if (laser != null) {
            resetTarget(player.serverLevel(), player, laser);
        }
    }

    /** Separate crack-overlay id so it never clashes with the player's normal mining (which uses their entity id). */
    private static int crackId(Player player) {
        return -1 - player.getId();
    }

    /** Releases the beam (clears the crack overlay) once the client stops sending laser ticks. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        LaserState laser = LASERS.get(player.getUUID());
        if (laser != null && player.level().getGameTime() - laser.lastTick > LASER_TIMEOUT_TICKS) {
            stopLaser(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopLaser(player);
        }
    }

    /** Client-side end point of the beam, also used by the renderer. */
    public static Vec3 getLaserEnd(Level level, Player player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 aimEnd = eye.add(player.getViewVector(partialTick).scale(LASER_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, aimEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : aimEnd;
    }
}
