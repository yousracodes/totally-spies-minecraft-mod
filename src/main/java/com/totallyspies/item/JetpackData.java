package com.totallyspies.item;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Shared inventory, fuel, and flight-mode NBT helpers for the Heart Jetpack Backpack
 * (used by both the wearable ItemStack and the placed JetpackBackpackBlockEntity).
 */
public final class JetpackData {
    public static final int STORAGE_SLOTS = 54;
    public static final int FUEL_SLOT = 54;
    public static final int TOTAL_SLOTS = 55;

    public static final int COAL_BURN_TICKS = 320;
    public static final int COAL_BLOCK_BURN_TICKS = 2880;

    public static final String TAG_ITEMS = "BackpackItems";
    public static final String TAG_FUEL_TICKS = "FuelTicks";
    public static final String TAG_MAX_FUEL_TICKS = "MaxFuelTicks";
    public static final String TAG_FLIGHT_MODE = "FlightMode";

    private JetpackData() {
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.COAL_BLOCK));
    }

    public static int getFuelValue(ItemStack stack) {
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            return COAL_BURN_TICKS;
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return COAL_BLOCK_BURN_TICKS;
        }
        return 0;
    }

    public static boolean canStore(ItemStack stack) {
        return !(stack.getItem() instanceof JetpackItem);
    }

    public static boolean isFlightModeEnabled(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_FLIGHT_MODE);
    }

    public static void setFlightModeEnabled(ItemStack stack, boolean enabled) {
        stack.getOrCreateTag().putBoolean(TAG_FLIGHT_MODE, enabled);
    }

    public static int getFuelTicks(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? Math.max(0, tag.getInt(TAG_FUEL_TICKS)) : 0;
    }

    public static void setFuelTicks(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt(TAG_FUEL_TICKS, Math.max(0, ticks));
    }

    public static int getMaxFuelTicks(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int max = tag != null ? tag.getInt(TAG_MAX_FUEL_TICKS) : 0;
        return max > 0 ? max : COAL_BURN_TICKS;
    }

    public static void setMaxFuelTicks(ItemStack stack, int maxTicks) {
        stack.getOrCreateTag().putInt(TAG_MAX_FUEL_TICKS, Math.max(1, maxTicks));
    }

    public static NonNullList<ItemStack> loadItems(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(TOTAL_SLOTS, ItemStack.EMPTY);
        if (tag != null && tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot < TOTAL_SLOTS) {
                    items.set(slot, ItemStack.of(entry));
                }
            }
        }
        return items;
    }

    public static void saveItems(CompoundTag tag, NonNullList<ItemStack> items) {
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(items.size(), TOTAL_SLOTS); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                stack.save(entry);
                list.add(entry);
            }
        }
        tag.put(TAG_ITEMS, list);
    }

    public static void saveContainerToStack(ItemStack backpackStack, Container container) {
        NonNullList<ItemStack> items = NonNullList.withSize(TOTAL_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < TOTAL_SLOTS && i < container.getContainerSize(); i++) {
            items.set(i, container.getItem(i).copy());
        }
        saveItems(backpackStack.getOrCreateTag(), items);
    }

    public static int countStoredItems(ItemStack stack) {
        NonNullList<ItemStack> items = loadItems(stack.getTag());
        int count = 0;
        for (int i = 0; i < STORAGE_SLOTS; i++) {
            if (!items.get(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasAnyFuelAvailable(ItemStack stack) {
        if (getFuelTicks(stack) > 0) {
            return true;
        }
        return !getFuelSlotStack(stack.getTag()).isEmpty();
    }

    /**
     * Reads ONLY the fuel slot from NBT without deserializing all 54 storage items.
     */
    public static ItemStack getFuelSlotStack(@javax.annotation.Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            return ItemStack.EMPTY;
        }
        ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if ((entry.getByte("Slot") & 255) == FUEL_SLOT) {
                ItemStack fuel = ItemStack.of(entry);
                return isFuel(fuel) ? fuel : ItemStack.EMPTY;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Burns one coal item from the fuel slot without deserializing the other 54 slots.
     * Returns the burn ticks gained, or 0 if no fuel is in the slot.
     */
    public static int burnOneFuelItem(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            return 0;
        }
        ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if ((entry.getByte("Slot") & 255) == FUEL_SLOT) {
                ItemStack fuelStack = ItemStack.of(entry);
                int burnValue = getFuelValue(fuelStack);
                if (burnValue <= 0) {
                    return 0;
                }
                fuelStack.shrink(1);
                if (fuelStack.isEmpty()) {
                    list.remove(i);
                } else {
                    CompoundTag updated = new CompoundTag();
                    updated.putByte("Slot", (byte) FUEL_SLOT);
                    fuelStack.save(updated);
                    list.set(i, updated);
                }
                setMaxFuelTicks(stack, burnValue);
                return burnValue;
            }
        }
        return 0;
    }

    /**
     * Consumes {@code ticksToConsume} ticks of fuel, burning the next coal item only when needed.
     */
    public static boolean consumeFuelTicks(ItemStack stack, int ticksToConsume) {
        int ticks = getFuelTicks(stack);
        if (ticks >= ticksToConsume) {
            setFuelTicks(stack, ticks - ticksToConsume);
            return true;
        }
        int gained = burnOneFuelItem(stack);
        if (gained <= 0) {
            if (ticks > 0) {
                setFuelTicks(stack, 0);
                return true;
            }
            return false;
        }
        setFuelTicks(stack, Math.max(0, ticks + gained - ticksToConsume));
        return true;
    }
}
