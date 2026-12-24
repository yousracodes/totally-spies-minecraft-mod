package com.totallyspies.blockentity;

import com.totallyspies.block.CompowderBlock;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class CompowderBlockEntity extends BlockEntity {
    @Nullable
    private Component customName;
    private String frequency = "";

    private boolean initializedAnimation;
    private float openProgress;
    private float prevOpenProgress;

    public CompowderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPOWDER.get(), pos, state);
        boolean open = state.hasProperty(CompowderBlock.OPEN) && state.getValue(CompowderBlock.OPEN);
        this.openProgress = open ? 1.0F : 0.0F;
        this.prevOpenProgress = this.openProgress;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CompowderBlockEntity be) {
        float target = state.getValue(CompowderBlock.OPEN) ? 1.0F : 0.0F;
        if (!be.initializedAnimation) {
            be.openProgress = target;
            be.prevOpenProgress = target;
            be.initializedAnimation = true;
            return;
        }
        be.prevOpenProgress = be.openProgress;
        float step = 0.18F;
        if (be.openProgress < target) {
            be.openProgress = Math.min(target, be.openProgress + step);
        } else if (be.openProgress > target) {
            be.openProgress = Math.max(target, be.openProgress - step);
        }
    }

    public float getOpenProgress(float partialTick) {
        return Mth.lerp(partialTick, prevOpenProgress, openProgress);
    }

    public boolean hasFrequency() {
        return CompowderItem.isValidFrequency(frequency);
    }

    public String getOrCreateFrequency() {
        if (!CompowderItem.isValidFrequency(frequency)) {
            frequency = CompowderItem.generateRandomFrequency();
            setChanged();
        }
        return frequency;
    }

    public void setFrequency(String newFrequency) {
        if (CompowderItem.isValidFrequency(newFrequency)) {
            this.frequency = newFrequency;
            setChanged();
        }
    }

    public void loadFromItemStack(ItemStack stack) {
        boolean dirty = false;
        if (stack.hasCustomHoverName()) {
            this.customName = stack.getHoverName();
            dirty = true;
        }
        String stackFreq = CompowderItem.getOrCreateFrequency(stack);
        if (!stackFreq.equals(this.frequency)) {
            this.frequency = stackFreq;
            dirty = true;
        }
        if (dirty) {
            setChanged();
        }
    }

    public ItemStack toItemStack(BlockState state) {
        ItemStack stack = createDefaultItemStack(state);
        if (customName != null) {
            stack.setHoverName(customName);
        }
        if (CompowderItem.isValidFrequency(frequency)) {
            CompowderItem.setFrequency(stack, frequency);
        }
        return stack;
    }

    public static ItemStack createDefaultItemStack(BlockState state) {
        ItemStack stack = new ItemStack(ModItems.COMPOWDER.get());
        boolean open = state.hasProperty(CompowderBlock.OPEN) && state.getValue(CompowderBlock.OPEN);
        CompowderItem.setOpen(stack, open);
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName));
        }
        if (CompowderItem.isValidFrequency(frequency)) {
            tag.putString(CompowderItem.TAG_FREQUENCY, frequency);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("CustomName", 8)) {
            customName = Component.Serializer.fromJson(tag.getString("CustomName"));
        }
        String savedFreq = tag.getString(CompowderItem.TAG_FREQUENCY);
        frequency = CompowderItem.isValidFrequency(savedFreq) ? savedFreq : "";
    }
}
