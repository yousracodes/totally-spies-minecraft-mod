package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.TitaniumSpiderWebArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.TitaniumWebProjectileEntity;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Wearable Titanium Spider Web wrist-bracelet gadget.
 * Can be equipped in the Curios "bracelet" slot (or chestplate fallback via Sneak+Right-click)
 * and renders as a 3D titanium web-launcher bracelet on the player's wrist, cleanly above any worn ring.
 */
public class TitaniumSpiderWebItem extends ArmorItem {
    private static final int SHOT_COOLDOWN_TICKS = 50;

    public TitaniumSpiderWebItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(entity, ModItems.TITANIUM_SPIDER_WEB.get());
        if (curio.isPresent()) {
            return curio.get();
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.TITANIUM_SPIDER_WEB.get())) {
            return chest;
        }
        return ItemStack.EMPTY;
    }

    public static boolean isHolding(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return entity.getMainHandItem().is(ModItems.TITANIUM_SPIDER_WEB.get())
                || entity.getOffhandItem().is(ModItems.TITANIUM_SPIDER_WEB.get());
    }

    public static boolean hasBraceletAvailable(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator()
                && (isHolding(entity) || isWearing(entity));
    }

    /**
     * Fires a titanium web projectile whether the bracelet is held in hand or worn in Curios/chestplate.
     */
    public static boolean tryFireFromPlayer(Player player) {
        if (!hasBraceletAvailable(player)
                || player.getCooldowns().isOnCooldown(ModItems.TITANIUM_SPIDER_WEB.get())) {
            return false;
        }
        InteractionHand hand = InteractionHand.MAIN_HAND;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.TITANIUM_SPIDER_WEB.get())) {
            if (player.getOffhandItem().is(ModItems.TITANIUM_SPIDER_WEB.get())) {
                hand = InteractionHand.OFF_HAND;
                stack = player.getOffhandItem();
            } else {
                stack = getWornStack(player);
            }
        }
        if (stack.isEmpty()) {
            return false;
        }
        if (fireWeb(player.level(), player, stack)) {
            player.swing(hand, true);
            return true;
        }
        return false;
    }

    private static boolean fireWeb(Level level, Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(ModItems.TITANIUM_SPIDER_WEB.get())) {
            return false;
        }
        if (!player.getAbilities().instabuild && stack.getDamageValue() >= stack.getMaxDamage()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.totallyspies.titanium_spider_web.empty"), true);
            }
            return false;
        }

        if (!level.isClientSide) {
            TitaniumWebProjectileEntity projectile = new TitaniumWebProjectileEntity(level, player);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.45F, 0.45F);
            level.addFreshEntity(projectile);

            if (!player.getAbilities().instabuild) {
                stack.setDamageValue(Math.min(stack.getMaxDamage(), stack.getDamageValue() + 1));
            }
            player.getCooldowns().addCooldown(ModItems.TITANIUM_SPIDER_WEB.get(), SHOT_COOLDOWN_TICKS);
        }

        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.65F, 1.35F);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Sneak-right-click in air equips the bracelet in the vanilla chestplate fallback slot
        if (player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (!fireWeb(level, player, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repairCandidate) {
        return false;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/titanium_spider_web.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(TitaniumSpiderWebArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int charges = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.totallyspies.titanium_spider_web.use")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.titanium_spider_web.charges", charges, stack.getMaxDamage())
                .withStyle(charges > 0 ? ChatFormatting.AQUA : ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.totallyspies.titanium_spider_web.equip")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.titanium_spider_web.refill")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }
}
