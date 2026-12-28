package com.totallyspies.blockentity;

import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GadgetDisplayBlockEntity extends BlockEntity {
    private static final String TAG_GADGET = "Gadget";
    private ItemStack gadget = ItemStack.EMPTY;

    public GadgetDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GADGET_DISPLAY.get(), pos, state);
    }

    public ItemStack getGadget() {
        return gadget;
    }

    public void setGadget(ItemStack stack) {
        gadget = stack;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!gadget.isEmpty()) {
            tag.put(TAG_GADGET, gadget.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        gadget = ItemStack.of(tag.getCompound(TAG_GADGET));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
