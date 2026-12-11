package com.totallyspies.item;

import com.totallyspies.client.ClientHooks;
import com.totallyspies.client.CompowderItemRenderer;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

import java.util.function.Consumer;

public class CompowderItem extends Item {
    private static final String TAG_OPEN = "Open";

    public CompowderItem(Properties properties) {
        super(properties);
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
}
