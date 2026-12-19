package com.totallyspies.block.glam;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.OpenDressingPodPacket;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * 3x3x3 Mini WOOHP Dressing Pod: walk-in pink-glass alcove, spy suit on a turntable in the middle,
 * curved gadget racks (12 floating gadgets) on both sides.
 *
 * - Right-click with an item: places a floating gadget on the nearest rack spot.
 * - Right-click center (or empty racks) with an empty hand: steps onto the glowing turntable and
 *   opens the transparent holographic Dressing Pod wardrobe UI.
 * - Sneak + empty hand while standing inside the pod: zero-GUI quick-cycle through saved outfit
 *   presets with the sweeping pink holographic scanner-ring transformation!
 * - Sneak + empty hand from outside: cycles the pod mannequin suit (Sam / Clover / Alex).
 */
public class WoohpDressingPodBlock extends GlamMultiblockBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 26);
    public static final EnumProperty<Suit> SUIT = EnumProperty.create("suit", Suit.class);

    public enum Suit implements StringRepresentable {
        SAM("sam"), CLOVER("clover"), ALEX("alex");
        private final String name;
        Suit(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
        public Suit next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public WoohpDressingPodBlock(Properties props) {
        super(props.noOcclusion().lightLevel(s -> GlamShapeData.DressingPod.LIGHT[s.getValue(PART)]),
                3, GlamShapeData.DressingPod.OUTLINE, GlamShapeData.DressingPod.COLLISION);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(PART, CONTROLLER).setValue(SUIT, Suit.SAM));
    }

    @Override public IntegerProperty partProperty() { return PART; }
    @Override public double[][] gadgetAnchors() { return GlamShapeData.DressingPod.GADGETS; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, SUIT);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != CONTROLLER || type != ModBlockEntities.GLAM_GADGETS.get()) {
            return null;
        }
        return (lvl, p, st, be) -> {
            if (be instanceof GlamGadgetBlockEntity glamBe) {
                if (lvl.isClientSide) {
                    GlamGadgetBlockEntity.clientTick(lvl, p, st, glamBe);
                } else {
                    GlamGadgetBlockEntity.serverTick(lvl, p, st, glamBe);
                }
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos controller = controllerPos(pos, state);
        Direction facing = state.getValue(FACING);
        GlamGadgetBlockEntity be = controllerEntity(level, pos, state);

        // Sneak + empty hand: quick-change preset inside pod, or cycle display mannequin from outside
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && be != null) {
                Vec3 stand = be.getPodStandWorldPos();
                if (serverPlayer.position().distanceToSqr(stand) <= 2.25D) {
                    quickCyclePresetInPod(serverPlayer, be);
                } else {
                    Suit next = state.getValue(SUIT).next();
                    for (int part = 0; part < partCount(); part++) {
                        BlockPos p = cellPos(controller, facing, part);
                        BlockState s = level.getBlockState(p);
                        if (s.is(this)) level.setBlock(p, s.setValue(SUIT, next), Block.UPDATE_CLIENTS);
                    }
                    level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1f, 1.2f);
                    player.displayClientMessage(Component.translatable("block.totallyspies.woohp_dressing_pod.suit." + next.getSerializedName()), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Holding an item -> place floating gadget on the racks
        if (!player.getItemInHand(hand).isEmpty()) {
            return useGadgets(state, level, pos, player, hand, hit);
        }

        // Empty hand on side racks -> take back a gadget if any are displayed
        int cellX = state.getValue(PART) % 3;
        if (cellX != 1 && be != null && be.lastFilledSlot() >= 0) {
            return useGadgets(state, level, pos, player, hand, hit);
        }

        // Otherwise, step onto the glowing turntable pad and open the transparent Dressing Pod HUD
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && be != null) {
            Vec3 stand = be.getPodStandWorldPos();
            serverPlayer.teleportTo(stand.x, stand.y, stand.z);
            float outYaw = facing.toYRot();
            serverPlayer.setYRot(outYaw);
            serverPlayer.setYBodyRot(outYaw);
            serverPlayer.setYHeadRot(outYaw);
            AgentDataSync.sync(serverPlayer);
            level.playSound(null, controller, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.55F, 1.35F);
            ModNetworking.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new OpenDressingPodPacket(controller, facing)
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void quickCyclePresetInPod(ServerPlayer player, GlamGadgetBlockEntity be) {
        AgentDataHelper.get(player).ifPresent(data -> {
            SpyOutfit current = data.getActiveOutfit();
            int currentIdx = -1;
            for (int i = 0; i < SpyOutfit.PRESET_COUNT; i++) {
                if (data.getOutfitPreset(i).equals(current)) {
                    currentIdx = i;
                    break;
                }
            }
            int nextIdx = (currentIdx + 1) % SpyOutfit.PRESET_COUNT;
            SpyOutfit next = data.getOutfitPreset(nextIdx);
            be.startTransformation(player, next, null);
            player.displayClientMessage(
                    Component.literal("WOOHP Pod: Switching to Preset " + (nextIdx + 1) + " (" + next.baseSuit().getDisplayName() + ")"),
                    true
            );
        });
    }
}
