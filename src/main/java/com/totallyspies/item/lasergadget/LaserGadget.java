package com.totallyspies.item.lasergadget;

import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;
import java.util.Optional;

public interface LaserGadget {
    default double laserRange(ItemStack stack) {
        return 24.0D;
    }

    default float laserDamage(ItemStack stack) {
        return 2.0F;
    }

    default int laserTickRate(ItemStack stack) {
        return 4;
    }

    default void fireLaser(Level level, Player player, ItemStack stack) {
        if (level.isClientSide || player.tickCount % laserTickRate(stack) != 0) {
            return;
        }

        Vec3 aimStart = player.getEyePosition();
        Vec3 aimEnd = aimStart.add(player.getLookAngle().scale(laserRange(stack)));
        BlockHitResult blockHit = level.clip(new ClipContext(aimStart, aimEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitLocation = blockHit.getType() == HitResult.Type.MISS ? aimEnd : blockHit.getLocation();

        Optional<EntityHitResult> entityHit = findEntityHit(level, player, aimStart, hitLocation);
        if (entityHit.isPresent()) {
            Entity target = entityHit.get().getEntity();
            target.hurt(player.damageSources().indirectMagic(player, player), laserDamage(stack));
            hitLocation = entityHit.get().getLocation();
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            breakGlassBlock(level, blockHit.getBlockPos(), player);
        }

        stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(player.getUsedItemHand()));
    }

    default Vec3 getLaserStart(Player player) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 worldUp = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = look.cross(worldUp);
        if (right.lengthSqr() < 0.0001D) {
            double yaw = Math.toRadians(player.getYRot());
            right = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        } else {
            right = right.normalize();
        }

        InteractionHand usedHand = player.getUsedItemHand();
        boolean mainArmRight = player.getMainArm() == HumanoidArm.RIGHT;
        double handSide = usedHand == InteractionHand.MAIN_HAND
                ? (mainArmRight ? 1.0D : -1.0D)
                : (mainArmRight ? -1.0D : 1.0D);

        Vec3 viewUp = right.cross(look).normalize();
        return player.getEyePosition()
                .add(look.scale(0.42D))
                .add(right.scale(0.82D * handSide))
                .subtract(viewUp.scale(0.66D));
    }

    default Vec3 getLaserEnd(Level level, Player player, ItemStack stack) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(laserRange(stack)));
        BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitLocation = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();
        return findEntityHit(level, player, start, hitLocation)
                .map(EntityHitResult::getLocation)
                .orElse(hitLocation);
    }

    default Optional<EntityHitResult> findEntityHit(Level level, Player player, Vec3 start, Vec3 end) {
        AABB searchBox = player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0D);
        return level.getEntities(player, searchBox, entity -> entity instanceof LivingEntity && entity.isAlive() && entity.isPickable())
                .stream()
                .map(entity -> entity.getBoundingBox().inflate(0.3D).clip(start, end)
                        .map(hit -> new EntityHitResult(entity, hit)))
                .flatMap(Optional::stream)
                .min(Comparator.comparingDouble(hit -> hit.getLocation().distanceToSqr(start)));
    }

    private void breakGlassBlock(Level level, BlockPos blockPos, Player player) {
        if (!TotallySpiesConfig.allowBlockBreaking()
                || WoohpProtectionEvents.isProtectedFromGadgets(level, blockPos, player)) {
            return;
        }
        BlockState state = level.getBlockState(blockPos);
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (blockId == null || !blockId.getPath().contains("glass")) {
            return;
        }
        level.destroyBlock(blockPos, true, player);
    }
}
