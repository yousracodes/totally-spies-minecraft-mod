package com.totallyspies.item;

import com.totallyspies.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class HairDryerItem extends Item {
    private static final double AIRFLOW_RANGE = 7.5D;
    private static final double AIRFLOW_SPREAD = Math.tan(Math.toRadians(18.0D));
    private static final double NOZZLE_RADIUS = 0.10D;
    private static final double BASE_ENTITY_PUSH = 0.105D;
    private static final int PARTICLES_PER_TICK = 9;
    private static final int DURABILITY_TICK_INTERVAL = 14;

    public HairDryerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (oldStack.getItem() == newStack.getItem() && oldStack.getDamageValue() != newStack.getDamageValue()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Projects a continuous stream of pressurized air").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.32F, 1.65F + level.random.nextFloat() * 0.12F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }

        AirflowFrame frame = createAirflowFrame(player);
        if (level.isClientSide) {
            spawnAirflowParticles(level, player.getRandom(), frame);
        } else {
            pushEntitiesInAirflow(player, frame);
            int usedTicks = getUseDuration(stack) - remainingUseDuration;
            if (usedTicks > 0 && usedTicks % DURABILITY_TICK_INTERVAL == 0 && !player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(player.getUsedItemHand()));
            }
            if (usedTicks % 9 == 0) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 0.18F, 1.8F + level.random.nextFloat() * 0.18F);
            }
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    private static void pushEntitiesInAirflow(Player player, AirflowFrame frame) {
        Level level = player.level();
        Vec3 end = frame.nozzle.add(frame.forward.scale(AIRFLOW_RANGE));
        AABB area = new AABB(frame.nozzle, end).inflate(AIRFLOW_RANGE * AIRFLOW_SPREAD + 1.0D);

        for (Entity target : level.getEntities(player, area, Entity::isAlive)) {
            if (target.isSpectator() || !isInsideAirflowCone(frame, target.getBoundingBox())) {
                continue;
            }

            Vec3 center = target.getBoundingBox().getCenter();
            Vec3 offset = center.subtract(frame.nozzle);
            double forwardDistance = clamp(offset.dot(frame.forward), 0.0D, AIRFLOW_RANGE);
            double distanceFactor = 1.0D - forwardDistance / AIRFLOW_RANGE;
            double sizeResistance = getSizeResistance(target);
            double strength = BASE_ENTITY_PUSH * (0.62D + distanceFactor * 1.55D) * sizeResistance;
            Vec3 turbulence = frame.right.scale((level.random.nextDouble() - 0.5D) * strength * 0.22D)
                    .add(frame.up.scale((level.random.nextDouble() - 0.5D) * strength * 0.14D));
            Vec3 push = frame.forward.scale(strength).add(turbulence);
            target.push(push.x, push.y, push.z);
            target.hasImpulse = true;
            if (target instanceof ItemEntity) {
                target.setDeltaMovement(target.getDeltaMovement().scale(0.985D));
            }
        }
    }

    private static boolean isInsideAirflowCone(AirflowFrame frame, AABB box) {
        Vec3 center = box.getCenter();
        Vec3 offset = center.subtract(frame.nozzle);
        double forwardDistance = offset.dot(frame.forward);
        if (forwardDistance < 0.05D || forwardDistance > AIRFLOW_RANGE) {
            return false;
        }

        double perpendicularDistanceSqr = Math.max(0.0D, offset.lengthSqr() - forwardDistance * forwardDistance);
        double coneRadius = NOZZLE_RADIUS + forwardDistance * AIRFLOW_SPREAD;
        double targetRadius = Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())) * 0.32D;
        return perpendicularDistanceSqr <= (coneRadius + targetRadius) * (coneRadius + targetRadius);
    }

    private static double getSizeResistance(Entity target) {
        if (target instanceof ItemEntity) {
            return 3.2D;
        }
        if (target instanceof Player) {
            return 0.72D;
        }

        AABB box = target.getBoundingBox();
        double footprint = Math.max(0.45D, box.getXsize() * box.getZsize());
        double height = Math.max(0.9D, box.getYsize());
        double bulk = footprint * height;
        return clamp(1.7D / Math.sqrt(bulk), 0.48D, 1.65D);
    }

    private static void spawnAirflowParticles(Level level, RandomSource random, AirflowFrame frame) {
        for (int i = 0; i < PARTICLES_PER_TICK; i++) {
            double progress = Math.pow(random.nextDouble(), 0.72D);
            double distance = 0.18D + progress * AIRFLOW_RANGE;
            double coneRadius = NOZZLE_RADIUS + distance * AIRFLOW_SPREAD;
            double edgeBias = Math.sqrt(random.nextDouble());
            double angle = random.nextDouble() * Math.PI * 2.0D + distance * 1.35D;
            double ring = coneRadius * edgeBias;
            double sideOffset = Math.cos(angle) * ring + random.nextGaussian() * coneRadius * 0.10D;
            double upOffset = Math.sin(angle) * ring * 0.72D + random.nextGaussian() * coneRadius * 0.08D;
            Vec3 position = frame.nozzle
                    .add(frame.forward.scale(distance + random.nextDouble() * 0.18D))
                    .add(frame.right.scale(sideOffset))
                    .add(frame.up.scale(upOffset));

            Vec3 outward = frame.right.scale(Math.cos(angle)).add(frame.up.scale(Math.sin(angle) * 0.72D));
            Vec3 velocity = frame.forward.scale(0.105D + random.nextDouble() * 0.085D)
                    .add(outward.scale(0.006D + progress * 0.012D))
                    .add(frame.right.scale(random.nextGaussian() * 0.006D))
                    .add(frame.up.scale(random.nextGaussian() * 0.004D));

            level.addParticle(
                    ModParticles.AIRFLOW.get(),
                    position.x,
                    position.y,
                    position.z,
                    velocity.x,
                    velocity.y,
                    velocity.z
            );
        }
    }

    private static AirflowFrame createAirflowFrame(Player player) {
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-5D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(forward).normalize();
        InteractionHand hand = player.getUsedItemHand();
        boolean rightHandedUse = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm() == HumanoidArm.RIGHT
                : player.getMainArm() == HumanoidArm.LEFT;
        double handSide = rightHandedUse ? 1.0D : -1.0D;
        Vec3 eye = player.getEyePosition();
        Vec3 nozzle = eye
                .add(forward.scale(0.52D))
                .add(right.scale(handSide * 0.30D))
                .add(up.scale(-0.34D));
        return new AirflowFrame(nozzle, forward, right, up);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record AirflowFrame(Vec3 nozzle, Vec3 forward, Vec3 right, Vec3 up) {
    }
}
