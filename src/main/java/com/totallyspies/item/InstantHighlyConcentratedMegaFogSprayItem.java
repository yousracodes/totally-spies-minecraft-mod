package com.totallyspies.item;

import com.totallyspies.block.MegaFogSprayBlock;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.entity.MegaFogCloudEntity;
import com.totallyspies.gadget.MegaFogSprayEvents;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import com.totallyspies.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Instant Highly Concentrated Mega Fog Spray:
 * Releases a massive lingering smoke fog cloud that distracts hostile mobs and conceals the user
 * inside swirling smoke fog so other players in multiplayer see thick fog around you but cannot see you.
 */
public final class InstantHighlyConcentratedMegaFogSprayItem extends Item {
    public static final int MAX_DURABILITY = 12;
    public static final int COOLDOWN_TICKS = 80; // 4 seconds
    public static final int FOG_DURATION_TICKS = MegaFogCloudEntity.DEFAULT_LIFETIME_TICKS; // 10 seconds

    public InstantHighlyConcentratedMegaFogSprayItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide) {
            spawnInitialNozzleBurst(level, player, hand);
        } else {
            MegaFogCloudEntity cloud = new MegaFogCloudEntity(
                    level,
                    player,
                    player.position(),
                    MegaFogCloudEntity.DEFAULT_RADIUS,
                    FOG_DURATION_TICKS
            );
            level.addFreshEntity(cloud);

            player.addEffect(new MobEffectInstance(
                    ModEffects.MEGA_FOG_CONCEALMENT.get(),
                    FOG_DURATION_TICKS,
                    0,
                    false,
                    false,
                    true
            ));
            player.addEffect(new MobEffectInstance(
                    MobEffects.INVISIBILITY,
                    FOG_DURATION_TICKS,
                    0,
                    false,
                    false,
                    false
            ));

            if (player instanceof ServerPlayer serverPlayer) {
                MegaFogSprayEvents.syncConcealment(serverPlayer, true);
            }

            int distracted = cloud.distractNearbyHostileMobs();
            player.displayClientMessage(
                    Component.translatable("message.totallyspies.mega_fog_spray.deployed", FOG_DURATION_TICKS / 20, distracted)
                            .withStyle(ChatFormatting.AQUA),
                    true
            );

            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
        }

        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.85F, 1.35F);
        level.playSound(null, player.blockPosition(), SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 0.9F, 0.75F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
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

        BlockState state = ModBlocks.INSTANT_HIGHLY_CONCENTRATED_MEGA_FOG_SPRAY.get()
                .defaultBlockState()
                .setValue(MegaFogSprayBlock.FACING, player.getDirection().getOpposite());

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

    private static void spawnInitialNozzleBurst(Level level, Player player, InteractionHand hand) {
        RandomSource random = player.getRandom();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-4D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(look).normalize();
        boolean rightHanded = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm() == HumanoidArm.RIGHT
                : player.getMainArm() == HumanoidArm.LEFT;
        double side = rightHanded ? 1.0D : -1.0D;

        Vec3 nozzle = player.getEyePosition()
                .add(look.scale(0.45D))
                .add(right.scale(side * 0.34D))
                .add(up.scale(-0.28D));

        for (int i = 0; i < 36; i++) {
            double spreadX = (random.nextDouble() - 0.5D) * 0.42D;
            double spreadY = (random.nextDouble() - 0.35D) * 0.28D;
            double spreadZ = (random.nextDouble() - 0.5D) * 0.42D;
            Vec3 vel = look.scale(0.14D + random.nextDouble() * 0.20D).add(spreadX, spreadY, spreadZ);
            level.addParticle(ModParticles.MEGA_FOG.get(), true, nozzle.x, nozzle.y, nozzle.z, vel.x, vel.y, vel.z);
            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.CLOUD, true, nozzle.x, nozzle.y, nozzle.z, vel.x * 0.8D, vel.y * 0.8D, vel.z * 0.8D);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.instant_highly_concentrated_mega_fog_spray.use")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.instant_highly_concentrated_mega_fog_spray.distract")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.instant_highly_concentrated_mega_fog_spray.stealth")
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.totallyspies.instant_highly_concentrated_mega_fog_spray.place")
                .withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
