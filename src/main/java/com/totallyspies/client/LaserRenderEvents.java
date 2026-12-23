package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.gadget.GemstoneCuttingRingEvents;
import com.totallyspies.item.GemstoneCuttingRingItem;
import com.totallyspies.item.lasergadget.ButterflyLaserEmittingPendantItem;
import com.totallyspies.item.lasergadget.LaserGadget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.HumanoidArm;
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

        if (GadgetWheelClientEvents.isHoldingGemLaser() && GemstoneCuttingRingItem.isWearing(player)) {
            float partial = event.getPartialTick();
            Vec3 start = getRingLaserStart(minecraft, player, partial);
            Vec3 end = GemstoneCuttingRingEvents.getLaserEnd(player.level(), player, partial);
            renderBeam(event.getPoseStack(), minecraft, start, end, GEM_PALETTE);
        }
    }

    // {outer, mid, core, flare1, flare2, flare3} as RGBA
    private static final int[][] RED_PALETTE = {
            {255, 0, 0, 65}, {255, 25, 25, 160}, {255, 235, 235, 245},
            {255, 20, 20, 150}, {255, 80, 80, 130}, {255, 210, 210, 210}};
    private static final int[][] GEM_PALETTE = {
            {150, 40, 255, 70}, {185, 85, 255, 170}, {245, 225, 255, 245},
            {170, 60, 255, 150}, {210, 130, 255, 130}, {240, 215, 255, 210}};

    /** Beam origin at the wearer's ring hand (lower-right of the view in first person). */
    private static Vec3 getRingLaserStart(Minecraft minecraft, Player player, float partial) {
        Vec3 eye = player.getEyePosition(partial);
        Vec3 look = player.getViewVector(partial);
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        boolean firstPerson = player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        if (firstPerson) {
            return eye.add(look.scale(0.55D)).add(right.scale(0.32D * side)).add(0.0D, -0.28D, 0.0D);
        }
        return eye.add(look.scale(0.45D)).add(right.scale(0.38D * side)).add(0.0D, -0.55D, 0.0D);
    }

    private static void renderBeam(PoseStack poseStack, Minecraft minecraft, Vec3 start, Vec3 end) {
        renderBeam(poseStack, minecraft, start, end, RED_PALETTE);
    }

    private static void renderBeam(PoseStack poseStack, Minecraft minecraft, Vec3 start, Vec3 end, int[][] c) {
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
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.085D, 14, c[0][0], c[0][1], c[0][2], c[0][3]);
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.045D, 14, c[1][0], c[1][1], c[1][2], c[1][3]);
        addBeamCylinder(consumer, poseMatrix, localStart, localEnd, side, perpendicular, 0.018D, 10, c[2][0], c[2][1], c[2][2], c[2][3]);

        addFlareQuad(consumer, poseMatrix, localEnd, side, 0.36D, c[3][0], c[3][1], c[3][2], c[3][3]);
        addFlareQuad(consumer, poseMatrix, localEnd, perpendicular, 0.36D, c[4][0], c[4][1], c[4][2], c[4][3]);
        addFlareQuad(consumer, poseMatrix, localEnd, side.add(perpendicular).normalize(), 0.26D, c[5][0], c[5][1], c[5][2], c[5][3]);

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
