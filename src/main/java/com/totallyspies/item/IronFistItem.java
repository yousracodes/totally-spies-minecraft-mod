package com.totallyspies.item;

import com.totallyspies.TotallySpies;
import com.totallyspies.client.IronFistArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.IronFistEntity;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Wearable mechanical fist (equips in the chestplate slot in vanilla, or Curios "hands" slot when installed)
 * that launches on left-click attacks to punch distant enemies.
 */
public final class IronFistItem extends ArmorItem {
    public static final float LAUNCH_SPEED = 1.85F;
    public static final int COOLDOWN_TICKS = 20;

    public IronFistItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.IRON_FIST.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.IRON_FIST.get()).orElse(ItemStack.EMPTY);
    }

    public static boolean hasFistAvailable(LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator()
                && (entity.getMainHandItem().is(ModItems.IRON_FIST.get())
                || entity.getOffhandItem().is(ModItems.IRON_FIST.get())
                || isWearing(entity));
    }

    public static boolean canLaunchFromAttack(Player player) {
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(ModItems.IRON_FIST.get())) {
            return false;
        }
        ItemStack mainHand = player.getMainHandItem();
        return mainHand.is(ModItems.IRON_FIST.get()) || (isWearing(player) && mainHand.isEmpty());
    }

    public static boolean launchFromWheel(Player player) {
        if (!hasFistAvailable(player) || player.getCooldowns().isOnCooldown(ModItems.IRON_FIST.get())) {
            return false;
        }
        return launchInternal(player);
    }

    public static boolean launch(Player player) {
        if (!canLaunchFromAttack(player)) {
            return false;
        }
        return launchInternal(player);
    }

    private static boolean launchInternal(Player player) {
        EquippedFist equipped = findActiveFistStack(player);
        if (equipped == null) {
            return false;
        }

        Level level = player.level();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.75F, 1.25F);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.55F, 1.2F);

        if (!level.isClientSide) {
            IronFistEntity fist = new IronFistEntity(level, player);
            fist.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, LAUNCH_SPEED, 0.0F);
            level.addFreshEntity(fist);

            player.swing(InteractionHand.MAIN_HAND, true);
            player.getCooldowns().addCooldown(ModItems.IRON_FIST.get(), COOLDOWN_TICKS);
            if (!player.getAbilities().instabuild) {
                EquipmentSlot breakSlot = equipped.slot();
                equipped.stack().hurtAndBreak(1, player, brokenPlayer -> {
                    if (breakSlot != null) {
                        brokenPlayer.broadcastBreakEvent(breakSlot);
                    }
                });
            }
        }
        return true;
    }

    @Nullable
    private static EquippedFist findActiveFistStack(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(ModItems.IRON_FIST.get())) {
            return new EquippedFist(mainHand, EquipmentSlot.MAINHAND);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.IRON_FIST.get())) {
            return new EquippedFist(chest, EquipmentSlot.CHEST);
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(player, ModItems.IRON_FIST.get());
        return curio.map(stack -> new EquippedFist(stack, null)).orElse(null);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/item/iron_fist.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(IronFistArmorModel.clientExtension());
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repairCandidate) {
        return repairCandidate.is(Items.IRON_INGOT) || super.isValidRepairItem(toRepair, repairCandidate);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.iron_fist.use")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.iron_fist.attack")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.iron_fist.impact")
                .withStyle(ChatFormatting.GRAY));
    }

    private record EquippedFist(ItemStack stack, @Nullable EquipmentSlot slot) {
    }
}
