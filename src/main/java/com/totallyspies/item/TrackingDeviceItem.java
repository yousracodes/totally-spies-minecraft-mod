package com.totallyspies.item;

import com.totallyspies.blockentity.TrackingDeviceBlockEntity;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.tracker.TrackerEvents;
import com.totallyspies.tracker.TrackerWorldData;
import com.totallyspies.world.WoohpProtectionEvents;
import com.totallyspies.world.WoohpTeleportService;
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
    public static final String TAG_TRACKER_FREQ = "TrackerFreq";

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

    @Nullable
    public static String getFrequency(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        String freq = tag.getString(TAG_TRACKER_FREQ);
        return CompowderItem.isValidFrequency(freq) ? freq : null;
    }

    public static boolean isLinked(ItemStack stack) {
        return getTrackerId(stack) != null && (getFrequency(stack) != null || getOwnerId(stack) != null);
    }

    public static void pairChipToFrequency(ServerLevel serverLevel, ServerPlayer player, ItemStack stack, String frequency) {
        if (!CompowderItem.isValidFrequency(frequency)) {
            return;
        }
        // Split 1 chip when pairing a stack so two chips never share the same TrackerId
        ItemStack targetStack = stack.getCount() > 1 ? stack.split(1) : stack;
        boolean splitOff = targetStack != stack;

        CompoundTag tag = targetStack.getOrCreateTag();
        UUID trackerId = (!splitOff && tag.hasUUID(TAG_TRACKER_ID)) ? tag.getUUID(TAG_TRACKER_ID) : UUID.randomUUID();
        tag.putUUID(TAG_TRACKER_ID, trackerId);
        tag.putString(TAG_TRACKER_FREQ, frequency);
        tag.putUUID(TAG_TRACKER_OWNER, player.getUUID());
        tag.putString(TAG_TRACKER_OWNER_NAME, player.getGameProfile().getName());

        if (splitOff) {
            if (!player.getInventory().add(targetStack)) {
                player.drop(targetStack, false);
            }
        }

        String chipName = resolveChipName(targetStack, player.getGameProfile().getName());
        TrackerWorldData.get(serverLevel).registerPlayerChip(trackerId, player.getUUID(), frequency, chipName, player);

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.7F);
        player.displayClientMessage(
                Component.literal("Chip '" + chipName + "' paired to CH-" + frequency + "! Keep in any player's inventory or plant on a mob/block.")
                        .withStyle(ChatFormatting.AQUA),
                true
        );
        TrackerEvents.syncFrequency(serverLevel.getServer(), frequency);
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
            // Preserve pre-paired frequency so teammates can plant a chip linked to another agent's channel
            String frequency = getFrequency(stack);
            UUID ownerId = getOwnerId(stack);
            if (frequency == null) {
                ItemStack compowder = WoohpTeleportService.findCompowder(serverPlayer);
                if (compowder.isEmpty()) {
                    serverPlayer.displayClientMessage(
                            Component.literal("You need a Compowder (or a pre-paired chip) to activate this tracker!")
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                    return InteractionResult.FAIL;
                }
                frequency = CompowderItem.getOrCreateFrequency(compowder);
                ownerId = serverPlayer.getUUID();
            } else if (ownerId == null) {
                ownerId = serverPlayer.getUUID();
            }

            UUID existingId = stack.getCount() == 1 ? getTrackerId(stack) : null;
            String chipName = resolveChipName(stack, target.getDisplayName().getString());
            TrackerWorldData data = TrackerWorldData.get(serverLevel);
            data.addMobTracker(existingId, ownerId, frequency, chipName, target);

            serverLevel.playSound(null, target.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.8F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    8, 0.25D, 0.25D, 0.25D, 0.02D);

            serverPlayer.displayClientMessage(
                    Component.literal("Tracking Chip '" + chipName + "' implanted on " + target.getDisplayName().getString() + " (CH-" + frequency + ")!")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );

            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            TrackerEvents.syncFrequency(serverLevel.getServer(), frequency);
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
            String frequency = getFrequency(stack);
            UUID ownerId = getOwnerId(stack);
            if (frequency == null) {
                ItemStack compowder = WoohpTeleportService.findCompowder(serverPlayer);
                if (compowder.isEmpty()) {
                    serverPlayer.displayClientMessage(
                            Component.literal("You need a Compowder (or a pre-paired chip) to activate this tracker!")
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                    return InteractionResult.FAIL;
                }
                frequency = CompowderItem.getOrCreateFrequency(compowder);
                ownerId = serverPlayer.getUUID();
            } else if (ownerId == null) {
                ownerId = serverPlayer.getUUID();
            }

            UUID existingId = stack.getCount() == 1 ? getTrackerId(stack) : null;
            String chipName = resolveChipName(stack, "Block Tracker");

            if (!serverLevel.setBlock(placePos, state, 3)) {
                return InteractionResult.FAIL;
            }
            WoohpProtectionEvents.markPlayerPlaced(serverLevel, placePos);

            TrackerWorldData data = TrackerWorldData.get(serverLevel);
            UUID trackerId = data.addBlockTracker(existingId, ownerId, frequency, chipName, serverLevel, placePos);

            if (serverLevel.getBlockEntity(placePos) instanceof TrackingDeviceBlockEntity be) {
                be.setTrackerData(trackerId, ownerId, frequency, chipName);
            }

            serverLevel.playSound(null, placePos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.8F, 1.6F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    placePos.getX() + 0.5D, placePos.getY() + 0.25D, placePos.getZ() + 0.5D,
                    6, 0.15D, 0.15D, 0.15D, 0.01D);

            serverPlayer.displayClientMessage(
                    Component.literal("Tracking Chip '" + chipName + "' planted at "
                            + placePos.getX() + ", " + placePos.getY() + ", " + placePos.getZ() + " (CH-" + frequency + ")!")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );

            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            TrackerEvents.syncFrequency(serverLevel.getServer(), frequency);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            // Stealth lock: another player right-clicking an already-paired chip cannot hijack or overwrite its frequency
            UUID existingOwner = getOwnerId(stack);
            if (isLinked(stack) && existingOwner != null && !serverPlayer.getUUID().equals(existingOwner)) {
                return InteractionResultHolder.pass(stack);
            }

            ItemStack compowder = WoohpTeleportService.findCompowder(serverPlayer);
            if (compowder.isEmpty()) {
                serverPlayer.displayClientMessage(
                        Component.literal("You need a Compowder to pair this tracking chip!")
                                .withStyle(ChatFormatting.RED),
                        true
                );
                return InteractionResultHolder.fail(stack);
            }

            String freq = CompowderItem.getOrCreateFrequency(compowder);
            pairChipToFrequency(serverLevel, serverPlayer, stack, freq);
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
        String freq = getFrequency(stack);
        if (freq != null) {
            tooltip.add(Component.literal("Paired Channel: CH-" + freq).withStyle(ChatFormatting.AQUA));
        } else if (isLinked(stack)) {
            String owner = getOwnerName(stack);
            tooltip.add(Component.literal("Linked to: " + (owner.isEmpty() ? "Compowder" : owner))
                    .withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Unlinked Chip (requires Compowder)").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Rename on an Anvil to label it").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("R-Click Mob: Implant | R-Click Block: Plant").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("R-Click Air or Compowder: Pair to Channel").withStyle(ChatFormatting.DARK_GRAY));
    }
}
