package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.lasergadget.ButterflyLaserEmittingPendantItem;
import com.totallyspies.item.lasergadget.LaserGadget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LaserRenderEvents {
    private LaserRenderEvents() {
    }

    @SubscribeEvent
    public static void renderLaserBeam(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            return;
        }

        if (player.isUsingItem()) {
            ItemStack stack = player.getUseItem();
            Item item = stack.getItem();
            if (item instanceof LaserGadget laserGadget) {
                Vec3 start = laserGadget.getLaserStart(player);
                Vec3 end = laserGadget.getLaserEnd(player.level(), player, stack);
                renderBeam(event.getPoseStack(), minecraft, start, end);
                return;
            }
        }

        if (GadgetWheelClientEvents.isHoldingPendantLaser()) {
            ItemStack worn = ButterflyLaserEmittingPendantItem.getWornStack(player);
            if (!worn.isEmpty() && worn.getItem() instanceof ButterflyLaserEmittingPendantItem pendant) {
                Vec3 start = ButterflyLaserEmittingPendantItem.getHeadLaserStart(player);
                Vec3 end = pendant.getLaserEnd(player.level(), player, worn);
                renderBeam(event.getPoseStack(), minecraft, start, end);
            }
        }
    }

    private static void renderBeam(PoseStack poseStack, Minecraft minecraft, Vec3 start, Vec3 end) {
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Vec3 localStart = start.subtract(camera);
        Vec3 localEnd = end.subtract(camera);
        Vec3 beam = localEnd.subtract(localStart);
        if (beam.lengthSqr() < 0.0001D) {
            return;
        }

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f poseMatrix = pose.pose();

        Vec3 direction = beam.normalize();
        Vec3 side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (Double.isNaN(side.x) || side.lengthSqr() < 0.0001D) {
            side = direction.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();

        Vec3 perpendicular = beam.normalize().cross(side).normalize();
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.085D, 14, 255, 0, 0, 65);
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.045D, 14, 255, 25, 25, 160);
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.018D, 10, 255, 235, 235, 245);

        addFlareQuad(consumer, poseMatrix, localEnd, side, 0.36D, 255, 20, 20, 150);
        addFlareQuad(consumer, poseMatrix, localEnd, perpendicular, 0.36D, 255, 80, 80, 130);
        addFlareQuad(consumer, poseMatrix, localEnd, side.add(perpendicular).normalize(), 0.26D, 255, 210, 210, 210);

        bufferSource.endBatch(RenderType.lightning());
    }

    private static void addBeamCylinder(VertexConsumer consumer, Matrix4f poseMatrix, Vec3 start, Vec3 end, Vec3 side, Vec3 perpendicular, double radius, int segments, int red, int green, int blue, int alpha) {
        for (int segment = 0; segment < segments; segment++) {
            double angle = (Math.PI * 2.0D * segment) / segments;
            double nextAngle = (Math.PI * 2.0D * (segment + 1)) / segments;
            Vec3 offset = radialOffset(side, perpendicular, angle, radius);
            Vec3 nextOffset = radialOffset(side, perpendicular, nextAngle, radius);

            addVertex(consumer, poseMatrix, start.add(offset), red, green, blue, alpha);
            addVertex(consumer, poseMatrix, end.add(offset), red, green, blue, alpha);
            addVertex(consumer, poseMatrix, end.add(nextOffset), red, green, blue, alpha);
            addVertex(consumer, poseMatrix, start.add(nextOffset), red, green, blue, alpha);
        }
    }

    private static Vec3 radialOffset(Vec3 side, Vec3 perpendicular, double angle, double radius) {
        return side.scale(Math.cos(angle) * radius).add(perpendicular.scale(Math.sin(angle) * radius));
    }

    private static void addFlareQuad(VertexConsumer consumer, Matrix4f poseMatrix, Vec3 center, Vec3 axis, double radius, int red, int green, int blue, int alpha) {
        Vec3 offset = axis.scale(radius);
        Vec3 thin = new Vec3(-axis.z, 0.0D, axis.x);
        if (thin.lengthSqr() < 0.0001D) {
            thin = new Vec3(0.0D, 0.02D, 0.0D);
        } else {
            thin = thin.normalize().scale(0.02D);
        }

        addVertex(consumer, poseMatrix, center.add(offset).add(thin), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, center.subtract(offset).add(thin), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, center.subtract(offset).subtract(thin), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, center.add(offset).subtract(thin), red, green, blue, alpha);
    }

    private static void addVertex(VertexConsumer consumer, Matrix4f poseMatrix, Vec3 position, int red, int green, int blue, int alpha) {
        consumer.vertex(poseMatrix, (float) position.x, (float) position.y, (float) position.z)
                .color(red, green, blue, alpha)
                .endVertex();
    }
}
