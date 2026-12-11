package com.totallyspies.menu;

import com.totallyspies.blockentity.JetpackBackpackBlockEntity;
import com.totallyspies.item.JetpackData;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public final class JetpackMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE_FLIGHT = 0;

    public static final int SOURCE_WORN = 0;
    public static final int SOURCE_MAIN_HAND = 1;
    public static final int SOURCE_OFF_HAND = 2;

    @Nullable
    private final JetpackBackpackBlockEntity blockEntity;
    @Nullable
    private final Supplier<ItemStack> itemStackSupplier;
    private final Container container;
    private final ContainerData data;
    private final int lockedHotbarSlot;

    public JetpackMenu(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        this(id, playerInventory, buf.readBoolean() ? findBlockEntity(playerInventory, buf.readBlockPos()) : null,
                buf.isReadable() ? buf.readByte() : SOURCE_WORN);
    }

    public JetpackMenu(int id, Inventory playerInventory, JetpackBackpackBlockEntity blockEntity) {
        this(id, playerInventory, blockEntity, -1);
    }

    public JetpackMenu(int id, Inventory playerInventory, int sourceMode) {
        this(id, playerInventory, null, sourceMode);
    }

    private JetpackMenu(int id, Inventory playerInventory, @Nullable JetpackBackpackBlockEntity blockEntity, int sourceMode) {
        super(ModMenus.JETPACK.get(), id);
        this.blockEntity = blockEntity;
        Player player = playerInventory.player;
        boolean server = !player.level().isClientSide;

        if (blockEntity != null) {
            this.itemStackSupplier = null;
            this.lockedHotbarSlot = -1;
            this.container = blockEntity;
            this.data = server ? new ContainerData() {
                @Override
                public int get(int index) {
                    return switch (index) {
                        case 0 -> blockEntity.getFuelTicks();
                        case 1 -> blockEntity.getMaxFuelTicks();
                        case 2 -> blockEntity.isFlightMode() ? 1 : 0;
                        default -> 0;
                    };
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return 3;
                }
            } : new SimpleContainerData(3);
        } else {
            this.itemStackSupplier = () -> resolveStack(player, sourceMode);
            this.lockedHotbarSlot = sourceMode == SOURCE_MAIN_HAND ? playerInventory.selected : -1;
            ItemStack initialStack = this.itemStackSupplier.get();
            SimpleContainer backing = new SimpleContainer(JetpackData.TOTAL_SLOTS) {
                @Override
                public void setChanged() {
                    super.setChanged();
                    if (!player.level().isClientSide) {
                        ItemStack current = itemStackSupplier.get();
                        if (!current.isEmpty() && current.getItem() instanceof JetpackItem) {
                            JetpackData.saveContainerToStack(current, this);
                        }
                    }
                }
            };
            if (!initialStack.isEmpty()) {
                NonNullList<ItemStack> loaded = JetpackData.loadItems(initialStack.getTag());
                for (int i = 0; i < JetpackData.TOTAL_SLOTS; i++) {
                    backing.setItem(i, loaded.get(i));
                }
            }
            this.container = backing;
            this.data = server ? new ContainerData() {
                @Override
                public int get(int index) {
                    ItemStack stack = itemStackSupplier.get();
                    if (stack.isEmpty()) {
                        return 0;
                    }
                    return switch (index) {
                        case 0 -> JetpackData.getFuelTicks(stack);
                        case 1 -> JetpackData.getMaxFuelTicks(stack);
                        case 2 -> JetpackData.isFlightModeEnabled(stack) ? 1 : 0;
                        default -> 0;
                    };
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return 3;
                }
            } : new SimpleContainerData(3);
        }

        // 54 backpack storage slots (6 rows x 9 columns)
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = row * 9 + col;
                addSlot(new Slot(container, slotIndex, 8 + col * 18, 22 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return JetpackData.canStore(stack);
                    }
                });
            }
        }

        // Dedicated Coal Fuel slot (slot index 54) in the right-side fuel module
        addSlot(new Slot(container, JetpackData.FUEL_SLOT, 202, 42) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return JetpackData.isFuel(stack);
            }
        });

        // Player inventory (3 rows x 9 columns)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + col, 8 + col * 18, 148 + row * 18));
            }
        }

        // Player hotbar (1 row x 9 columns)
        for (int col = 0; col < 9; col++) {
            final int hotbarIndex = col;
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 208) {
                @Override
                public boolean mayPickup(Player p) {
                    return hotbarIndex != lockedHotbarSlot;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hotbarIndex != lockedHotbarSlot;
                }
            });
        }

        addDataSlots(data);
    }

    @Nullable
    private static JetpackBackpackBlockEntity findBlockEntity(Inventory inventory, BlockPos pos) {
        return inventory.player.level().getBlockEntity(pos) instanceof JetpackBackpackBlockEntity be ? be : null;
    }

    private static ItemStack resolveStack(Player player, int sourceMode) {
        return switch (sourceMode) {
            case SOURCE_MAIN_HAND -> player.getMainHandItem();
            case SOURCE_OFF_HAND -> player.getOffhandItem();
            default -> JetpackItem.getWornStack(player);
        };
    }

    public int getFuelTicks() {
        return data.get(0);
    }

    public int getMaxFuelTicks() {
        return Math.max(1, data.get(1));
    }

    public boolean isFlightModeEnabled() {
        return data.get(2) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == BUTTON_TOGGLE_FLIGHT) {
            if (!player.level().isClientSide) {
                if (blockEntity != null) {
                    boolean next = !blockEntity.isFlightMode();
                    blockEntity.setFlightMode(next);
                    player.level().playSound(null, blockEntity.getBlockPos(),
                            SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.5F, next ? 1.35F : 0.85F);
                } else if (itemStackSupplier != null) {
                    ItemStack stack = itemStackSupplier.get();
                    if (!stack.isEmpty() && stack.getItem() instanceof JetpackItem) {
                        boolean next = !JetpackData.isFlightModeEnabled(stack);
                        JetpackData.setFlightModeEnabled(stack, next);
                        player.level().playSound(null, player.blockPosition(),
                                SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.5F, next ? 1.35F : 0.85F);
                    }
                }
            }
            return true;
        }
        return super.clickMenuButton(player, buttonId);
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity != null) {
            return blockEntity.stillValid(player);
        }
        if (itemStackSupplier != null) {
            ItemStack stack = itemStackSupplier.get();
            return !stack.isEmpty() && stack.getItem() instanceof JetpackItem;
        }
        return false;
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

        int backpackEnd = JetpackData.TOTAL_SLOTS; // 55 (0..53 storage, 54 fuel)
        int playerStart = backpackEnd;
        int playerEnd = playerStart + 36;

        if (index < backpackEnd) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (JetpackData.isFuel(stack)) {
                if (!moveItemStackTo(stack, JetpackData.FUEL_SLOT, JetpackData.FUEL_SLOT + 1, false)) {
                    if (!JetpackData.canStore(stack) || !moveItemStackTo(stack, 0, JetpackData.STORAGE_SLOTS, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (JetpackData.canStore(stack)) {
                if (!moveItemStackTo(stack, 0, JetpackData.STORAGE_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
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

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide && itemStackSupplier != null) {
            ItemStack stack = itemStackSupplier.get();
            if (!stack.isEmpty() && stack.getItem() instanceof JetpackItem) {
                JetpackData.saveContainerToStack(stack, container);
            }
        }
    }
}
