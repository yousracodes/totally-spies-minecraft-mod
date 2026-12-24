package com.totallyspies.item;

import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.registry.ModParticles;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.List;

public final class SonicDisintegratorBoomboxItem extends Item {
    private static final int COOLDOWN_TICKS = 35;
    private static final double EFFECT_DEPTH = 4.0D;
    private static final double EFFECT_HALF_WIDTH = 2.0D;
    private static final double KNOCKBACK_STRENGTH = 1.45D;
    private static final double[] RING_SPEEDS = {0.30D, 0.36D, 0.42D};

    public SonicDisintegratorBoomboxItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            WaveFrame frame = createWaveFrame(player);
            shatterGlass(serverLevel, player, frame);
            knockBackMobs(serverLevel, frame);
            spawnSoundwaves(serverLevel, frame);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.75F, 1.35F);

            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(hand));
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.sonic_disintegrator_boombox.wave")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.sonic_disintegrator_boombox.glass")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    private static void knockBackMobs(ServerLevel level, WaveFrame frame) {
        AABB searchArea = getSearchArea(frame);
        List<Mob> targets = level.getEntitiesOfClass(Mob.class, searchArea,
                target -> target.isAlive() && isInsideEffectVolume(frame, target.getBoundingBox().getCenter()));

        Vec3 push = frame.forward.scale(KNOCKBACK_STRENGTH).add(0.0D, 0.16D, 0.0D);
        for (Mob target : targets) {
            target.push(push.x, push.y, push.z);
            target.hurtMarked = true;
        }
    }

    private static void shatterGlass(ServerLevel level, Player player, WaveFrame frame) {
        if (!TotallySpiesConfig.allowBlockBreaking()) {
            return;
        }
        AABB searchArea = getSearchArea(frame);
        BlockPos min = BlockPos.containing(searchArea.minX, searchArea.minY, searchArea.minZ);
        BlockPos max = BlockPos.containing(searchArea.maxX, searchArea.maxY, searchArea.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (WoohpProtectionEvents.isProtectedFromGadgets(level, pos, player)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if ((!state.is(Tags.Blocks.GLASS) && !state.is(Tags.Blocks.GLASS_PANES))
                    || !isInsideEffectVolume(frame, Vec3.atCenterOf(pos))) {
                continue;
            }

            level.destroyBlock(pos, false, player);
        }
    }

    private static boolean isInsideEffectVolume(WaveFrame frame, Vec3 point) {
        Vec3 offset = point.subtract(frame.origin);
        double forwardDistance = offset.dot(frame.forward);
        return forwardDistance >= 0.0D
                && forwardDistance <= EFFECT_DEPTH
                && Math.abs(offset.dot(frame.right)) <= EFFECT_HALF_WIDTH
                && Math.abs(offset.dot(frame.up)) <= EFFECT_HALF_WIDTH;
    }

    private static AABB getSearchArea(WaveFrame frame) {
        Vec3 end = frame.origin.add(frame.forward.scale(EFFECT_DEPTH));
        AABB bounds = new AABB(frame.origin, frame.origin);
        for (double forwardOffset : new double[]{0.0D, EFFECT_DEPTH}) {
            for (double rightOffset : new double[]{-EFFECT_HALF_WIDTH, EFFECT_HALF_WIDTH}) {
                for (double upOffset : new double[]{-EFFECT_HALF_WIDTH, EFFECT_HALF_WIDTH}) {
                    Vec3 corner = frame.origin
                            .add(frame.forward.scale(forwardOffset))
                            .add(frame.right.scale(rightOffset))
                            .add(frame.up.scale(upOffset));
                    bounds = bounds.minmax(new AABB(corner, corner));
                }
            }
        }
        return bounds.minmax(new AABB(end, end));
    }

    private static void spawnSoundwaves(ServerLevel level, WaveFrame frame) {
        Vec3 position = frame.origin.add(frame.forward.scale(0.25D));
        for (double speed : RING_SPEEDS) {
            Vec3 velocity = frame.forward.scale(speed);
            level.sendParticles(ModParticles.SOUNDWAVE.get(),
                    position.x, position.y, position.z,
                    0, velocity.x, velocity.y, velocity.z, 1.0D);
        }
    }

    private static WaveFrame createWaveFrame(Player player) {
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-5D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(forward).normalize();
        Vec3 origin = player.getEyePosition().add(forward.scale(0.35D)).add(up.scale(-0.32D));
        return new WaveFrame(origin, forward, right, up);
    }

    private record WaveFrame(Vec3 origin, Vec3 forward, Vec3 right, Vec3 up) {
    }
}
