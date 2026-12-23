package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.AntiGravityPropulsionRingArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.TierSortingRegistry;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Wearable WOOHP Gemstone Cutting Ring: a laser-faceted purple gem that turns the wearer's bare hand
 * into a diamond-tier pickaxe. Worn in the Curios "ring" slot (when Curios is installed) or the
 * chestplate slot; also works while held in the main hand.
 */
public final class GemstoneCuttingRingItem extends ArmorItem {
    /** Same durability as a vanilla diamond pickaxe. */
    public static final int MAX_DURABILITY = 1561;
    /** Mining speed multiplier applied to the bare-hand speed (diamond pickaxe speed). */
    public static final float CUT_SPEED = 8.0F;
    /** True while the worn ring's cutting laser is breaking a block (whatever the player holds). */
    public static final ThreadLocal<Boolean> LASER_CUTTING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public GemstoneCuttingRingItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(entity, ModItems.GEMSTONE_CUTTING_RING.get());
        if (curio.isPresent()) {
            return curio.get();
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.GEMSTONE_CUTTING_RING.get())) {
            return chest;
        }
        return ItemStack.EMPTY;
    }

    /**
     * The ring stack currently acting as the player's pickaxe: the ring held in the main hand,
     * or the worn ring when the main hand is empty. Empty when the ring isn't cutting.
     */
    public static ItemStack getCuttingStack(@Nullable Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        if (LASER_CUTTING.get()) {
            return getWornStack(player);
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(ModItems.GEMSTONE_CUTTING_RING.get())) {
            return mainHand;
        }
        return mainHand.isEmpty() ? getWornStack(player) : ItemStack.EMPTY;
    }

    /** Pickaxe-mineable blocks whose tier a diamond pickaxe can harvest. */
    public static boolean canCut(BlockState state) {
        return !state.isAir()
                && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && TierSortingRegistry.isCorrectTierForDrops(Tiers.DIAMOND, state);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Items.AMETHYST_SHARD);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/gemstone_cutting_ring.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Generic "render nothing as armor" extension: the ring is drawn on the hand by its own render layer.
        consumer.accept(AntiGravityPropulsionRingArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.gemstone_cutting_ring.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.gemstone_cutting_ring.mine")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.gemstone_cutting_ring.precision")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.gemstone_cutting_ring.laser")
                .withStyle(ChatFormatting.GRAY));
    }
}
