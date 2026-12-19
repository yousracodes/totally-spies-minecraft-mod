package com.totallyspies.item;

import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;
import java.util.List;

public class TurboShovelItem extends ShovelItem {
    private static final ThreadLocal<Boolean> IS_AREA_MINING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public TurboShovelItem(Tier tier, float attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.turbo_shovel.area")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.turbo_shovel.sneak")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        boolean result = super.mineBlock(stack, level, state, pos, entity);

        if (level.isClientSide || !(entity instanceof ServerPlayer serverPlayer)) {
            return result;
        }
        if (IS_AREA_MINING.get() || serverPlayer.isShiftKeyDown() || !isTurboDiggable(state)) {
            return result;
        }

        Direction.Axis planeAxis = getHitAxis(level, serverPlayer);
        IS_AREA_MINING.set(Boolean.TRUE);
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) {
                        continue;
                    }
                    if (stack.isEmpty()) {
                        return result;
                    }

                    BlockPos targetPos = offsetInPlane(pos, planeAxis, a, b);
                    if (WoohpProtectionEvents.isProtectedFromGadgets(level, targetPos, serverPlayer)) {
                        continue;
                    }
                    BlockState targetState = level.getBlockState(targetPos);
                    if (!isTurboDiggable(targetState)) {
                        continue;
                    }
                    if (targetState.getDestroySpeed(level, targetPos) < 0.0F) {
                        continue;
                    }

                    serverPlayer.gameMode.destroyBlock(targetPos);
                }
            }
        } finally {
            IS_AREA_MINING.set(Boolean.FALSE);
        }

        return result;
    }

    public static boolean isTurboDiggable(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(Tags.Blocks.GRAVEL)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SUSPICIOUS_GRAVEL)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.FARMLAND)
                || state.is(Blocks.SOUL_SAND)
                || state.is(Blocks.SOUL_SOIL);
    }

    private static Direction.Axis getHitAxis(Level level, Player player) {
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hitResult.getType() == HitResult.Type.BLOCK) {
            return hitResult.getDirection().getAxis();
        }
        return Direction.orderedByNearest(player)[0].getAxis();
    }

    private static BlockPos offsetInPlane(BlockPos origin, Direction.Axis axis, int a, int b) {
        return switch (axis) {
            case Y -> origin.offset(a, 0, b);
            case X -> origin.offset(0, a, b);
            case Z -> origin.offset(a, b, 0);
        };
    }
}
