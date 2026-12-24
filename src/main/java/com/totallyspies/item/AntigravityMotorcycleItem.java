package com.totallyspies.item;

import com.totallyspies.client.AntigravityMotorcycleItemRenderer;
import com.totallyspies.entity.AntigravityMotorcycleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.stats.Stats;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class AntigravityMotorcycleItem extends Item {
    public AntigravityMotorcycleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(AntigravityMotorcycleItemRenderer.clientExtension());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.mayUseItemAt(context.getClickedPos(), context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        Vec3 position = context.getClickLocation().add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(0.01D));
        AntigravityMotorcycleEntity bike = new AntigravityMotorcycleEntity(level, position.x, position.y, position.z);
        bike.setYRot(player.getYRot());
        if (!level.noCollision(bike, bike.getBoundingBox())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            bike.restoreFromItem(context.getItemInHand());
            if (!level.addFreshEntity(bike)) {
                return InteractionResult.FAIL;
            }
            level.gameEvent(player, GameEvent.ENTITY_PLACE, position);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.antigravity_motorcycle.place").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.antigravity_motorcycle.fuel").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.totallyspies.antigravity_motorcycle.fly").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.antigravity_motorcycle.pickup").withStyle(ChatFormatting.AQUA));

        if (stack.hasTag() && stack.getTag().contains("MotorcycleData")) {
            CompoundTag data = stack.getTag().getCompound("MotorcycleData");
            int burnTicks = data.getInt("BurnTicks");
            ItemStack fuelStack = ItemStack.of(data.getCompound("Fuel"));
            if (!fuelStack.isEmpty() || burnTicks > 0) {
                int seconds = (burnTicks + 19) / 20;
                tooltip.add(Component.translatable(
                        "tooltip.totallyspies.antigravity_motorcycle.stored_fuel",
                        fuelStack.getCount(),
                        seconds
                ).withStyle(ChatFormatting.YELLOW));
            }
            if (data.contains("Storage")) {
                NonNullList<ItemStack> items = NonNullList.withSize(AntigravityMotorcycleEntity.STORAGE_SLOTS, ItemStack.EMPTY);
                ContainerHelper.loadAllItems(data.getCompound("Storage"), items);
                int shown = 0;
                int totalNonEmpty = 0;
                for (ItemStack stored : items) {
                    if (!stored.isEmpty()) {
                        totalNonEmpty++;
                        if (shown < 5) {
                            shown++;
                            MutableComponent line = stored.getHoverName().copy();
                            line.append(" x").append(String.valueOf(stored.getCount()));
                            tooltip.add(line.withStyle(ChatFormatting.GRAY));
                        }
                    }
                }
                if (totalNonEmpty > shown) {
                    tooltip.add(Component.translatable("container.shulkerBox.more", totalNonEmpty - shown)
                            .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
                }
            }
        }
    }
}
