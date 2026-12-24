package com.totallyspies.item;

import com.totallyspies.block.CompowderBlock;
import com.totallyspies.blockentity.CompowderBlockEntity;
import com.totallyspies.client.ClientHooks;
import com.totallyspies.client.CompowderItemRenderer;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public class CompowderItem extends Item {
    private static final String TAG_OPEN = "Open";
    public static final String TAG_FREQUENCY = "Frequency";

    public CompowderItem(Properties properties) {
        super(properties);
    }

    public static boolean isValidFrequency(@Nullable String freq) {
        if (freq == null || freq.length() != 4) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            char c = freq.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    public static String generateRandomFrequency() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    @Nullable
    public static String getFrequency(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        String freq = tag.getString(TAG_FREQUENCY);
        return isValidFrequency(freq) ? freq : null;
    }

    public static String getOrCreateFrequency(ItemStack stack) {
        String existing = getFrequency(stack);
        if (existing != null) {
            return existing;
        }
        String generated = generateRandomFrequency();
        setFrequency(stack, generated);
        return generated;
    }

    public static void setFrequency(ItemStack stack, String frequency) {
        if (stack == null || stack.isEmpty() || !isValidFrequency(frequency)) {
            return;
        }
        stack.getOrCreateTag().putString(TAG_FREQUENCY, frequency);
    }

    public static boolean isOpen(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_OPEN);
    }

    public static void setOpen(ItemStack stack, boolean open) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        stack.getOrCreateTag().putBoolean(TAG_OPEN, open);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CompowderItemRenderer.clientExtension());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPlaceContext placeContext = new BlockPlaceContext(context);
        BlockPos pos = placeContext.getClickedPos();
        if (!placeContext.canPlace()) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        BlockState state = ModBlocks.COMPOWDER.get()
                .defaultBlockState()
                .setValue(CompowderBlock.FACING, player.getDirection().getOpposite())
                .setValue(CompowderBlock.OPEN, isOpen(stack));

        if (!level.isClientSide) {
            if (!level.setBlock(pos, state, 11)) {
                return InteractionResult.FAIL;
            }
            WoohpProtectionEvents.markPlayerPlaced(level, pos);
            if (level.getBlockEntity(pos) instanceof CompowderBlockEntity be) {
                be.loadFromItemStack(stack);
            }
            level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.7F, 1.35F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean open = isOpen(stack);

        // Shift + Right-Click closes the Compowder if it is open
        if (player.isShiftKeyDown()) {
            if (open) {
                setOpen(stack, false);
                if (level.isClientSide) {
                    level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.45F, 1.65F, false);
                }
                player.getCooldowns().addCooldown(this, 6);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            return InteractionResultHolder.pass(stack);
        }

        // First Right-Click when closed: flip open the 3D clamshell (do not open GUI yet)
        if (!open) {
            setOpen(stack, true);
            if (level.isClientSide) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.45F, 1.75F, false);
                level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.45F, 1.55F, false);
            }
            player.getCooldowns().addCooldown(this, 8);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // Second Right-Click when already open: open the Compowder OS GUI
        if (level.isClientSide) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                    SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.55F, 1.45F, false);
            ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.OPEN_SYNC));
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::openCompowderScreen);
        }

        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String freq = getFrequency(stack);
        if (freq != null) {
            tooltip.add(Component.literal("Tracker Channel: CH-" + freq).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Tracker Channel: Auto-assign on use").withStyle(ChatFormatting.GRAY));
        }
    }
}
