package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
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
        if (player == null || !player.isUsingItem()) {
            return;
        }

        ItemStack stack = player.getUseItem();
        Item item = stack.getItem();
        if (!(item instanceof LaserGadget laserGadget)) {
            return;
        }

        Vec3 start = laserGadget.getLaserStart(player);
        Vec3 end = laserGadget.getLaserEnd(player.level(), player, stack);
        renderBeam(event.getPoseStack(), minecraft, start, end);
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

        Vec3 side = beam.normalize().cross(localStart.add(localEnd).scale(0.5D).reverse()).normalize();
        if (Double.isNaN(side.x) || side.lengthSqr() < 0.0001D) {
            side = new Vec3(0.0D, 1.0D, 0.0D);
        }

        addBeamQuad(consumer, poseMatrix, localStart, localEnd, side, 0.22D, 255, 0, 0, 55);
        addBeamQuad(consumer, poseMatrix, localStart, localEnd, side, 0.12D, 255, 0, 0, 150);
        addBeamQuad(consumer, poseMatrix, localStart, localEnd, side, 0.055D, 255, 35, 35, 235);
        addBeamQuad(consumer, poseMatrix, localStart, localEnd, side, 0.018D, 255, 245, 245, 255);

        Vec3 perpendicular = beam.normalize().cross(side).normalize();
        addFlareQuad(consumer, poseMatrix, localEnd, side, 0.36D, 255, 20, 20, 150);
        addFlareQuad(consumer, poseMatrix, localEnd, perpendicular, 0.36D, 255, 80, 80, 130);
        addFlareQuad(consumer, poseMatrix, localEnd, side.add(perpendicular).normalize(), 0.26D, 255, 210, 210, 210);

        bufferSource.endBatch(RenderType.lightning());
    }

    private static void addBeamQuad(VertexConsumer consumer, Matrix4f poseMatrix, Vec3 start, Vec3 end, Vec3 side, double width, int red, int green, int blue, int alpha) {
        Vec3 offset = side.scale(width);
        addVertex(consumer, poseMatrix, start.add(offset), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, end.add(offset), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, end.subtract(offset), red, green, blue, alpha);
        addVertex(consumer, poseMatrix, start.subtract(offset), red, green, blue, alpha);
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
