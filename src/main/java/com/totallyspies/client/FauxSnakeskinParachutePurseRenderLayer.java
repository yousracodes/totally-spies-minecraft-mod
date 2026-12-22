package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.FauxSnakeskinParachutePurseItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the Faux Snakeskin Parachute Purse on the player's back and, when deployed,
 * the snakeskin canopy floating above the head with suspension cords down to the purse.
 * Coordinates below are in PlayerModel body space: origin at the neck, +Y down, +Z behind the back.
 */
public final class FauxSnakeskinParachutePurseRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation CANOPY_MODEL =
            new ResourceLocation(TotallySpies.MOD_ID, "item/faux_snakeskin_parachute_purse_canopy");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/item/faux_snakeskin_parachute_purse.png");

    private static final float PX = 1.0F / 16.0F;
    private static final float PURSE_SCALE = 0.75F;
    private static final float PURSE_Y = 6.5F * PX;
    // Strap side (model z = 4.5) rests on the back surface (body z = +2px)
    private static final float PURSE_Z = 2.0F * PX + (8.0F - 4.5F) * PX * PURSE_SCALE;
    /** Height of the canopy's skirt above the neck (negative = up). */
    private static final float CANOPY_BOTTOM_Y = -14.0F * PX;
    private static final float CANOPY_HALF = 12.5F * PX;
    private static final float CORD_HALF_WIDTH = 0.22F * PX;
    // Cord texel (128px texture, cord swatch at 8..10, 16..18)
    private static final float CORD_U0 = 8.2F / 128.0F, CORD_U1 = 9.8F / 128.0F;
    private static final float CORD_V0 = 16.2F / 128.0F, CORD_V1 = 17.8F / 128.0F;

    public FauxSnakeskinParachutePurseRenderLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        ItemStack stack = FauxSnakeskinParachutePurseItem.getWornStack(player);
        if (stack.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer itemRenderer = mc.getItemRenderer();
        boolean deployed = FauxSnakeskinParachutePurseItem.isDeployed(stack);

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);

        // Purse on the back (base model, bypassing the "deployed" override used for GUI/hand)
        BakedModel purse = itemRenderer.getItemModelShaper().getItemModel(stack.getItem());
        pose.pushPose();
        pose.translate(0.0F, PURSE_Y, PURSE_Z);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.scale(PURSE_SCALE, PURSE_SCALE, PURSE_SCALE);
        itemRenderer.render(stack, ItemDisplayContext.NONE, false, pose, buffer, packedLight,
                OverlayTexture.NO_OVERLAY, purse);
        pose.popPose();

        if (deployed) {
            renderCanopy(pose, buffer, packedLight, stack, itemRenderer, ageInTicks + partialTick);
        }
        pose.popPose();
    }

    private void renderCanopy(PoseStack pose, MultiBufferSource buffer, int light, ItemStack stack,
                              ItemRenderer itemRenderer, float time) {
        BakedModel canopy = Minecraft.getInstance().getModelManager().getModel(CANOPY_MODEL);
        if (canopy == Minecraft.getInstance().getModelManager().getMissingModel()) {
            return;
        }
        float swayX = Mth.sin(time * 0.09F) * 4.0F;
        float swayZ = Mth.cos(time * 0.07F) * 3.0F;

        pose.pushPose();
        // Pivot the gentle sway around the purse so the cords stay attached
        pose.translate(0.0F, PURSE_Y, PURSE_Z);
        pose.mulPose(Axis.XP.rotationDegrees(swayX));
        pose.mulPose(Axis.ZP.rotationDegrees(swayZ));
        pose.translate(0.0F, -PURSE_Y, -PURSE_Z);

        // Canopy model: skirt bottom is model y=20, centre x/z=8. After the 180° flip, y=20 sits 12px above origin.
        pose.pushPose();
        pose.translate(0.0F, CANOPY_BOTTOM_Y + 12.0F * PX, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        itemRenderer.render(stack, ItemDisplayContext.NONE, false, pose, buffer, light,
                OverlayTexture.NO_OVERLAY, canopy);
        pose.popPose();

        // Suspension cords: canopy rim -> top corners of the purse
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float attachY = PURSE_Y - 5.0F * PX * PURSE_SCALE;
        float attachX = 3.5F * PX * PURSE_SCALE;
        float attachZ = PURSE_Z - 1.0F * PX;
        float rimY = CANOPY_BOTTOM_Y + 0.5F * PX;
        float r = CANOPY_HALF;
        for (int sx = -1; sx <= 1; sx++) {
            for (int sz = -1; sz <= 1; sz++) {
                if (sx == 0 && sz == 0) {
                    continue;
                }
                float ax = sx == 0 ? 0.0F : sx * attachX;
                cord(pose, vc, light, sx * r, rimY, sz * r, ax, attachY, attachZ);
            }
        }
        pose.popPose();
    }

    private static void cord(PoseStack pose, VertexConsumer vc, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float w = CORD_HALF_WIDTH;
        // Two crossed ribbons so the thin cord reads from every angle
        quad(vc, m, n, light, x0 - w, y0, z0, x0 + w, y0, z0, x1 + w, y1, z1, x1 - w, y1, z1, 0, 0, 1);
        quad(vc, m, n, light, x0, y0, z0 - w, x0, y0, z0 + w, x1, y1, z1 + w, x1, y1, z1 - w, 1, 0, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz) {
        vertex(vc, m, n, light, ax, ay, az, CORD_U0, CORD_V0, nx, ny, nz);
        vertex(vc, m, n, light, bx, by, bz, CORD_U1, CORD_V0, nx, ny, nz);
        vertex(vc, m, n, light, cx, cy, cz, CORD_U1, CORD_V1, nx, ny, nz);
        vertex(vc, m, n, light, dx, dy, dz, CORD_U0, CORD_V1, nx, ny, nz);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, int light,
                               float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
