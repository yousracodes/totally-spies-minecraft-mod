package com.totallyspies.item;

import com.totallyspies.blockentity.ButterflyBarretteBombBlockEntity;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

public class ButterflyBarretteBombItem extends Item implements Equipable {
    private static final int PLACE_COOLDOWN_TICKS = 8;

    public ButterflyBarretteBombItem(Properties properties) {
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
        if (head.is(ModItems.BUTTERFLY_BARRETTE_BOMB.get())) {
            return head;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.BUTTERFLY_BARRETTE_BOMB.get())
                .orElse(ItemStack.EMPTY);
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);

        if (currentHead.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack single = held.copyWithCount(1);
                player.setItemSlot(EquipmentSlot.HEAD, single);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, player.blockPosition(), getEquipSound(), SoundSource.PLAYERS, 0.8F, 1.25F);
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }

        if (held.getCount() == 1 && !currentHead.is(this)) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }

        return InteractionResultHolder.pass(held);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.FAIL;
        }

        BlockPlaceContext placeContext = new BlockPlaceContext(context);
        BlockPos placePos = placeContext.getClickedPos();
        if (!placeContext.canPlace() || !level.getBlockState(placePos).canBeReplaced(placeContext)) {
            return InteractionResult.FAIL;
        }

        BlockState state = ModBlocks.BUTTERFLY_BARRETTE_BOMB.get().getStateForPlacement(placeContext);
        if (state == null) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            if (!serverLevel.setBlock(placePos, state, 3)) {
                return InteractionResult.FAIL;
            }
            WoohpProtectionEvents.markPlayerPlaced(serverLevel, placePos);
            if (serverLevel.getBlockEntity(placePos) instanceof ButterflyBarretteBombBlockEntity be) {
                be.setOwner(player.getUUID());
                be.setFuseTicks(ButterflyBarretteBombBlockEntity.DEFAULT_FUSE_TICKS);
            }

            serverLevel.playSound(null, placePos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.85F, 1.55F);
            player.getCooldowns().addCooldown(this, PLACE_COOLDOWN_TICKS);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_barrette_bomb.place")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_barrette_bomb.blast")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.butterfly_barrette_bomb.equip")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
