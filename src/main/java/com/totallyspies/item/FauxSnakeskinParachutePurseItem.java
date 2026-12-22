package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Faux Snakeskin Parachute Purse: a heart-shaped snakeskin backpack worn on the chest/back slot
 * (or Curios back slot). Select it in the Gadget Wheel (Tab) and press C while falling to pop the
 * parachute open. It is single-use: once the canopy closes (landing, water, or C to cut it loose)
 * the purse is used up and disappears.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public class FauxSnakeskinParachutePurseItem extends ArmorItem {
    public static final String TAG_DEPLOYED = "ParachuteDeployed";
    /** Max downward speed (blocks/tick) while the canopy is open. */
    private static final double MAX_DESCENT = 0.11D;
    /** Fall distance needed before the canopy is allowed to open. */
    private static final float MIN_FALL_TO_DEPLOY = 0.6F;

    public FauxSnakeskinParachutePurseItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive()) {
            return ItemStack.EMPTY;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.FAUX_SNAKESKIN_PARACHUTE_PURSE.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.FAUX_SNAKESKIN_PARACHUTE_PURSE.get())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean hasPurseAvailable(@Nullable LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static boolean isDeployed(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_DEPLOYED);
    }

    private static void setDeployed(ItemStack stack, boolean deployed) {
        if (deployed) {
            stack.getOrCreateTag().putBoolean(TAG_DEPLOYED, true);
        } else if (stack.getTag() != null) {
            stack.getTag().remove(TAG_DEPLOYED);
            if (stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    private static boolean canGlide(Player player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isFallFlying()
                && !player.getAbilities().flying && !player.isPassenger() && !player.isSpectator();
    }

    /** Gadget Wheel / C key: open while falling, or close if already open. */
    public static void toggleFromWheel(ServerPlayer player) {
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty()) {
            return;
        }
        if (isDeployed(worn)) {
            close(player, worn);
            return;
        }
        if (!canGlide(player) || player.fallDistance < MIN_FALL_TO_DEPLOY) {
            player.displayClientMessage(Component.translatable("message.totallyspies.parachute_purse.not_falling")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        setDeployed(worn, true);
        player.fallDistance = 0.0F;
        Vec3 v = player.getDeltaMovement();
        if (v.y < -MAX_DESCENT) {
            // Canopy catches the air: snap the descent down to drifting speed
            player.setDeltaMovement(v.x, -MAX_DESCENT, v.z);
            player.hurtMarked = true;
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOOL_PLACE,
                SoundSource.PLAYERS, 0.8F, 0.8F);
        player.displayClientMessage(Component.translatable("message.totallyspies.parachute_purse.open")
                .withStyle(ChatFormatting.GREEN), true);
    }

    /** Single use: closing the canopy uses the purse up. */
    private static void close(Player player, ItemStack worn) {
        setDeployed(worn, false);
        worn.shrink(1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                SoundSource.PLAYERS, 0.8F, 0.9F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK,
                SoundSource.PLAYERS, 0.9F, 1.0F);
        player.displayClientMessage(Component.translatable("message.totallyspies.parachute_purse.used_up")
                .withStyle(ChatFormatting.GRAY), true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty() || !isDeployed(worn)) {
            return;
        }
        if (!canGlide(player)) {
            if (!player.level().isClientSide) {
                close(player, worn);
            }
            return;
        }
        // Gentle drift: cap the descent speed (applied on both sides; the client owns its own movement)
        Vec3 v = player.getDeltaMovement();
        if (v.y < -MAX_DESCENT) {
            player.setDeltaMovement(v.x, -MAX_DESCENT, v.z);
        }
        player.fallDistance = 0.0F;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return 0;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        // Fully transparent: the purse itself is drawn by FauxSnakeskinParachutePurseRenderLayer
        return TotallySpies.MOD_ID + ":textures/entity/faux_snakeskin_parachute_purse_armor.png";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.parachute_purse.wear")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.totallyspies.parachute_purse.use")
                .withStyle(ChatFormatting.GRAY));
    }
}
