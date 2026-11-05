package com.totallyspies.menu;

import com.totallyspies.entity.HoverboardEntity;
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

public final class HoverboardMenu extends AbstractContainerMenu {
    @Nullable
    private final HoverboardEntity board;
    private final ContainerData data;

    public HoverboardMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, findBoard(inventory, buffer.readVarInt()));
    }

    public HoverboardMenu(int id, Inventory inventory, @Nullable HoverboardEntity board) {
        super(ModMenus.HOVERBOARD.get(), id);
        this.board = board;
        boolean server = !inventory.player.level().isClientSide && board != null;
        SimpleContainer fuel = server ? board.getFuelContainer() : new SimpleContainer(1);
        data = server ? new ContainerData() {
            public int get(int index) {
                return index == 0 ? board.getBurnTicks() : board.isPowered() ? 1 : 0;
            }

            public void set(int index, int value) {
            }

            public int getCount() {
                return 2;
            }
        } : new SimpleContainerData(2);
        addSlot(new Slot(fuel, 0, 44, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return HoverboardEntity.isFuel(stack);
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
    private static HoverboardEntity findBoard(Inventory inventory, int entityId) {
        return inventory.player.level().getEntity(entityId) instanceof HoverboardEntity board ? board : null;
    }

    public int getBurnTicks() {
        return data.get(0);
    }

    public boolean isPowered() {
        return data.get(1) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return board != null && board.canAccess(player);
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
        } else if (HoverboardEntity.isFuel(stack)) {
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
