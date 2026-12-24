package com.totallyspies.blockentity;

import com.totallyspies.block.ButterflyBarretteBombBlock;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class ButterflyBarretteBombBlockEntity extends BlockEntity {
    public static final int DEFAULT_FUSE_TICKS = 60; // 3 seconds
    private static final double GLASS_BLAST_RADIUS = 4.0D;
    private static final double BLAST_DAMAGE_RADIUS = 4.5D;
    private static final float MAX_BLAST_DAMAGE = 12.0F;
    private static final float MIN_BLAST_DAMAGE = 4.0F;

    private static final DustParticleOptions PINK_SPARK_DUST =
            new DustParticleOptions(new Vector3f(0.98F, 0.13F, 0.69F), 1.0F);
    private static final DustParticleOptions AMBER_SPARK_DUST =
            new DustParticleOptions(new Vector3f(0.99F, 0.56F, 0.02F), 0.9F);

    private int fuseTicks = DEFAULT_FUSE_TICKS;
    @Nullable
    private UUID ownerId;

    public ButterflyBarretteBombBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUTTERFLY_BARRETTE_BOMB.get(), pos, state);
    }

    public void setOwner(@Nullable UUID ownerId) {
        this.ownerId = ownerId;
        setChanged();
    }

    public void setFuseTicks(int fuseTicks) {
        this.fuseTicks = Math.max(1, fuseTicks);
        setChanged();
    }

    public int getFuseTicks() {
        return fuseTicks;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ButterflyBarretteBombBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        be.fuseTicks--;
        be.setChanged();

        Vec3 center = getBombCenter(pos, state);

        if (be.fuseTicks <= 0) {
            be.detonate(serverLevel, pos, center);
            return;
        }

        // Visual countdown sparks & smoke
        if (be.fuseTicks % 3 == 0) {
            serverLevel.sendParticles(PINK_SPARK_DUST, center.x, center.y, center.z, 2, 0.12D, 0.12D, 0.12D, 0.01D);
            serverLevel.sendParticles(ParticleTypes.SMOKE, center.x, center.y, center.z, 1, 0.06D, 0.06D, 0.06D, 0.01D);
        }
        if (be.fuseTicks <= 20 && be.fuseTicks % 2 == 0) {
            serverLevel.sendParticles(AMBER_SPARK_DUST, center.x, center.y, center.z, 2, 0.15D, 0.15D, 0.15D, 0.02D);
        }

        // Accelerating countdown beeps
        if (shouldBeep(be.fuseTicks)) {
            float progress = 1.0F - (be.fuseTicks / (float) DEFAULT_FUSE_TICKS);
            float pitch = 1.25F + progress * 0.75F;
            serverLevel.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.65F, pitch);
        }
    }

    private static boolean shouldBeep(int remainingTicks) {
        if (remainingTicks > 30) {
            return remainingTicks % 15 == 0;
        }
        if (remainingTicks > 12) {
            return remainingTicks % 8 == 0;
        }
        return remainingTicks % 4 == 0;
    }

    private static Vec3 getBombCenter(BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(ButterflyBarretteBombBlock.FACING)
                ? state.getValue(ButterflyBarretteBombBlock.FACING)
                : Direction.NORTH;
        // Offset toward the attached surface so particles originate right on the barrette
        return Vec3.atCenterOf(pos).add(
                -facing.getStepX() * 0.35D,
                -facing.getStepY() * 0.35D,
                -facing.getStepZ() * 0.35D
        );
    }

    private void detonate(ServerLevel serverLevel, BlockPos pos, Vec3 center) {
        ServerPlayer owner = resolveOwner(serverLevel);

        // Remove the bomb block first so it doesn't interfere with blast effects
        serverLevel.removeBlock(pos, false);

        // Explosion sound and Totally Spies pink + flash particle burst
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.2F, 1.15F);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 8, 1.1D, 1.1D, 1.1D, 0.05D);
        serverLevel.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.sendParticles(PINK_SPARK_DUST, center.x, center.y, center.z, 36, 1.4D, 1.4D, 1.4D, 0.12D);
        serverLevel.sendParticles(AMBER_SPARK_DUST, center.x, center.y, center.z, 18, 1.1D, 1.1D, 1.1D, 0.10D);

        // Destroy ONLY non-WOOHP glass blocks/panes inside the blast radius
        if (TotallySpiesConfig.allowBlockBreaking() && !WoohpProtectionEvents.isWoohpDimension(serverLevel)) {
            shatterGlassInRadius(serverLevel, center, owner);
        }

        // Deal scaled explosion damage and knockback to mobs and players inside the blast radius
        damageEntitiesInRadius(serverLevel, center, owner);
    }

    private static void shatterGlassInRadius(ServerLevel level, Vec3 center, @Nullable ServerPlayer owner) {
        int r = (int) Math.ceil(GLASS_BLAST_RADIUS);
        BlockPos origin = BlockPos.containing(center);
        double radiusSq = GLASS_BLAST_RADIUS * GLASS_BLAST_RADIUS;

        for (BlockPos targetPos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (Vec3.atCenterOf(targetPos).distanceToSqr(center) > radiusSq) {
                continue;
            }
            if (WoohpProtectionEvents.isProtectedFromGadgets(level, targetPos, owner)) {
                continue;
            }
            BlockState targetState = level.getBlockState(targetPos);
            if (isGlassBlock(targetState)) {
                level.destroyBlock(targetPos, false, owner);
            }
        }
    }

    public static boolean isGlassBlock(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        return state.is(Tags.Blocks.GLASS)
                || state.is(Tags.Blocks.GLASS_PANES)
                || state.getBlock() instanceof AbstractGlassBlock
                || state.getBlock() instanceof StainedGlassPaneBlock
                || state.is(Blocks.GLASS_PANE)
                || state.is(Blocks.TINTED_GLASS);
    }

    private static void damageEntitiesInRadius(ServerLevel level, Vec3 center, @Nullable ServerPlayer owner) {
        AABB area = new AABB(center, center).inflate(BLAST_DAMAGE_RADIUS);
        double radiusSq = BLAST_DAMAGE_RADIUS * BLAST_DAMAGE_RADIUS;
        DamageSource source = owner != null
                ? level.damageSources().explosion(owner, owner)
                : level.damageSources().explosion(null, null);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && !entity.isSpectator());
        for (LivingEntity target : targets) {
            if (target instanceof Player player && player.getAbilities().invulnerable) {
                continue;
            }
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            double distSq = targetCenter.distanceToSqr(center);
            if (distSq > radiusSq) {
                continue;
            }
            double dist = Math.sqrt(distSq);
            double factor = 1.0D - (dist / BLAST_DAMAGE_RADIUS);
            float damage = (float) (MIN_BLAST_DAMAGE + (MAX_BLAST_DAMAGE - MIN_BLAST_DAMAGE) * factor);
            target.hurt(source, damage);

            Vec3 pushDir = targetCenter.subtract(center);
            if (pushDir.lengthSqr() < 1.0E-4D) {
                pushDir = new Vec3(0.0D, 1.0D, 0.0D);
            } else {
                pushDir = pushDir.normalize();
            }
            double strength = 0.45D + 0.55D * factor;
            target.push(pushDir.x * strength, Math.max(0.22D, pushDir.y * strength + 0.25D), pushDir.z * strength);
            target.hurtMarked = true;
        }
    }

    @Nullable
    private ServerPlayer resolveOwner(ServerLevel serverLevel) {
        if (ownerId == null || serverLevel.getServer() == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("FuseTicks", fuseTicks);
        if (ownerId != null) {
            tag.putUUID("OwnerId", ownerId);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuseTicks = tag.contains("FuseTicks") ? tag.getInt("FuseTicks") : DEFAULT_FUSE_TICKS;
        ownerId = tag.hasUUID("OwnerId") ? tag.getUUID("OwnerId") : null;
    }
}
