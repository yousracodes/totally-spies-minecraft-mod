package com.totallyspies.blockentity;

import com.totallyspies.menu.WoohpCraftingMenu;
import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the active holographic gadget preview and craft pulse animation timestamp
 * for the WOOHP Crafting Table. Zero server tick overhead: all animations run client-side.
 */
public class WoohpCraftingTableBlockEntity extends BlockEntity implements MenuProvider {
    private static final String TAG_PREVIEW = "PreviewItem";
    private static final String TAG_CRAFT_PULSE = "CraftPulseTime";

    private ItemStack previewItem = ItemStack.EMPTY;
    private long craftPulseGameTime = -100L;

    public WoohpCraftingTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOHP_CRAFTING_TABLE.get(), pos, state);
    }

    public ItemStack getPreviewItem() {
        return previewItem;
    }

    public long getCraftPulseGameTime() {
        return craftPulseGameTime;
    }

    public void setPreviewItem(ItemStack stack) {
        ItemStack copy = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        if (!copy.isEmpty()) {
            copy.setCount(1);
        }
        if (ItemStack.matches(this.previewItem, copy)) {
            return;
        }
        this.previewItem = copy;
        syncToClients();
    }

    public void triggerCraftPulse(ItemStack crafted) {
        if (!crafted.isEmpty()) {
            ItemStack copy = crafted.copy();
            copy.setCount(1);
            this.previewItem = copy;
        }
        if (this.level != null) {
            this.craftPulseGameTime = this.level.getGameTime();
        }
        syncToClients();
    }

    private void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.totallyspies.woohp_crafting_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new WoohpCraftingMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!previewItem.isEmpty()) {
            tag.put(TAG_PREVIEW, previewItem.save(new CompoundTag()));
        }
        tag.putLong(TAG_CRAFT_PULSE, craftPulseGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        previewItem = tag.contains(TAG_PREVIEW) ? ItemStack.of(tag.getCompound(TAG_PREVIEW)) : ItemStack.EMPTY;
        craftPulseGameTime = tag.contains(TAG_CRAFT_PULSE) ? tag.getLong(TAG_CRAFT_PULSE) : -100L;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
