package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.GrapplingHookBeltArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.GrapplingHookEntity;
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
import java.util.function.Consumer;

/**
 * The Totally Spies Bungee / Grappling Hook Belt:
 * - Worn in the Curios "belt" slot when Curios is installed.
 * - Falls back to the vanilla chestplate slot when Curios is not installed.
 * - Can be fired by right-clicking while held, or while worn via the Totally Spies Gadget Wheel.
 */
public class GrapplingHookItem extends ArmorItem {
    public static final int COOLDOWN_TICKS = 40;

    public GrapplingHookItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack curio = CuriosIntegration.findEquippedCurio(entity, ModItems.GRAPPLING_HOOK.get())
                .orElse(ItemStack.EMPTY);
        if (!curio.isEmpty()) {
            return curio;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.GRAPPLING_HOOK.get())) {
            return chest;
        }
        return ItemStack.EMPTY;
    }

    public static boolean isHolding(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return entity.getMainHandItem().is(ModItems.GRAPPLING_HOOK.get())
                || entity.getOffhandItem().is(ModItems.GRAPPLING_HOOK.get());
    }

    public static boolean hasBeltAvailable(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator()
                && (isHolding(entity) || isWearing(entity));
    }

    /**
     * Fires a grappling hook from the player whether held in hand or worn in the belt/chestplate slot.
     */
    public static boolean tryFireFromPlayer(Player player) {
        if (!hasBeltAvailable(player)
                || player.getCooldowns().isOnCooldown(ModItems.GRAPPLING_HOOK.get())) {
            return false;
        }
        Level level = player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.6F, 1.3F);

        if (!level.isClientSide) {
            GrapplingHookEntity hook = new GrapplingHookEntity(level, player);
            hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.1F, 0.0F);
            level.addFreshEntity(hook);
        }

        player.getCooldowns().addCooldown(ModItems.GRAPPLING_HOOK.get(), COOLDOWN_TICKS);
        return true;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        // When Curios is installed, equip in the Curios "belt" slot instead of chestplate.
        // When Curios is not installed, allow equipping in the vanilla chestplate slot.
        if (armorType == EquipmentSlot.CHEST) {
            return !CuriosIntegration.isLoaded();
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Sneak-right-click equips into the chestplate slot when Curios is not installed
        if (player.isShiftKeyDown() && !CuriosIntegration.isLoaded()) {
            return super.use(level, player, hand);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        tryFireFromPlayer(player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/grappling_hook_belt.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(GrapplingHookBeltArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.grappling_hook.use")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(CuriosIntegration.isLoaded()
                        ? "tooltip.totallyspies.grappling_hook.equip_curios"
                        : "tooltip.totallyspies.grappling_hook.equip_vanilla")
                .withStyle(ChatFormatting.GRAY));
    }
}
