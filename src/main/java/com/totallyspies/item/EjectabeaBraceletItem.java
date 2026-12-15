package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.EjectabeaBraceletArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.EjectabeaMarbleEntity;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Ejectabea Bracelet: a gold wrist bracelet studded with glossy red beads.
 * Can be worn in the Curios "bracelet" slot (or chestplate fallback) and renders
 * as a 3D bracelet on the player's wrist both when worn and when held in hand.
 * Right-click while held in hand to release several red marbles onto the floor,
 * causing pursuing enemies to slip, fall, and lose their pursuit.
 */
public final class EjectabeaBraceletItem extends ArmorItem {
    public static final int MARBLE_COUNT = 8;
    public static final int COOLDOWN_TICKS = 40; // 2 seconds
    public static final int CREATIVE_COOLDOWN_TICKS = 8;
    public static final int MAX_DURABILITY = 64;

    private static final DustParticleOptions EJECT_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.14F, 0.20F), 0.65F);

    public EjectabeaBraceletItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.EJECTABEA_BRACELET.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.EJECTABEA_BRACELET.get())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean isHolding(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return entity.getMainHandItem().is(ModItems.EJECTABEA_BRACELET.get())
                || entity.getOffhandItem().is(ModItems.EJECTABEA_BRACELET.get());
    }

    public static boolean hasBraceletAvailable(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator()
                && (isHolding(entity) || isWearing(entity));
    }

    /**
     * Releases marbles from the player whether the bracelet is held in hand or worn in Curios/chestplate.
     */
    public static boolean tryReleaseFromPlayer(Player player) {
        if (!hasBraceletAvailable(player)
                || player.getCooldowns().isOnCooldown(ModItems.EJECTABEA_BRACELET.get())) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return true;
        }
        InteractionHand hand = InteractionHand.MAIN_HAND;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.EJECTABEA_BRACELET.get())) {
            if (player.getOffhandItem().is(ModItems.EJECTABEA_BRACELET.get())) {
                hand = InteractionHand.OFF_HAND;
                stack = player.getOffhandItem();
            } else {
                stack = getWornStack(player);
            }
        }
        if (stack.isEmpty()) {
            return false;
        }
        int released = releaseMarbles(serverLevel, player, hand, stack);
        if (released > 0) {
            player.swing(hand, true);
            return true;
        }
        return false;
    }

    /**
     * Releases a fan of glossy red marbles onto the floor from the player's wrist.
     * Returns the number of marbles spawned.
     */
    public static int releaseMarbles(ServerLevel level, Player player, InteractionHand hand, ItemStack stack) {
        if (player.isSpectator()
                || player.getCooldowns().isOnCooldown(ModItems.EJECTABEA_BRACELET.get())) {
            return 0;
        }

        Vec3 look = player.getLookAngle();
        // Keep vertical launch angle aimed toward the floor so marbles scatter across the ground
        Vec3 aimDir = new Vec3(look.x, Mth.clamp(look.y, -0.85D, 0.12D), look.z);
        if (aimDir.lengthSqr() < 1.0E-4D) {
            aimDir = Vec3.directionFromRotation(0.0F, player.getYRot());
        } else {
            aimDir = aimDir.normalize();
        }

        Vec3 horizontalForward = new Vec3(look.x, 0.0D, look.z);
        if (horizontalForward.lengthSqr() < 1.0E-4D) {
            horizontalForward = Vec3.directionFromRotation(0.0F, player.getYRot());
        } else {
            horizontalForward = horizontalForward.normalize();
        }
        Vec3 rightVec = new Vec3(-horizontalForward.z, 0.0D, horizontalForward.x);

        HumanoidArm activeArm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        double sideSign = activeArm == HumanoidArm.RIGHT ? 1.0D : -1.0D;

        Vec3 wristOrigin = player.getEyePosition()
                .add(horizontalForward.scale(0.42D))
                .add(rightVec.scale(sideSign * 0.24D))
                .add(0.0D, -0.40D, 0.0D);

        RandomSource random = player.getRandom();
        int spawned = 0;

        for (int i = 0; i < MARBLE_COUNT; i++) {
            float fraction = MARBLE_COUNT > 1 ? (float) i / (MARBLE_COUNT - 1) - 0.5F : 0.0F;
            float spreadRad = fraction * 1.15F + (random.nextFloat() - 0.5F) * 0.18F;
            float cos = Mth.cos(spreadRad);
            float sin = Mth.sin(spreadRad);

            double dirX = aimDir.x * cos - aimDir.z * sin;
            double dirZ = aimDir.x * sin + aimDir.z * cos;
            double speed = 0.26D + random.nextDouble() * 0.20D;
            double upPop = 0.06D + random.nextDouble() * 0.09D + Math.max(0.0D, aimDir.y * 0.15D);

            Vec3 spawnPos = wristOrigin.add(
                    (random.nextDouble() - 0.5D) * 0.18D,
                    (random.nextDouble() - 0.5D) * 0.08D,
                    (random.nextDouble() - 0.5D) * 0.18D
            );
            Vec3 velocity = new Vec3(dirX * speed, upPop, dirZ * speed)
                    .add(player.getDeltaMovement().scale(0.25D));

            EjectabeaMarbleEntity marble = new EjectabeaMarbleEntity(level, player, spawnPos, velocity);
            if (level.addFreshEntity(marble)) {
                spawned++;
            }
        }

        if (spawned == 0) {
            return 0;
        }

        level.sendParticles(EJECT_DUST,
                wristOrigin.x, wristOrigin.y, wristOrigin.z,
                8, 0.18D, 0.12D, 0.18D, 0.04D);
        level.playSound(null, wristOrigin.x, wristOrigin.y, wristOrigin.z,
                SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 0.45F, 1.85F);
        level.playSound(null, wristOrigin.x, wristOrigin.y, wristOrigin.z,
                SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.75F, 1.55F);

        int cooldown = player.getAbilities().instabuild ? CREATIVE_COOLDOWN_TICKS : COOLDOWN_TICKS;
        player.getCooldowns().addCooldown(ModItems.EJECTABEA_BRACELET.get(), cooldown);

        if (!player.getAbilities().instabuild && !stack.isEmpty()) {
            stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(hand));
        }

        return spawned;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        if (level instanceof ServerLevel serverLevel) {
            if (releaseMarbles(serverLevel, player, context.getHand(), context.getItemInHand()) <= 0) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Sneak-right-click in air equips the bracelet in the vanilla chestplate fallback slot
        if (player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            if (releaseMarbles(serverLevel, player, hand, stack) <= 0) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repairCandidate) {
        return repairCandidate.is(Items.GOLD_INGOT) || super.isValidRepairItem(toRepair, repairCandidate);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/ejectabea_bracelet.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(EjectabeaBraceletArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.ejectabea_bracelet.use")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.totallyspies.ejectabea_bracelet.slip")
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.totallyspies.ejectabea_bracelet.equip")
                .withStyle(ChatFormatting.GRAY));
    }
}
