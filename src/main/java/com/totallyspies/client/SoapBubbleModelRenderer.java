package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the baked Forge OBJ pink soap bubble balloon model centered at the current PoseStack origin.
 * Flattened BakedQuad[] arrays are cached per model reload so rendering emits quads directly
 * with zero per-frame allocations or ModelBlockRenderer overhead.
 */
public final class SoapBubbleModelRenderer {
    public static final ResourceLocation BUBBLE_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/soap_bubble");

    private static final BakedQuad[] EMPTY = new BakedQuad[0];
    private static final Direction[] DIRECTIONS = Direction.values();
    private static boolean resolved;
    private static BakedQuad[] cachedQuads = EMPTY;

    private SoapBubbleModelRenderer() {
    }

    public static void invalidateCache() {
        resolved = false;
        cachedQuads = EMPTY;
    }

    private static BakedQuad[] getQuads(ModelManager manager) {
        if (resolved) {
            return cachedQuads;
        }
        BakedModel model = manager.getModel(BUBBLE_MODEL_LOCATION);
        if (model == manager.getMissingModel()) {
            return EMPTY;
        }
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> all = new ArrayList<>();
        for (Direction dir : DIRECTIONS) {
            all.addAll(model.getQuads(null, dir, random, ModelData.EMPTY, RenderType.translucent()));
        }
        all.addAll(model.getQuads(null, null, random, ModelData.EMPTY, RenderType.translucent()));
        cachedQuads = all.toArray(BakedQuad[]::new);
        resolved = true;
        return cachedQuads;
    }

    public static void renderBubble(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            float scale,
            float timeSeconds,
            float popUrgency
    ) {
        if (scale <= 0.01F) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        BakedQuad[] quads = getQuads(minecraft.getModelManager());
        if (quads.length == 0) {
            return;
        }

        // Gentle rubbery soap-bubble squash & stretch; speeds up right before popping
        float wobbleSpeed = 3.2F + popUrgency * 16.0F;
        float wobbleAmp = 0.045F + popUrgency * 0.065F;
        float wobbleX = 1.0F + Mth.sin(timeSeconds * wobbleSpeed) * wobbleAmp;
        float wobbleY = 1.0F + Mth.cos(timeSeconds * wobbleSpeed * 1.15F) * wobbleAmp;
        float wobbleZ = 1.0F + Mth.sin(timeSeconds * wobbleSpeed * 0.9F + 1.4F) * wobbleAmp;
        float swell = 1.0F + popUrgency * 0.12F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(timeSeconds * 18.0F));
        poseStack.scale(scale * swell * wobbleX, scale * swell * wobbleY, scale * swell * wobbleZ);
        // The OBJ sphere is centered at (0.5, 0.5, 0.5) with diameter 1.0
        poseStack.translate(-0.5D, -0.5D, -0.5D);

        VertexConsumer consumer = buffer.getBuffer(Sheets.translucentCullBlockSheet());
        PoseStack.Pose poseEntry = poseStack.last();
        for (int i = 0, len = quads.length; i < len; i++) {
            consumer.putBulkData(poseEntry, quads[i], 1.0F, 1.0F, 1.0F, packedLight, OverlayTexture.NO_OVERLAY);
        }
        poseStack.popPose();
    }
}
