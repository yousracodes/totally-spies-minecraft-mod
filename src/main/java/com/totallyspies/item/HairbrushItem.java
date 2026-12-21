package com.totallyspies.item;

import com.totallyspies.entity.HairbrushGrappleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Pink Hairbrush Grappling Hook:
 * - Right-click to fire the grappling hook with a visible pink rope.
 * - While latched to a block:
 *   - Hold Right-click to reel yourself straight up vertically.
 *   - Use WASD / ZQSD to swing smoothly in any direction while hanging on the rope.
 *   - Shift + Right-click to let go of the hook.
 * - Hits dropped items: snatches nearby items straight to the player.
 * - Hits a mob: yanks the enemy toward the player and briefly staggers them.
 */
public class HairbrushItem extends Item {
    public static final int MAX_DURABILITY = 256;
    public static final int RELEASE_COOLDOWN_TICKS = 10;
    public static final int FIRE_COOLDOWN_TICKS = 4;

    public HairbrushItem(Properties properties) {
        super(properties);
    }

    public static boolean isHolding(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        return player.getMainHandItem().getItem() instanceof HairbrushItem
                || player.getOffhandItem().getItem() instanceof HairbrushItem;
    }

    public static boolean isReelingUp(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        return player.isUsingItem() && player.getUseItem().getItem() instanceof HairbrushItem;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        HairbrushGrappleEntity activeHook = HairbrushGrappleEntity.getActiveHook(player);
        if (activeHook != null && activeHook.isAlive()) {
            // Shift + Right-click lets go of the hook
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    activeHook.releaseFromOwner(true);
                }
                player.getCooldowns().addCooldown(this, RELEASE_COOLDOWN_TICKS);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }

            // Holding normal Right-click while latched reels the player up vertically
            if (activeHook.isLatchedToBlock()) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }

            return InteractionResultHolder.pass(stack);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.55F, 1.55F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.5F, 1.25F);

        if (!level.isClientSide) {
            HairbrushGrappleEntity hook = new HairbrushGrappleEntity(level, player, hand == InteractionHand.MAIN_HAND);
            hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.55F, 0.0F);
            level.addFreshEntity(hook);

            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
        }

        player.getCooldowns().addCooldown(this, FIRE_COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Items.IRON_INGOT) || super.isValidRepairItem(stack, repairCandidate);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.hairbrush.swing")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.hairbrush.rappel")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.hairbrush.snatch")
                .withStyle(ChatFormatting.AQUA));
    }
}
