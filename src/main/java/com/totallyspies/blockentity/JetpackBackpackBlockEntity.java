package com.totallyspies.blockentity;

import com.totallyspies.item.JetpackData;
import com.totallyspies.menu.JetpackMenu;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class JetpackBackpackBlockEntity extends BlockEntity implements Container, MenuProvider {
    private final NonNullList<ItemStack> items = NonNullList.withSize(JetpackData.TOTAL_SLOTS, ItemStack.EMPTY);
    private int fuelTicks;
    private int maxFuelTicks = JetpackData.COAL_BURN_TICKS;
    private boolean flightMode;
    @Nullable
    private Component customName;

    public JetpackBackpackBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JETPACK_BACKPACK.get(), pos, state);
    }

    public void loadFromItemStack(ItemStack stack) {
        NonNullList<ItemStack> loaded = JetpackData.loadItems(stack.getTag());
        for (int i = 0; i < JetpackData.TOTAL_SLOTS; i++) {
            items.set(i, loaded.get(i));
        }
        this.fuelTicks = JetpackData.getFuelTicks(stack);
        this.maxFuelTicks = JetpackData.getMaxFuelTicks(stack);
        this.flightMode = JetpackData.isFlightModeEnabled(stack);
        if (stack.hasCustomHoverName()) {
            this.customName = stack.getHoverName();
        }
        setChanged();
    }

    public ItemStack toItemStack() {
        ItemStack stack = new ItemStack(ModItems.JETPACK.get());
        CompoundTag tag = stack.getOrCreateTag();
        JetpackData.saveItems(tag, items);
        tag.putInt(JetpackData.TAG_FUEL_TICKS, fuelTicks);
        tag.putInt(JetpackData.TAG_MAX_FUEL_TICKS, maxFuelTicks);
        tag.putBoolean(JetpackData.TAG_FLIGHT_MODE, flightMode);
        if (customName != null) {
            stack.setHoverName(customName);
        }
        return stack;
    }

    public int getFuelTicks() {
        return fuelTicks;
    }

    public int getMaxFuelTicks() {
        return Math.max(1, maxFuelTicks);
    }

    public boolean isFlightMode() {
        return flightMode;
    }

    public void setFlightMode(boolean flightMode) {
        this.flightMode = flightMode;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        JetpackData.saveItems(tag, items);
        tag.putInt(JetpackData.TAG_FUEL_TICKS, fuelTicks);
        tag.putInt(JetpackData.TAG_MAX_FUEL_TICKS, maxFuelTicks);
        tag.putBoolean(JetpackData.TAG_FLIGHT_MODE, flightMode);
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        NonNullList<ItemStack> loaded = JetpackData.loadItems(tag);
        for (int i = 0; i < JetpackData.TOTAL_SLOTS; i++) {
            items.set(i, loaded.get(i));
        }
        fuelTicks = Math.max(0, tag.getInt(JetpackData.TAG_FUEL_TICKS));
        maxFuelTicks = Math.max(1, tag.contains(JetpackData.TAG_MAX_FUEL_TICKS)
                ? tag.getInt(JetpackData.TAG_MAX_FUEL_TICKS)
                : JetpackData.COAL_BURN_TICKS);
        flightMode = tag.getBoolean(JetpackData.TAG_FLIGHT_MODE);
        if (tag.contains("CustomName", 8)) {
            customName = Component.Serializer.fromJson(tag.getString("CustomName"));
        }
    }

    @Override
    public Component getDisplayName() {
        return customName != null ? customName : Component.translatable("container.totallyspies.jetpack");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new JetpackMenu(id, playerInventory, this);
    }

    @Override
    public int getContainerSize() {
        return JetpackData.TOTAL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < items.size()) {
            items.set(slot, stack);
            if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
                stack.setCount(getMaxStackSize());
            }
            setChanged();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }
}
