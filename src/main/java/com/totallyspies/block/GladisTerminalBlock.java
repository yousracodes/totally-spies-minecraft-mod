package com.totallyspies.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * G.L.A.D.I.S. (Gadget Lending And Distribution Interactive System) Pillar.
 * Right-click with a damaged gadget/tool to recharge it to full durability, or empty-handed for a Spy Focus buff & G.L.A.D.I.S. voice line.
 * Animated via .mcmeta texture: zero BlockEntity, zero server tick.
 */
public class GladisTerminalBlock extends WoohpDirectionalDecorBlock {
    private static final String[] GLADIS_LINES = {
            "G.L.A.D.I.S.: \"Oh, really. Try not to scratch the chrome this time.\"",
            "G.L.A.D.I.S.: \"All WOOHP gadgets calibrated to peak fabulousness!\"",
            "G.L.A.D.I.S.: \"Jerry insists I remind you: return equipment in one piece.\"",
            "G.L.A.D.I.S.: \"Scanning spy vitals... Fashion level: acceptable. Proceeding.\""
    };

    public GladisTerminalBlock(Properties properties) {
        super(properties, Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        ItemStack held = serverPlayer.getItemInHand(hand);
        if (!held.isEmpty() && held.isDamageableItem() && held.isDamaged()) {
            held.setDamageValue(0);
            serverLevel.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.7F, 1.45F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 12, 0.3D, 0.3D, 0.3D, 0.05D);
            serverPlayer.displayClientMessage(Component.literal("G.L.A.D.I.S.: Recharged ")
                    .append(held.getHoverName())
                    .append(" to 100%!")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 0, false, false, true));
        serverPlayer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60, 0, false, false, true));
        serverLevel.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.55F, 1.5F);
        serverLevel.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, 10, 0.25D, 0.25D, 0.25D, 0.03D);

        String line = GLADIS_LINES[serverLevel.random.nextInt(GLADIS_LINES.length)];
        serverPlayer.displayClientMessage(Component.literal(line).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(14) == 0) {
            Direction facing = state.getValue(FACING);
            double x = pos.getX() + 0.5D + facing.getStepX() * 0.45D + (random.nextDouble() - 0.5D) * 0.2D;
            double y = pos.getY() + 0.65D + random.nextDouble() * 0.35D;
            double z = pos.getZ() + 0.5D + facing.getStepZ() * 0.45D + (random.nextDouble() - 0.5D) * 0.2D;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0D, 0.02D, 0.0D);
        }
    }
}
