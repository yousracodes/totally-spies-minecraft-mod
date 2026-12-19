package com.totallyspies.block.glam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared logic for the Glam furniture multiblocks.
 *
 * Every cell of the structure is this same block with a PART index (x + 3*y + 9*z in the
 * north-facing model). The controller cell (front-centre-bottom) owns the block entity that
 * stores the floating gadgets. Breaking any cell removes the whole structure and drops one item.
 */
public abstract class GlamMultiblockBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** Controller cell (front-centre-bottom): x=1, y=0, z=0. */
    public static final int CONTROLLER = 1;

    private final int sizeZ;
    private final VoxelShape[][] outline;    // [facing 2D value][part]
    private final VoxelShape[][] collision;

    protected GlamMultiblockBlock(Properties props, int sizeZ, double[][][] outlineBoxes, double[][][] collisionBoxes) {
        super(props);
        this.sizeZ = sizeZ;
        this.outline = bake(outlineBoxes);
        this.collision = bake(collisionBoxes);
    }

    /** The PART property (0..8 for 3x3x1, 0..26 for 3x3x3). Must be a static field in the subclass. */
    public abstract IntegerProperty partProperty();

    /** Gadget centres in structure pixels (0..48), north-facing. */
    public abstract double[][] gadgetAnchors();

    public int partCount() { return 9 * sizeZ; }

    // ------------------------------------------------------------------ geometry helpers

    /** Number of clockwise quarter turns (seen from above) from NORTH to the given facing. */
    static int turns(Direction facing) {
        return switch (facing) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; };
    }

    /** Rotates a horizontal offset clockwise (seen from above) by the given number of quarter turns. */
    static int[] rotate(int dx, int dz, int turns) {
        for (int i = 0; i < turns; i++) { int t = dx; dx = -dz; dz = t; }
        return new int[]{dx, dz};
    }

    static int[] cellOf(int part) { return new int[]{part % 3, (part / 3) % 3, part / 9}; }

    /** World position of a structure cell, given the controller position and facing. */
    public static BlockPos cellPos(BlockPos controller, Direction facing, int part) {
        int[] c = cellOf(part);
        int[] r = rotate(c[0] - 1, c[2], turns(facing));
        return controller.offset(r[0], c[1], r[1]);
    }

    public BlockPos controllerPos(BlockPos pos, BlockState state) {
        int[] c = cellOf(state.getValue(partProperty()));
        int[] r = rotate(c[0] - 1, c[2], turns(state.getValue(FACING)));
        return pos.offset(-r[0], -c[1], -r[1]);
    }

    /** Rotates a structure-pixel point to world coordinates relative to the controller block origin. */
    public static Vec3 structureToLocal(double[] p, Direction facing) {
        double a = p[0] / 16.0 - 1.0 - 0.5, b = p[2] / 16.0 - 0.5;
        for (int i = 0, n = turns(facing); i < n; i++) { double t = a; a = -b; b = t; }
        return new Vec3(a + 0.5, p[1] / 16.0, b + 0.5);
    }

    private VoxelShape[][] bake(double[][][] boxes) {
        VoxelShape[][] out = new VoxelShape[4][boxes.length];
        for (int t = 0; t < 4; t++) {
            for (int part = 0; part < boxes.length; part++) {
                VoxelShape s = Shapes.empty();
                for (double[] b : boxes[part]) {
                    double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
                    for (int i = 0; i < t; i++) {   // (x, z) -> (16 - z, x)
                        double nx0 = 16 - z1, nx1 = 16 - z0;
                        z0 = x0; z1 = x1; x0 = nx0; x1 = nx1;
                    }
                    s = Shapes.or(s, Block.box(x0, b[1], z0, x1, b[4], z1));
                }
                out[t][part] = s.optimize();
            }
        }
        return out;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return outline[turns(state.getValue(FACING))][state.getValue(partProperty())];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return collision[turns(state.getValue(FACING))][state.getValue(partProperty())];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    // ------------------------------------------------------------------ placement / removal

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();   // front faces the player
        Level level = ctx.getLevel();
        BlockPos origin = ctx.getClickedPos();
        for (int part = 0; part < partCount(); part++) {
            BlockPos p = cellPos(origin, facing, part);
            if (p.equals(origin)) continue;
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(ctx)) return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(partProperty(), CONTROLLER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        for (int part = 0; part < partCount(); part++) {
            if (part == CONTROLLER) continue;
            level.setBlock(cellPos(pos, facing, part), state.setValue(partProperty(), part), Block.UPDATE_ALL);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (state.is(newState.getBlock())) {           // only a property changed (e.g. suit colour)
            super.onRemove(state, level, pos, newState, moved);
            return;
        }
        if (state.getValue(partProperty()) == CONTROLLER && level.getBlockEntity(pos) instanceof GlamGadgetBlockEntity be) {
            be.dropAll(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
        // take the rest of the structure with it, without extra drops
        BlockPos controller = controllerPos(pos, state);
        Direction facing = state.getValue(FACING);
        for (int part = 0; part < partCount(); part++) {
            BlockPos p = cellPos(controller, facing, part);
            if (p.equals(pos)) continue;
            BlockState other = level.getBlockState(p);
            if (other.is(this) && other.getValue(partProperty()) == part && other.getValue(FACING) == facing) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
    }

    // ------------------------------------------------------------------ gadgets

    @Nullable
    protected GlamGadgetBlockEntity controllerEntity(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(controllerPos(pos, state)) instanceof GlamGadgetBlockEntity be ? be : null;
    }

    /** Index of the gadget anchor closest to where the player clicked. */
    protected int nearestAnchor(BlockPos pos, BlockState state, Vec3 hit) {
        BlockPos c = controllerPos(pos, state);
        Direction facing = state.getValue(FACING);
        double[][] anchors = gadgetAnchors();
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < anchors.length; i++) {
            Vec3 a = structureToLocal(anchors[i], facing).add(c.getX(), c.getY(), c.getZ());
            double d = a.distanceToSqr(hit);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    /** Right-click with an item: put one on the nearest shelf spot. Empty hand: take it back. */
    protected InteractionResult useGadgets(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        GlamGadgetBlockEntity be = controllerEntity(level, pos, state);
        if (be == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        int slot = nearestAnchor(pos, state, hit.getLocation());
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            int target = be.getItem(slot).isEmpty() ? slot : be.firstEmptySlot();
            if (target < 0) return InteractionResult.CONSUME;
            be.setItem(target, held.copyWithCount(1));
            if (!player.getAbilities().instabuild) held.shrink(1);
        } else {
            int target = !be.getItem(slot).isEmpty() ? slot : be.lastFilledSlot();
            if (target < 0) return InteractionResult.PASS;
            player.setItemInHand(hand, be.getItem(target).copy());
            be.setItem(target, ItemStack.EMPTY);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(partProperty()) == CONTROLLER ? new GlamGadgetBlockEntity(pos, state) : null;
    }
}
