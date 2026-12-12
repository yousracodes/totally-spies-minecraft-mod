package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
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
 * Animated 3D voxel clamshell Compowder rendered from pre-baked Forge OBJ meshes.
 * Flattened BakedQuad[] arrays are cached per model reload so rendering emits quads directly
 * with zero per-frame allocations or ModelBlockRenderer overhead.
 */
public final class CompowderModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "compowder"), "main"
    );
    public static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/compowder_3d.png"
    );

    public static final ResourceLocation BASE_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/compowder_base");
    public static final ResourceLocation BASE_INTERIOR_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/compowder_base_interior");
    public static final ResourceLocation LID_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/compowder_lid");
    public static final ResourceLocation ORB_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/compowder_orb");
    public static final ResourceLocation SCREEN_MODEL_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "entity/compowder_screen");

    // Hinge pivot in block units (matches pixel offset y = -0.15, z = -4.40)
    private static final float HINGE_Y = -0.15F / 16.0F;
    private static final float HINGE_Z = -4.40F / 16.0F;

    private static final CachedPart BASE_PART = new CachedPart(BASE_MODEL_LOCATION);
    private static final CachedPart BASE_INTERIOR_PART = new CachedPart(BASE_INTERIOR_MODEL_LOCATION);
    private static final CachedPart LID_PART = new CachedPart(LID_MODEL_LOCATION);
    private static final CachedPart ORB_PART = new CachedPart(ORB_MODEL_LOCATION);
    private static final CachedPart SCREEN_PART = new CachedPart(SCREEN_MODEL_LOCATION);

    public static void invalidateCache() {
        BASE_PART.invalidate();
        BASE_INTERIOR_PART.invalidate();
        LID_PART.invalidate();
        ORB_PART.invalidate();
        SCREEN_PART.invalidate();
    }

    public CompowderModel(ModelPart root) {
        // Geometry is baked once by Forge's OBJ loader via ModelEvent.RegisterAdditional.
    }

    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(new MeshDefinition(), 64, 64);
    }

    public void render(PoseStack pose, MultiBufferSource buffer, int light, int overlay,
                       boolean foil, float openProgress, boolean alertPulse, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        ModelManager modelManager = mc.getModelManager();
        BakedModel missing = modelManager.getMissingModel();

        float clampedOpen = Mth.clamp(openProgress, 0.0F, 1.0F);
        // Smooth ease-out hinge opening (~110 degrees)
        float eased = 1.0F - (1.0F - clampedOpen) * (1.0F - clampedOpen);
        float lidAngleRad = eased * 1.92F;

        VertexConsumer fullBright = buffer.getBuffer(Sheets.cutoutBlockSheet());
        VertexConsumer cutout = foil
                ? ItemRenderer.getFoilBufferDirect(buffer, Sheets.cutoutBlockSheet(), true, true)
                : fullBright;

        PoseStack.Pose basePose = pose.last();

        // Bottom plum saucer + equatorial seam + sculpted pink front clasp + back hinge barrel
        renderQuads(BASE_PART.getQuads(modelManager, missing), basePose, cutout, 1.0F, 1.0F, 1.0F, light, overlay);

        // Inner keypad tray (culled while closed)
        if (clampedOpen > 0.03F) {
            renderQuads(BASE_INTERIOR_PART.getQuads(modelManager, missing), basePose, cutout, 1.0F, 1.0F, 1.0F, light, overlay);
        }

        // Full-bright emerald green jewel orb (pulses brightly on incoming Jerry call)
        float pulse = alertPulse ? (0.76F + 0.24F * Mth.sin(timeSec * 8.0F)) : 1.0F;
        renderQuads(ORB_PART.getQuads(modelManager, missing), basePose, fullBright, pulse, 1.0F, pulse, LightTexture.FULL_BRIGHT, overlay);

        // Domed pastel-pink lid (+ glowing inner screen when open) pivoted at the back hinge
        pose.pushPose();
        pose.translate(0.0F, HINGE_Y, HINGE_Z);
        pose.mulPose(Axis.XP.rotation(lidAngleRad));
        PoseStack.Pose lidPose = pose.last();
        renderQuads(LID_PART.getQuads(modelManager, missing), lidPose, cutout, 1.0F, 1.0F, 1.0F, light, overlay);

        if (clampedOpen > 0.05F) {
            float screenGlow = alertPulse ? (0.82F + 0.18F * Mth.sin(timeSec * 6.5F)) : 1.0F;
            renderQuads(
                    SCREEN_PART.getQuads(modelManager, missing),
                    lidPose,
                    fullBright,
                    alertPulse ? 0.78F * screenGlow : 1.0F,
                    screenGlow,
                    1.0F,
                    LightTexture.FULL_BRIGHT,
                    overlay
            );
        }
        pose.popPose();
    }

    private static void renderQuads(BakedQuad[] quads, PoseStack.Pose poseEntry, VertexConsumer consumer,
                                    float red, float green, float blue, int light, int overlay) {
        for (int i = 0, len = quads.length; i < len; i++) {
            consumer.putBulkData(poseEntry, quads[i], red, green, blue, light, overlay);
        }
    }

    private static final class CachedPart {
        private static final BakedQuad[] EMPTY = new BakedQuad[0];
        private static final Direction[] DIRECTIONS = Direction.values();

        private final ResourceLocation location;
        private boolean resolved;
        private BakedQuad[] cachedQuads = EMPTY;

        private CachedPart(ResourceLocation location) {
            this.location = location;
        }

        private void invalidate() {
            resolved = false;
            cachedQuads = EMPTY;
        }

        private BakedQuad[] getQuads(ModelManager manager, BakedModel missing) {
            if (resolved) {
                return cachedQuads;
            }
            BakedModel current = manager.getModel(location);
            if (current == null || current == missing) {
                cachedQuads = EMPTY;
                return EMPTY;
            }
            RandomSource rand = RandomSource.create(42L);
            List<BakedQuad> all = new ArrayList<>();
            for (Direction dir : DIRECTIONS) {
                all.addAll(current.getQuads(null, dir, rand, ModelData.EMPTY, RenderType.cutout()));
            }
            all.addAll(current.getQuads(null, null, rand, ModelData.EMPTY, RenderType.cutout()));
            cachedQuads = all.toArray(new BakedQuad[0]);
            resolved = true;
            return cachedQuads;
        }
    }
}
