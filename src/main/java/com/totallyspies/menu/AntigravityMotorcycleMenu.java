package com.totallyspies.menu;

import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class AntigravityMotorcycleMenu extends AbstractContainerMenu {
    public static final int FUEL_SLOT_X = 80;
    public static final int FUEL_SLOT_Y = 22;
    public static final int STORAGE_X = 8;
    public static final int STORAGE_Y = 66;
    public static final int PLAYER_INV_Y = 119;
    public static final int PLAYER_HOTBAR_Y = 177;

    private static final int FUEL_SLOT_INDEX = 0;
    private static final int STORAGE_START = 1;
    private static final int STORAGE_END = STORAGE_START + AntigravityMotorcycleEntity.STORAGE_SLOTS;
    private static final int PLAYER_INV_START = STORAGE_END;
    private static final int PLAYER_HOTBAR_START = PLAYER_INV_START + 27;
    private static final int PLAYER_HOTBAR_END = PLAYER_HOTBAR_START + 9;

    @Nullable
    private final AntigravityMotorcycleEntity bike;
    private final ContainerData data;

    public AntigravityMotorcycleMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, findBike(inventory, buffer.readVarInt()));
    }

    public AntigravityMotorcycleMenu(int id, Inventory inventory, @Nullable AntigravityMotorcycleEntity bike) {
        super(ModMenus.ANTIGRAVITY_MOTORCYCLE.get(), id);
        this.bike = bike;
        boolean server = !inventory.player.level().isClientSide && bike != null;
        SimpleContainer fuel = server ? bike.getFuelContainer() : new SimpleContainer(1);
        SimpleContainer storage = server ? bike.getStorageContainer() : new SimpleContainer(AntigravityMotorcycleEntity.STORAGE_SLOTS);
        data = server ? new ContainerData() {
            public int get(int index) {
                return index == 0 ? bike.getBurnTicks() : bike.isPowered() ? 1 : 0;
            }

            public void set(int index, int value) {
            }

            public int getCount() {
                return 2;
            }
        } : new SimpleContainerData(2);

        // Fuel slot (index 0)
        addSlot(new Slot(fuel, 0, FUEL_SLOT_X, FUEL_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return AntigravityMotorcycleEntity.isFuel(stack);
            }
        });

        // Trunk storage slots (indices 1..18)
        for (int row = 0; row < AntigravityMotorcycleEntity.STORAGE_ROWS; row++) {
            for (int column = 0; column < AntigravityMotorcycleEntity.STORAGE_COLS; column++) {
                int slotIndex = row * AntigravityMotorcycleEntity.STORAGE_COLS + column;
                addSlot(new Slot(storage, slotIndex, STORAGE_X + column * 18, STORAGE_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return AntigravityMotorcycleEntity.canStoreItem(stack);
                    }
                });
            }
        }

        // Player inventory (indices 19..45)
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, PLAYER_INV_Y + row * 18));
            }
        }
        // Player hotbar (indices 46..54)
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, PLAYER_HOTBAR_Y));
        }
        addDataSlots(data);
    }

    @Nullable
    private static AntigravityMotorcycleEntity findBike(Inventory inventory, int entityId) {
        return inventory.player.level().getEntity(entityId) instanceof AntigravityMotorcycleEntity bike ? bike : null;
    }

    public int getBurnTicks() {
        return data.get(0);
    }

    public boolean isPowered() {
        return data.get(1) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return bike != null && bike.canAccess(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < STORAGE_END) {
            // Moving from fuel or trunk storage -> player inventory
            if (!moveItemStackTo(stack, PLAYER_INV_START, PLAYER_HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Moving from player inventory -> fuel (if coal/charcoal) then trunk storage
            boolean moved = false;
            if (AntigravityMotorcycleEntity.isFuel(stack)) {
                moved = moveItemStackTo(stack, FUEL_SLOT_INDEX, FUEL_SLOT_INDEX + 1, false);
            }
            if (!moved && !stack.isEmpty() && AntigravityMotorcycleEntity.canStoreItem(stack)) {
                moved = moveItemStackTo(stack, STORAGE_START, STORAGE_END, false);
            }
            if (!moved) {
                if (index < PLAYER_HOTBAR_START) {
                    if (!moveItemStackTo(stack, PLAYER_HOTBAR_START, PLAYER_HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PLAYER_INV_START, PLAYER_HOTBAR_START, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }
}
