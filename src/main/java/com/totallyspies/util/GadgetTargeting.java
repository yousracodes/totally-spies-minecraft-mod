package com.totallyspies.util;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class GadgetTargeting {
    private GadgetTargeting() {
    }

    public static List<LivingEntity> nearbyHostiles(Player player, double radius) {
        AABB area = player.getBoundingBox().inflate(radius);
        return player.level().getEntitiesOfClass(LivingEntity.class, area, entity ->
                entity.isAlive()
                        && entity != player
                        && entity.getType().getCategory() == MobCategory.MONSTER
        );
    }

    public static List<Mob> nearbyMobs(Player player, double radius) {
        AABB area = player.getBoundingBox().inflate(radius);
        return player.level().getEntitiesOfClass(Mob.class, area, Mob::isAlive);
    }

    public static Optional<LivingEntity> nearestHostile(Player player, double radius) {
        return nearbyHostiles(player, radius).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr));
    }

    public static Optional<BlockPos> nearestOre(ServerLevel level, Player player, int radius) {
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    cursor.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState state = level.getBlockState(cursor);
                    if (!state.is(Tags.Blocks.ORES)) {
                        continue;
                    }

                    double dx = origin.getX() - cursor.getX();
                    double dy = origin.getY() - cursor.getY();
                    double dz = origin.getZ() - cursor.getZ();
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = cursor.immutable();
                    }
                }
            }
        }

        return Optional.ofNullable(nearest);
    }

    public static Component directionMessage(Player player, Vec3 target) {
        Vec3 delta = target.subtract(player.position());
        String horizontal = Math.abs(delta.x) > Math.abs(delta.z)
                ? (delta.x > 0 ? "east" : "west")
                : (delta.z > 0 ? "south" : "north");
        String vertical = delta.y > 3 ? " above" : delta.y < -3 ? " below" : "";
        int distance = (int) Math.round(delta.length());
        return Component.literal("Target " + distance + " blocks " + horizontal + vertical + ".");
    }
}
