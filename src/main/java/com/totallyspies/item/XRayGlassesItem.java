package com.totallyspies.item;

import com.totallyspies.TotallySpies;
import com.totallyspies.client.XRayGlassesItemRenderer;
import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class XRayGlassesItem extends ArmorItem {
    public XRayGlassesItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.HELMET, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/x_ray_glasses.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(XRayGlassesItemRenderer.clientExtension());
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (level.isClientSide) {
            return;
        }
        if (level.getGameTime() % 40L == 0L) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
        }
        if (level.getGameTime() % 20L == 0L) {
            for (LivingEntity hostile : GadgetTargeting.nearbyHostiles(player, 20.0D)) {
                hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }

        ItemStack stack = player.getItemInHand(hand);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            for (LivingEntity hostile : GadgetTargeting.nearbyHostiles(player, 20.0D)) {
                hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            }

            GadgetTargeting.nearestOre(serverLevel, player, 12)
                    .ifPresentOrElse(
                            orePos -> player.displayClientMessage(Component.literal("X-Ray ore signature detected. ").append(GadgetTargeting.directionMessage(player, Vec3.atCenterOf(orePos))).withStyle(ChatFormatting.GREEN), false),
                            () -> player.displayClientMessage(Component.literal("X-Ray scan found no ores within 12 blocks.").withStyle(ChatFormatting.GRAY), false)
                    );
        }

        player.getCooldowns().addCooldown(this, 160);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.x_ray_glasses.equip").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.x_ray_glasses.scan").withStyle(ChatFormatting.GRAY));
    }
}
