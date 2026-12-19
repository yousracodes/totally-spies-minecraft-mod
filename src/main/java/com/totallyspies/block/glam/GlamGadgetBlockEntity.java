package com.totallyspies.block.glam;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.network.SpySuitSync;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.spy.ServerCustomOutfitStore;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/** Lives on the controller cell. Holds the gadgets that float and spin on the shelves / racks, plus Dressing Pod transform FX. */
public class GlamGadgetBlockEntity extends BlockEntity {
    public static final int TRANSFORM_DURATION = 36;
    private static final int SWAP_TICK = TRANSFORM_DURATION / 2;

    /** Structure-pixel center of the glowing floor ring inside the Dressing Pod. */
    public static final double[] POD_STAND_ANCHOR = {24.0, 3.25, 24.0};

    private final NonNullList<ItemStack> items;

    // Synced transformation animation state (Dressing Pod)
    private int transformTicks;
    private int transformColorRgb = 0xFF5FB8;
    @Nullable
    private UUID transformingPlayerId;

    // Server-only pending outfit applied at the midpoint flash of the sweep
    @Nullable
    private SpyOutfit pendingOutfit;
    private byte[] pendingCustomPng = new byte[0];
    private boolean swappedOutfit;

    public GlamGadgetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLAM_GADGETS.get(), pos, state);
        int n = state.getBlock() instanceof GlamMultiblockBlock gm ? gm.gadgetAnchors().length : 12;
        this.items = NonNullList.withSize(n, ItemStack.EMPTY);
    }

    public int size() { return items.size(); }
    public ItemStack getItem(int i) { return items.get(i); }

    public void setItem(int i, ItemStack stack) {
        items.set(i, stack);
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public int firstEmptySlot() {
        for (int i = 0; i < items.size(); i++) if (items.get(i).isEmpty()) return i;
        return -1;
    }

    public int lastFilledSlot() {
        for (int i = items.size() - 1; i >= 0; i--) if (!items.get(i).isEmpty()) return i;
        return -1;
    }

    public void dropAll(Level level, BlockPos pos) {
        for (ItemStack s : items) if (!s.isEmpty()) Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, s);
        items.replaceAll(s -> ItemStack.EMPTY);
    }

    public boolean isTransforming() {
        return transformTicks > 0;
    }

    public int getTransformTicks() {
        return transformTicks;
    }

    public int getTransformColorRgb() {
        return transformColorRgb;
    }

    @Nullable
    public UUID getTransformingPlayerId() {
        return transformingPlayerId;
    }

    /** Normalized animation progress 0..1 (0 = start, 1 = end). */
    public float getTransformProgress(float partialTick) {
        if (transformTicks <= 0) return 0.0F;
        float remaining = Math.max(0.0F, transformTicks - partialTick);
        return Mth.clamp(1.0F - (remaining / (float) TRANSFORM_DURATION), 0.0F, 1.0F);
    }

    /** World position of the pod's glowing standing pad. */
    public Vec3 getPodStandWorldPos() {
        Direction facing = getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
                ? getBlockState().getValue(HorizontalDirectionalBlock.FACING)
                : Direction.NORTH;
        Vec3 local = GlamMultiblockBlock.structureToLocal(POD_STAND_ANCHOR, facing);
        return local.add(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    /** Starts the multiplayer-visible sweeping holographic transformation in the Dressing Pod. */
    public void startTransformation(ServerPlayer player, SpyOutfit targetOutfit, @Nullable byte[] customPngBytes) {
        SpyOutfit safe = targetOutfit == null ? SpyOutfit.EMPTY : targetOutfit;
        this.pendingOutfit = safe;
        this.pendingCustomPng = customPngBytes == null ? new byte[0] : customPngBytes;
        this.swappedOutfit = false;
        this.transformingPlayerId = player.getUUID();
        this.transformColorRgb = safe.hasAnyVisualLayer() ? safe.resolveHologramRgb() : 0xFF5FB8;
        this.transformTicks = TRANSFORM_DURATION;

        // Position player neatly on the glowing turntable pad facing outward
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        Vec3 stand = getPodStandWorldPos();
        if (player.position().distanceToSqr(stand) <= 25.0D) {
            player.teleportTo(stand.x, stand.y, stand.z);
            float outYaw = facing.toYRot();
            player.setYRot(outYaw);
            player.setYBodyRot(outYaw);
            player.setYHeadRot(outYaw);
        }

        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.75F, 1.45F);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GlamGadgetBlockEntity be) {
        if (be.transformTicks <= 0) {
            return;
        }
        be.transformTicks--;

        Vec3 center = be.getPodStandWorldPos();
        float progress = 1.0F - (be.transformTicks / (float) TRANSFORM_DURATION);
        // Sweep floor -> head -> floor
        float sweep = progress < 0.5F ? (progress * 2.0F) : ((1.0F - progress) * 2.0F);
        double ringY = center.y + 0.12D + sweep * 1.95D;

        if (level instanceof ServerLevel serverLevel) {
            float r = ((be.transformColorRgb >> 16) & 0xFF) / 255.0F;
            float g = ((be.transformColorRgb >> 8) & 0xFF) / 255.0F;
            float b = (be.transformColorRgb & 0xFF) / 255.0F;
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), 0.95F);

            for (int i = 0; i < 6; i++) {
                double angle = (level.getGameTime() * 0.45D) + (i * (Math.PI * 2.0D / 6.0D));
                double px = center.x + Math.cos(angle) * 0.62D;
                double pz = center.z + Math.sin(angle) * 0.62D;
                serverLevel.sendParticles(dust, px, ringY, pz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            if ((be.transformTicks & 1) == 0) {
                double angle = level.getGameTime() * 0.7D;
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        center.x + Math.cos(angle) * 0.52D,
                        ringY,
                        center.z + Math.sin(angle) * 0.52D,
                        1, 0.05D, 0.05D, 0.05D, 0.01D);
            }

            // Midpoint flash: actually equip the new outfit!
            if (!be.swappedOutfit && be.transformTicks <= SWAP_TICK) {
                be.swappedOutfit = true;
                be.applyPendingOutfit(serverLevel, pos, state);
            }
        }

        if (be.transformTicks == 0) {
            be.transformingPlayerId = null;
            be.pendingOutfit = null;
            be.pendingCustomPng = new byte[0];
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, GlamGadgetBlockEntity be) {
        if (be.transformTicks <= 0) {
            return;
        }
        be.transformTicks--;
    }

    private void applyPendingOutfit(ServerLevel level, BlockPos pos, BlockState state) {
        if (transformingPlayerId == null || pendingOutfit == null) {
            return;
        }
        Player found = level.getPlayerByUUID(transformingPlayerId);
        if (!(found instanceof ServerPlayer player)) {
            return;
        }

        SpyOutfit safeOutfit = pendingOutfit;
        AgentDataHelper.get(player).ifPresent(agentData -> {
            if (safeOutfit.hasCustomLayer() && ServerCustomOutfitStore.isValid64x64Png(pendingCustomPng)) {
                ServerCustomOutfitStore.put(player.getUUID(), safeOutfit.customTextureId(), pendingCustomPng);
            } else if (!safeOutfit.hasCustomLayer()) {
                ServerCustomOutfitStore.clear(player.getUUID());
            }
            agentData.setActiveOutfit(safeOutfit);
            SpySuitSync.syncToTracking(player, safeOutfit, true);
            AgentDataSync.sync(player, agentData);
        });

        // Sync the pod mannequin suit color if the chosen base suit matches Sam / Clover / Alex
        if (state.getBlock() instanceof WoohpDressingPodBlock podBlock) {
            WoohpDressingPodBlock.Suit matchedSuit = matchPodSuit(safeOutfit.baseSuit());
            if (matchedSuit != null && state.getValue(WoohpDressingPodBlock.SUIT) != matchedSuit) {
                Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
                for (int part = 0; part < podBlock.partCount(); part++) {
                    BlockPos p = GlamMultiblockBlock.cellPos(pos, facing, part);
                    BlockState s = level.getBlockState(p);
                    if (s.is(podBlock)) {
                        level.setBlock(p, s.setValue(WoohpDressingPodBlock.SUIT, matchedSuit), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        Vec3 center = getPodStandWorldPos();
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.35F);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.85F, 1.3F);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 1.0D, center.z, 22, 0.42D, 0.65D, 0.42D, 0.06D);
    }

    @Nullable
    private static WoohpDressingPodBlock.Suit matchPodSuit(SpySuit suit) {
        if (suit == null) return null;
        return switch (suit) {
            case SAM -> WoohpDressingPodBlock.Suit.SAM;
            case RED -> WoohpDressingPodBlock.Suit.CLOVER;
            case ALEX -> WoohpDressingPodBlock.Suit.ALEX;
            default -> null;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items, true);
        if (transformTicks > 0) {
            tag.putInt("TransformTicks", transformTicks);
            tag.putInt("TransformColor", transformColorRgb);
            if (transformingPlayerId != null) {
                tag.putUUID("TransformPlayer", transformingPlayerId);
            }
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.replaceAll(s -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        this.transformTicks = tag.getInt("TransformTicks");
        this.transformColorRgb = tag.contains("TransformColor") ? tag.getInt("TransformColor") : 0xFF5FB8;
        this.transformingPlayerId = tag.hasUUID("TransformPlayer") ? tag.getUUID("TransformPlayer") : null;
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** The structure is up to 3x3x3, so don't let the renderer get culled when the controller is off screen. */
    @Override
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3); }
}
