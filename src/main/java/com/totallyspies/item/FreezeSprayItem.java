package com.totallyspies.item;

import com.totallyspies.block.FreezeSprayBlock;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModParticles;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class FreezeSprayItem extends Item {
    private static final int SPRAY_COOLDOWN_TICKS = 40;
    private static final int FREEZE_DURATION_TICKS = 120;
    private static final double FREEZE_CONE_SPREAD = Math.tan(Math.toRadians(25.0D));
    private static final int CORE_MIST_PARTICLES = 28;
    private static final int OUTER_CLOUD_PARTICLES = 24;
    private static final int AMBIENT_FOG_PARTICLES = 12;
    private static final double SPRAY_RANGE = 5.5D;

    public FreezeSprayItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Freezes targets for 6 sec").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide) {
            spawnSnowflakeSpray(level, player, hand);
        } else {
            int affectedTargets = freezeTargets(player);
            int frozenWater = freezeWaterBlocks(player);
            player.displayClientMessage(Component.literal("Frozen targets: " + affectedTargets + " | Ice blocks: " + frozenWater), true);
            player.getCooldowns().addCooldown(this, SPRAY_COOLDOWN_TICKS);
            stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(hand));
        }

        level.playSound(null, player.blockPosition(), SoundEvents.POWDER_SNOW_PLACE, SoundSource.PLAYERS, 0.45F, 1.7F + level.random.nextFloat() * 0.25F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos placePos = context.getClickedPos();
        if (!level.getBlockState(placePos).canBeReplaced()) {
            placePos = placePos.relative(context.getClickedFace());
        }

        BlockState state = ModBlocks.FREEZE_SPRAY.get()
                .defaultBlockState()
                .setValue(FreezeSprayBlock.FACING, player.getDirection().getOpposite());

        if (!level.getBlockState(placePos).canBeReplaced() || !state.canSurvive(level, placePos)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            level.setBlock(placePos, state, Block.UPDATE_ALL);
            WoohpProtectionEvents.markPlayerPlaced(level, placePos);
            level.playSound(null, placePos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static int freezeTargets(Player player) {
        int affectedTargets = 0;
        Vec3 origin = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB area = player.getBoundingBox().inflate(SPRAY_RANGE);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target == player || !isInsideFreezeCone(origin, look, target)) {
                continue;
            }

            if (!player.hasLineOfSight(target)) {
                continue;
            }

            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + FREEZE_DURATION_TICKS));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FREEZE_DURATION_TICKS, 10));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, FREEZE_DURATION_TICKS, 1));
            affectedTargets++;
        }
        return affectedTargets;
    }

    private static boolean isInsideFreezeCone(Vec3 origin, Vec3 look, LivingEntity target) {
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        return isInsideFreezeCone(origin, look, targetCenter);
    }

    private static boolean isInsideFreezeCone(Vec3 origin, Vec3 look, Vec3 targetCenter) {
        Vec3 offset = targetCenter.subtract(origin);
        double forwardDistance = offset.dot(look);
        if (forwardDistance < 0.25D || forwardDistance > SPRAY_RANGE) {
            return false;
        }

        double perpendicularDistanceSqr = offset.lengthSqr() - forwardDistance * forwardDistance;
        double coneRadius = 0.45D + forwardDistance * FREEZE_CONE_SPREAD;
        return perpendicularDistanceSqr <= coneRadius * coneRadius;
    }

    private static int freezeWaterBlocks(Player player) {
        Level level = player.level();
        Vec3 origin = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        BlockPos playerPos = player.blockPosition();
        int radius = (int) Math.ceil(SPRAY_RANGE);
        int frozenBlocks = 0;

        for (BlockPos pos : BlockPos.betweenClosed(playerPos.offset(-radius, -radius, -radius), playerPos.offset(radius, radius, radius))) {
            if (WoohpProtectionEvents.isProtectedFromGadgets(level, pos, player)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(Blocks.WATER)) {
                continue;
            }

            Vec3 center = Vec3.atCenterOf(pos);
            if (!isInsideFreezeCone(origin, look, center) || !hasBlockLineOfSight(level, player, origin, center, pos)) {
                continue;
            }

            level.setBlock(pos, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
            level.levelEvent(2001, pos, Block.getId(Blocks.ICE.defaultBlockState()));
            frozenBlocks++;
        }

        return frozenBlocks;
    }

    private static boolean hasBlockLineOfSight(Level level, Player player, Vec3 origin, Vec3 target, BlockPos targetPos) {
        BlockHitResult hit = level.clip(new ClipContext(
                origin,
                target,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(targetPos) || hit.getDirection() == Direction.UP && hit.getBlockPos().below().equals(targetPos);
    }

    private static void spawnSnowflakeSpray(Level level, Player player, InteractionHand hand) {
        RandomSource random = player.getRandom();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-4D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(look).normalize();
        boolean rightHandedUse = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm() == HumanoidArm.RIGHT
                : player.getMainArm() == HumanoidArm.LEFT;
        double handSide = rightHandedUse ? 1.0D : -1.0D;
        Vec3 eye = player.getEyePosition();
        Vec3 nozzle = eye
                .add(look.scale(0.35D))
                .add(right.scale(handSide * 0.38D))
                .add(up.scale(-0.42D));
        BlockHitResult hit = level.clip(new ClipContext(
                eye,
                eye.add(look.scale(SPRAY_RANGE)),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 target = hit.getLocation();
        Vec3 aimDirection = target.subtract(nozzle);
        double clearDistance = aimDirection.length();
        if (clearDistance < 0.15D) {
            aimDirection = look;
            clearDistance = SPRAY_RANGE;
        } else {
            aimDirection = aimDirection.normalize();
            clearDistance = Math.max(0.15D, clearDistance - 0.15D);
        }
        spawnMistLayer(level, random, nozzle, aimDirection, right, up, clearDistance, CORE_MIST_PARTICLES, 0.9D, 0.16D, 0.030D, 0.052D);
        spawnMistLayer(level, random, nozzle, aimDirection, right, up, clearDistance, OUTER_CLOUD_PARTICLES, 0.65D, 0.36D, 0.012D, 0.028D);
        spawnMistLayer(level, random, nozzle, aimDirection, right, up, clearDistance, AMBIENT_FOG_PARTICLES, 0.45D, 0.52D, 0.002D, 0.010D);
    }

    private static void spawnMistLayer(
            Level level,
            RandomSource random,
            Vec3 nozzle,
            Vec3 aimDirection,
            Vec3 right,
            Vec3 up,
            double clearDistance,
            int particleCount,
            double forwardReach,
            double spreadScale,
            double minSpeed,
            double maxSpeed
    ) {
        for (int i = 0; i < particleCount; i++) {
            double progress = Math.pow(random.nextDouble(), forwardReach);
            double distance = clearDistance * progress;
            double coneRadius = 0.06D + distance * spreadScale;
            double sideOffset = clamp(random.nextGaussian() * coneRadius * 0.42D, -coneRadius, coneRadius);
            double upOffset = clamp(random.nextGaussian() * coneRadius * 0.36D, -coneRadius, coneRadius);
            Vec3 emitterVolume = aimDirection.scale(random.nextDouble() * 0.22D)
                    .add(right.scale(random.nextGaussian() * 0.055D))
                    .add(up.scale(random.nextGaussian() * 0.045D));
            Vec3 position = nozzle
                    .add(emitterVolume)
                    .add(aimDirection.scale(distance))
                    .add(right.scale(sideOffset))
                    .add(up.scale(upOffset));

            Vec3 sprayDirection = aimDirection
                    .add(right.scale(sideOffset * 0.04D))
                    .add(up.scale(upOffset * 0.035D))
                    .normalize();
            double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);
            Vec3 velocity = sprayDirection.scale(speed)
                    .add(right.scale(random.nextGaussian() * 0.004D))
                    .add(up.scale(random.nextGaussian() * 0.004D + 0.002D));

            level.addParticle(
                    ModParticles.SNOWFLAKE.get(),
                    position.x,
                    position.y,
                    position.z,
                    velocity.x,
                    velocity.y,
                    velocity.z
            );
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
