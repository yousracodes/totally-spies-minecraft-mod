package com.totallyspies.block.glam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 3x3x1 Glam Gadget Vanity Wall: heart mirror, lit shelves with 8 floating gadgets, vanity counter. */
public class GlamVanityWallBlock extends GlamMultiblockBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);

    public GlamVanityWallBlock(Properties props) {
        super(props.noOcclusion().lightLevel(s -> GlamShapeData.VanityWall.LIGHT[s.getValue(PART)]),
                1, GlamShapeData.VanityWall.OUTLINE, GlamShapeData.VanityWall.COLLISION);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(PART, CONTROLLER));
    }

    @Override public IntegerProperty partProperty() { return PART; }
    @Override public double[][] gadgetAnchors() { return GlamShapeData.VanityWall.GADGETS; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useGadgets(state, level, pos, player, hand, hit);
    }
}
