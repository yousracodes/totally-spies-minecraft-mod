package com.totallyspies.item.lasergadget;

import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.registry.ModItems;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Butterfly Laser Emitting Pendant: wearable in the Curios head slot (or helmet slot) like the
 * Butterfly Barrette Bomb, and fires a continuous red cutting laser like the Laser Lipstick
 * both when held and via the Gadget Wheel while worn.
 */
public class ButterflyLaserEmittingPendantItem extends Item implements Equipable, LaserGadget {
    public static final int MAX_DURABILITY = 1500;

    public ButterflyLaserEmittingPendantItem(Properties properties) {
        super(properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.BUTTERFLY_LASER_EMITTING_PENDANT.get())) {
            return head;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.BUTTERFLY_LASER_EMITTING_PENDANT.get())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean hasPendantAvailable(Player player) {
        return !getWornStack(player).isEmpty();
    }

    public static void fireWornLaserPulse(ServerPlayer player) {
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty() || !(worn.getItem() instanceof ButterflyLaserEmittingPendantItem pendant)) {
            return;
        }
        Level level = player.level();
        Vec3 aimStart = player.getEyePosition();
        Vec3 aimEnd = aimStart.add(player.getLookAngle().scale(pendant.laserRange(worn)));
        BlockHitResult blockHit = level.clip(new ClipContext(
                aimStart, aimEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitLocation = blockHit.getType() == HitResult.Type.MISS ? aimEnd : blockHit.getLocation();

        Optional<EntityHitResult> entityHit = pendant.findEntityHit(level, player, aimStart, hitLocation);
        if (entityHit.isPresent()) {
            Entity target = entityHit.get().getEntity();
            target.hurt(player.damageSources().indirectMagic(player, player), pendant.laserDamage(worn));
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos blockPos = blockHit.getBlockPos();
            if (TotallySpiesConfig.allowBlockBreaking()
                    && !WoohpProtectionEvents.isProtectedFromGadgets(level, blockPos, player)) {
                BlockState state = level.getBlockState(blockPos);
                ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
                if (blockId != null && blockId.getPath().contains("glass")) {
                    level.destroyBlock(blockPos, true, player);
                }
            }
        }

        worn.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(EquipmentSlot.HEAD));
    }

    public static Vec3 getHeadLaserStart(Player player) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 worldUp = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = look.cross(worldUp);
        if (right.lengthSqr() < 0.0001D) {
            double yaw = Math.toRadians(player.getYRot());
            right = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        } else {
            right = right.normalize();
        }
        Vec3 viewUp = right.cross(look).normalize();
        // Matches the side-of-hair clip position of the head display transform
        return player.getEyePosition()
                .add(look.scale(0.24D))
                .subtract(right.scale(0.24D))
                .add(viewUp.scale(0.14D));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (oldStack.getItem() == newStack.getItem() && oldStack.getDamageValue() != newStack.getDamageValue()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
            if (currentHead.isEmpty()) {
                if (!level.isClientSide) {
                    player.setItemSlot(EquipmentSlot.HEAD, stack.copyWithCount(1));
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    level.playSound(null, player.blockPosition(), getEquipSound(), SoundSource.PLAYERS, 0.8F, 1.25F);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (!currentHead.is(this)) {
                return swapWithEquipmentSlot(this, level, player, hand);
            }
            return InteractionResultHolder.pass(stack);
        }

        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.45F, 1.8F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (livingEntity instanceof Player player) {
            fireLaser(level, player, stack);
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

    @Override
    public float laserDamage(ItemStack stack) {
        return 1.5F;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_laser_emitting_pendant.laser")
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_laser_emitting_pendant.glass")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_laser_emitting_pendant.equip")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
