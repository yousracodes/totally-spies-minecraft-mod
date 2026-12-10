package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.GiantSoapBubbleBalloonItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renders the 3D pink soap bubble growing smoothly out of the gadget's ring nozzle
 * during the 2-second right-click charge in both first-person and third-person.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SoapBubbleChargeRenderEvents {
    private SoapBubbleChargeRenderEvents() {
    }

    @SubscribeEvent
    public static void renderChargingBubbles(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        float partialTick = event.getPartialTick();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        boolean renderedAny = false;

        for (Player player : level.players()) {
            float progress = GiantSoapBubbleBalloonItem.getChargeProgress(player, partialTick);
            if (progress <= 0.0F) {
                continue;
            }

            // Smooth ease-out growth from tiny bubble at the nozzle to full 1.08-block balloon
            float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
            float scale = Mth.lerp(eased, 0.08F, 1.08F);

            Vec3 look = player.getViewVector(partialTick).normalize();
            Vec3 nozzle = GiantSoapBubbleBalloonItem.getWorldNozzlePosition(player, player.getUsedItemHand(), partialTick);
            // Push center forward by radius so the back edge stays attached to the gadget's bubble ring
            Vec3 bubbleCenter = nozzle.add(look.scale(scale * 0.55D + 0.08D));

            BlockPos lightPos = BlockPos.containing(bubbleCenter);
            int packedLight = LevelRenderer.getLightColor(level, lightPos);
            float timeSeconds = (player.tickCount + partialTick) / 20.0F;

            poseStack.pushPose();
            poseStack.translate(bubbleCenter.x - camera.x, bubbleCenter.y - camera.y, bubbleCenter.z - camera.z);
            SoapBubbleModelRenderer.renderBubble(
                    poseStack,
                    bufferSource,
                    packedLight,
                    scale,
                    timeSeconds,
                    0.0F
            );
            poseStack.popPose();
            renderedAny = true;
        }

        if (renderedAny) {
            bufferSource.endBatch(Sheets.translucentCullBlockSheet());
        }
    }
}
