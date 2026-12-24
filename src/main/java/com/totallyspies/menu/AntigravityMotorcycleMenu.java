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
    public static final int FUEL_SLOT_Y = 30;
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
        addSlot(new Slot(fuel, 0, FUEL_SLOT_X, FUEL_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return AntigravityMotorcycleEntity.isFuel(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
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
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, 37, true)) {
                return ItemStack.EMPTY;
            }
        } else if (AntigravityMotorcycleEntity.isFuel(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, index < 28 ? 28 : 1, index < 28 ? 37 : 28, false)) {
            return ItemStack.EMPTY;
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
