package com.totallyspies.item;

import com.totallyspies.blockentity.TrackingDeviceBlockEntity;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.tracker.TrackerEvents;
import com.totallyspies.tracker.TrackerWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class TrackingDeviceItem extends Item {
    public static final String TAG_TRACKER_ID = "TrackerId";
    public static final String TAG_TRACKER_OWNER = "TrackerOwner";
    public static final String TAG_TRACKER_OWNER_NAME = "TrackerOwnerName";

    public TrackingDeviceItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static UUID getTrackerId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(TAG_TRACKER_ID) ? tag.getUUID(TAG_TRACKER_ID) : null;
    }

    @Nullable
    public static UUID getOwnerId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(TAG_TRACKER_OWNER) ? tag.getUUID(TAG_TRACKER_OWNER) : null;
    }

    public static String getOwnerName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getString(TAG_TRACKER_OWNER_NAME) : "";
    }

    public static boolean isLinked(ItemStack stack) {
        return getOwnerId(stack) != null && getTrackerId(stack) != null;
    }

    private static String resolveChipName(ItemStack stack, String fallback) {
        if (stack.hasCustomHoverName()) {
            String custom = stack.getHoverName().getString().trim();
            if (!custom.isEmpty()) {
                return custom;
            }
        }
        return fallback;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                        Component.literal("Right-click in air to link this chip, then place it in a player's inventory to track them.")
                                .withStyle(ChatFormatting.AQUA),
                        true
                );
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        if (player.level() instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            UUID existingId = getTrackerId(stack);
            String chipName = resolveChipName(stack, target.getDisplayName().getString());
            TrackerWorldData data = TrackerWorldData.get(serverLevel);
            data.addMobTracker(existingId, serverPlayer.getUUID(), chipName, target);

            serverLevel.playSound(null, target.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.8F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    8, 0.25D, 0.25D, 0.25D, 0.02D);

            serverPlayer.displayClientMessage(
                    Component.literal("Tracking Chip '" + chipName + "' implanted on " + target.getDisplayName().getString() + "!")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );

            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            TrackerEvents.syncToPlayer(serverPlayer);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPlaceContext placeContext = new BlockPlaceContext(context);
        BlockPos placePos = placeContext.getClickedPos();
        if (!placeContext.canPlace() || !level.getBlockState(placePos).canBeReplaced(placeContext)) {
            return InteractionResult.FAIL;
        }

        BlockState state = ModBlocks.TRACKING_DEVICE.get().getStateForPlacement(placeContext);
        if (state == null) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            ItemStack stack = context.getItemInHand();
            UUID existingId = getTrackerId(stack);
            String chipName = resolveChipName(stack, "Block Tracker");

            if (!serverLevel.setBlock(placePos, state, 3)) {
                return InteractionResult.FAIL;
            }

            TrackerWorldData data = TrackerWorldData.get(serverLevel);
            UUID trackerId = data.addBlockTracker(existingId, serverPlayer.getUUID(), chipName, serverLevel, placePos);

            if (serverLevel.getBlockEntity(placePos) instanceof TrackingDeviceBlockEntity be) {
                be.setTrackerData(trackerId, serverPlayer.getUUID(), chipName);
            }

            serverLevel.playSound(null, placePos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.8F, 1.6F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    placePos.getX() + 0.5D, placePos.getY() + 0.25D, placePos.getZ() + 0.5D,
                    6, 0.15D, 0.15D, 0.15D, 0.01D);

            serverPlayer.displayClientMessage(
                    Component.literal("Tracking Chip '" + chipName + "' planted at "
                            + placePos.getX() + ", " + placePos.getY() + ", " + placePos.getZ() + "!")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );

            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            TrackerEvents.syncToPlayer(serverPlayer);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            CompoundTag tag = stack.getOrCreateTag();
            UUID trackerId = tag.hasUUID(TAG_TRACKER_ID) ? tag.getUUID(TAG_TRACKER_ID) : UUID.randomUUID();
            tag.putUUID(TAG_TRACKER_ID, trackerId);
            tag.putUUID(TAG_TRACKER_OWNER, serverPlayer.getUUID());
            tag.putString(TAG_TRACKER_OWNER_NAME, serverPlayer.getGameProfile().getName());

            String chipName = resolveChipName(stack, serverPlayer.getGameProfile().getName());
            TrackerWorldData.get(serverLevel).registerPlayerChip(trackerId, serverPlayer.getUUID(), chipName, serverPlayer);

            serverLevel.playSound(null, serverPlayer.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.7F);
            serverPlayer.displayClientMessage(
                    Component.literal("Chip '" + chipName + "' linked to your Compowder! Keep in any player's inventory to track them.")
                            .withStyle(ChatFormatting.AQUA),
                    true
            );
            TrackerEvents.syncToPlayer(serverPlayer);
        }

        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isLinked(stack) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (isLinked(stack)) {
            String owner = getOwnerName(stack);
            tooltip.add(Component.literal("Linked to: " + (owner.isEmpty() ? "Compowder" : owner))
                    .withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Unlinked Chip").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Rename on an Anvil to label it").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("R-Click Mob: Implant | R-Click Block: Plant").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("R-Click Air: Link for Player Inventory Tracking").withStyle(ChatFormatting.DARK_GRAY));
    }
}
