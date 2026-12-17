package com.totallyspies.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Backlit WOOHP wall sign with 4 selectable wing plaques (0=WOOHP Emblem, 1=Gadget Lab, 2=Holodeck, 3=Jerry's Office).
 * Zero BlockEntity, zero tick.
 */
public class WoohpWallSignBlock extends WoohpWallDecorBlock {
    public static final IntegerProperty SIGN_TYPE = IntegerProperty.create("sign_type", 0, 3);
    private static final String[] SIGN_LABELS = {
            "WOOHP Emblem",
            "Gadget Lab",
            "Training Holodeck",
            "Jerry's Office"
    };

    public WoohpWallSignBlock(Properties properties) {
        super(properties, 1.0D, 3.0D, 14.5D, 15.0D, 13.0D, 16.0D);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(SIGN_TYPE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SIGN_TYPE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int nextType = (state.getValue(SIGN_TYPE) + 1) % 4;
        level.setBlock(pos, state.setValue(SIGN_TYPE, nextType), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.45F, 1.4F);
        player.displayClientMessage(Component.literal("WOOHP Sign: " + SIGN_LABELS[nextType])
                .withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }
}
