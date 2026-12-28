package com.totallyspies.block;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoohpBlockGameTests {
    private static final String TEMPLATE = "hoverboard_test";
    private static final BlockPos LEFT = new BlockPos(3, 2, 3);
    private static final BlockPos RIGHT = LEFT.east();

    @GameTest(template = TEMPLATE)
    public static void frostedPaneStaysFrostedWhenItsNeighborIsToggled(GameTestHelper helper) {
        helper.setBlock(LEFT, ModBlocks.WOOHP_SMART_GLASS.get());
        helper.setBlock(RIGHT, ModBlocks.WOOHP_SMART_GLASS.get());
        helper.useBlock(LEFT);
        helper.useBlock(RIGHT);
        helper.assertBlockProperty(LEFT, WoohpSmartGlassBlock.FROSTED, true);
        helper.assertBlockProperty(RIGHT, WoohpSmartGlassBlock.FROSTED, true);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void redstoneStillSwitchesSmartGlass(GameTestHelper helper) {
        helper.setBlock(LEFT, ModBlocks.WOOHP_SMART_GLASS.get());
        helper.setBlock(RIGHT, Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(LEFT, WoohpSmartGlassBlock.FROSTED, true);
        helper.setBlock(RIGHT, Blocks.AIR);
        helper.assertBlockProperty(LEFT, WoohpSmartGlassBlock.FROSTED, false);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void pairedSlidingDoorsOpenTogetherAndAutoClose(GameTestHelper helper) {
        door(helper, LEFT);
        door(helper, RIGHT);
        helper.useBlock(LEFT);
        assertDoor(helper, LEFT, true);
        assertDoor(helper, RIGHT, true);
        helper.runAfterDelay(110, () -> {
            assertDoor(helper, LEFT, false);
            assertDoor(helper, RIGHT, false);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void redstoneStillMovesSlidingDoor(GameTestHelper helper) {
        door(helper, LEFT);
        BlockPos above = LEFT.above(2);
        helper.setBlock(above, Blocks.REDSTONE_BLOCK);
        assertDoor(helper, LEFT, true);
        helper.setBlock(above, Blocks.AIR);
        assertDoor(helper, LEFT, false);
        helper.succeed();
    }

    private static void door(GameTestHelper helper, BlockPos lower) {
        BlockState state = ModBlocks.WOOHP_SLIDING_DOOR.get().defaultBlockState()
                .setValue(WoohpSlidingDoorBlock.FACING, Direction.SOUTH);
        helper.setBlock(lower.below(), Blocks.STONE);
        // Place both halves before notifying neighbors, like the item does
        helper.getLevel().setBlock(helper.absolutePos(lower), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        helper.getLevel().setBlock(helper.absolutePos(lower.above()),
                state.setValue(WoohpSlidingDoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    private static void assertDoor(GameTestHelper helper, BlockPos lower, boolean open) {
        helper.assertBlockProperty(lower, WoohpSlidingDoorBlock.OPEN, open);
        helper.assertBlockProperty(lower.above(), WoohpSlidingDoorBlock.OPEN, open);
    }

    private WoohpBlockGameTests() {
    }
}
