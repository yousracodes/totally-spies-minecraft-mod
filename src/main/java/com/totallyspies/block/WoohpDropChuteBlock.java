package com.totallyspies.block;

import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpHeadquartersBuilder;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Iconic WOOHP Suction Floor Chute!
 * Right-click (or crouch on top) opens the floor iris with swirling particles and launches the spy straight to Jerry's Briefing Area or cycles HQ floors.
 * Event-driven via scheduleTick: zero BlockEntity, zero continuous server tick.
 */
public class WoohpDropChuteBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);

    public WoohpDropChuteBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            triggerSuction(serverLevel, pos, state, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // stepOn never fires here: the chute is only 2 pixels tall, so the game reports the block below it.
        // Launch from the scheduled tick instead of teleporting in the middle of the player's own movement.
        if (level instanceof ServerLevel serverLevel && !state.getValue(ACTIVE) && isCrouchingOnTop(entity, pos)
                && !serverLevel.getBlockTicks().hasScheduledTick(pos, this)) {
            serverLevel.scheduleTick(pos, this, 1);
        }
    }

    private static boolean isCrouchingOnTop(Entity entity, BlockPos pos) {
        return entity instanceof ServerPlayer player && player.isShiftKeyDown() && !player.isSpectator()
                && player.blockPosition().equals(pos);
    }

    private void triggerSuction(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        level.setBlock(pos, state.setValue(ACTIVE, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, 22);

        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.55F);
        level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 18, 0.35D, 0.2D, 0.35D, 0.15D);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 10, 0.25D, 0.4D, 0.25D, 0.05D);

        if (level.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            int y = player.blockPosition().getY();
            double destX;
            double destY;
            double destZ;
            String label;
            if (y < WoohpHeadquartersBuilder.FLOOR_2_Y) {
                // Launch straight into Jerry's Briefing Area on Floor 2!
                destX = 0.5D;
                destY = WoohpHeadquartersBuilder.FLOOR_2_Y + 1.0D;
                destZ = -6.5D;
                label = "WHOOSH! Dropped straight into Jerry's Briefing Area!";
            } else {
                // Drop back down to Floor 0 Arrival Lobby
                destX = 0.5D;
                destY = WoohpHeadquartersBuilder.FLOOR_0_Y + 1.0D;
                destZ = 10.5D;
                label = "WHOOSH! Returned to Arrival Lobby!";
            }
            player.teleportTo(level, destX, destY, destZ, player.getYRot(), player.getXRot());
            player.fallDistance = 0.0F;
            level.playSound(null, BlockPos.containing(destX, destY, destZ), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 1.65F);
            level.sendParticles(ParticleTypes.END_ROD, destX, destY + 0.8D, destZ, 14, 0.35D, 0.5D, 0.35D, 0.04D);
            player.displayClientMessage(Component.literal(label).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            WoohpTeleportService.executeTeleport(player, false);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) {
            level.setBlock(pos, state.setValue(ACTIVE, false), Block.UPDATE_ALL);
            return;
        }
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos))) {
            if (isCrouchingOnTop(player, pos)) {
                triggerSuction(level, pos, state, player);
                return;
            }
        }
    }
}
