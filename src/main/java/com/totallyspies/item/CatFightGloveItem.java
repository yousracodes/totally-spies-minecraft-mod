package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.client.CatFightGloveArmorModel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** A wearable claw glove. Sneak-use retracts its claws; ordinary use equips it. */
public final class CatFightGloveItem extends ArmorItem {
    private static final String CLAWS_EXTENDED = "ClawsExtended";
    private static final UUID HAND_DAMAGE_ID = UUID.fromString("d112bb23-eb74-4ff0-9114-7395baf03a4e");
    private static final UUID HAND_SPEED_ID = UUID.fromString("b0337b61-d758-48de-a77e-e0c216978a43");
    private static final UUID WORN_DAMAGE_ID = UUID.fromString("825970fa-1c4e-4980-bcd7-45733c679254");
    private static final UUID WORN_SPEED_ID = UUID.fromString("e80cb829-606c-4325-a4b7-bdc7b1262b93");
    private static final Multimap<Attribute, AttributeModifier> EXTENDED_HAND_ATTRIBUTES =
            ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                            HAND_DAMAGE_ID, "Cat Fight claw damage", 5.0D, AttributeModifier.Operation.ADDITION))
                    .put(Attributes.ATTACK_SPEED, new AttributeModifier(
                            HAND_SPEED_ID, "Cat Fight rapid attack", 2.0D, AttributeModifier.Operation.ADDITION))
                    .build();
    private static final Multimap<Attribute, AttributeModifier> EXTENDED_WORN_ATTRIBUTES =
            ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                            WORN_DAMAGE_ID, "Worn Cat Fight claw damage", 5.0D, AttributeModifier.Operation.ADDITION))
                    .put(Attributes.ATTACK_SPEED, new AttributeModifier(
                            WORN_SPEED_ID, "Worn Cat Fight rapid attack", 2.0D, AttributeModifier.Operation.ADDITION))
                    .build();

    public CatFightGloveItem(Properties properties) {
        // The chest slot lets a vanilla player wear the hand gadget without an extra slot dependency.
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean areClawsExtended(ItemStack stack) {
        return !stack.hasTag() || !stack.getTag().contains(CLAWS_EXTENDED)
                || stack.getTag().getBoolean(CLAWS_EXTENDED);
    }

    public static ItemStack findAvailableStack(net.minecraft.world.entity.LivingEntity entity) {
        if (entity == null || !entity.isAlive()) {
            return ItemStack.EMPTY;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof CatFightGloveItem) {
            return chest;
        }
        ItemStack curio = com.totallyspies.compat.CuriosIntegration
                .findEquippedCurio(entity, com.totallyspies.registry.ModItems.CAT_FIGHT_GLOVE.get())
                .orElse(ItemStack.EMPTY);
        if (!curio.isEmpty()) {
            return curio;
        }
        if (entity.getMainHandItem().getItem() instanceof CatFightGloveItem) {
            return entity.getMainHandItem();
        }
        if (entity.getOffhandItem().getItem() instanceof CatFightGloveItem) {
            return entity.getOffhandItem();
        }
        return ItemStack.EMPTY;
    }

    public static boolean toggleClawsFromWheel(Player player) {
        ItemStack stack = findAvailableStack(player);
        if (stack.isEmpty()) {
            return false;
        }
        boolean extended = !areClawsExtended(stack);
        stack.getOrCreateTag().putBoolean(CLAWS_EXTENDED, extended);
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.PLAYERS, 0.55F, extended ? 1.45F : 0.9F);
        if (!player.level().isClientSide) {
            player.displayClientMessage(Component.translatable(extended
                    ? "message.totallyspies.cat_fight_glove.extended"
                    : "message.totallyspies.cat_fight_glove.retracted"), true);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }

        boolean extended = !areClawsExtended(stack);
        stack.getOrCreateTag().putBoolean(CLAWS_EXTENDED, extended);
        level.playSound(player, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.PLAYERS, 0.55F, extended ? 1.45F : 0.9F);
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(extended
                    ? "message.totallyspies.cat_fight_glove.extended"
                    : "message.totallyspies.cat_fight_glove.retracted"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot == EquipmentSlot.MAINHAND && areClawsExtended(stack)) {
            return EXTENDED_HAND_ATTRIBUTES;
        }
        if (slot == EquipmentSlot.CHEST && areClawsExtended(stack)) {
            return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .putAll(super.getAttributeModifiers(slot, stack))
                    .putAll(EXTENDED_WORN_ATTRIBUTES)
                    .build();
        }
        return super.getAttributeModifiers(slot, stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target,
                             net.minecraft.world.entity.LivingEntity attacker) {
        if (areClawsExtended(stack)) {
            stack.hurtAndBreak(1, attacker, living -> living.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CatFightGloveArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(areClawsExtended(stack)
                ? "tooltip.totallyspies.cat_fight_glove.extended"
                : "tooltip.totallyspies.cat_fight_glove.retracted")
                .withStyle(areClawsExtended(stack) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.cat_fight_glove.toggle").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.cat_fight_glove.climb").withStyle(ChatFormatting.AQUA));
    }
}
