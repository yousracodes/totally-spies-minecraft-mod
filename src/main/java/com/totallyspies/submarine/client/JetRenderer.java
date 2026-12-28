package com.totallyspies.submarine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.totallyspies.submarine.JetEntity;
import com.totallyspies.submarine.SubmarineModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the jet from its Blockbench project. On load the model is flattened into one float array per moving section and
 * layer, so a frame is a few tight loops without allocations or tree walking, and a handful of draw calls.
 */
public class JetRenderer extends EntityRenderer<JetEntity> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEXTURES = "textures/entity/heartwing_jet/";
    private static final ResourceLocation MODEL = id("models/entity/heartwing_jet.bbmodel");
    private static final ResourceLocation INTERIOR = id(TEXTURES + "interior.png");
    private static final ResourceLocation[] SKINS = {
            id(TEXTURES + "skin_pink.png"), id(TEXTURES + "skin_lilac.png"), id(TEXTURES + "skin_sky.png"),
            id(TEXTURES + "skin_cherry.png"), id(TEXTURES + "skin_green.png"), id(TEXTURES + "skin_yellow.png")};
    private static final RenderType INTERIOR_TYPE = RenderType.entityCutout(INTERIOR), GLOW_TYPE = RenderType.eyes(id(TEXTURES + "glow.png"));
    // Glass and flames use a type that does not write depth, so the crew stays visible through the canopy.
    private static final RenderType WINDOW_TYPE = RenderType.entityTranslucentEmissive(INTERIOR);

    private static final float[][] LAMP_TINT = {{1.0F, 0.9F, 0.97F}, {0.55F, 0.95F, 1.0F}, {0.52F, 0.40F, 0.72F}};
    private static final float[][] CABIN_WASH = {{1.0F, 0.88F, 0.96F}, {0.82F, 0.97F, 1.0F}, {0.72F, 0.62F, 0.88F}};
    private static final float[] WHITE = {1.0F, 1.0F, 1.0F};
    private static final double CABIN_DIST_SQR = 64 * 64, ITEMS_DIST_SQR = 36 * 36, GLOW_DIST_SQR = 96 * 96;
    /** Longitudinal axis the jet rolls around, about the seated crew's height. */
    private static final float ROLL_Y = 3.4F;

    // layers, in the order of the model's textures
    private static final int SKIN = 0, CABIN = 1, GLOW = 2, GLASS = 3, LAMP = 4, WINDOW = 5, LAYERS = 6;
    private static final String[] LAYER_NAMES = {"skin", "interior", "glow", "glass", "interior_glow", "interior_glass"};
    private static final int STRIDE = 23;   // per quad: 4 x (x, y, z, u, v), then the normal

    /** A rigid piece of the model, in blocks. */
    private static final class Section {
        static final Section EMPTY = new Section(new float[LAYERS][0], 0, 0, 0);
        final float[][] layers;
        final float ox, oy, oz;
        Section(float[][] layers, float ox, float oy, float oz) { this.layers = layers; this.ox = ox; this.oy = oy; this.oz = oz; }
    }

    private static final class Model {
        final Map<String, Section> byName;
        final Section exterior, interior, glass, door, gear, fanLeft, fanRight, flameLeft, flameRight;
        final Section[] steps = new Section[4], fuel = new Section[5];

        Model(Map<String, Section> m) {
            byName = m;
            exterior = get("exterior"); interior = get("interior"); glass = get("glass"); door = get("door"); gear = get("gear");
            fanLeft = get("fan_left"); fanRight = get("fan_right"); flameLeft = get("flame_left"); flameRight = get("flame_right");
            for (int i = 0; i < steps.length; i++) steps[i] = get("step" + i);
            for (int i = 0; i < fuel.length; i++) fuel[i] = get("furnace_fuel_" + i);
        }

        private Section get(String name) {
            Section s = byName.get(name);
            if (s == null) LOGGER.warn("Jet model has no group '{}'", name);
            return s == null ? Section.EMPTY : s;
        }
    }

    private static Model model;

    private static ResourceLocation id(String path) { return new ResourceLocation(SubmarineModule.MODID, path); }

    public static final ResourceManagerReloadListener RELOADER = rm -> {
        try {
            model = bake(BBModel.load(rm, MODEL, SubmarineModule.MODID));
        } catch (Exception ex) {
            LOGGER.error("Could not load jet model {}", MODEL, ex);
            model = null;
        }
    };

    // ---- baking -----------------------------------------------------------------------------------------------
    private static Model bake(BBModel bb) {
        int[] layerOf = new int[bb.textures.size()];
        for (int i = 0; i < layerOf.length; i++) layerOf[i] = List.of(LAYER_NAMES).indexOf(bb.textures.get(i).name());
        Map<String, Section> out = new HashMap<>();
        for (BBModel.Group g : bb.root.childArray) bakeSection(g, layerOf, out);
        return new Model(out);
    }

    private static void bakeSection(BBModel.Group g, int[] layerOf, Map<String, Section> out) {
        List<List<float[]>> quads = new ArrayList<>();
        for (int i = 0; i < LAYERS; i++) quads.add(new ArrayList<>());
        collect(g, new ArrayList<>(), layerOf, quads, out);
        float[][] layers = new float[LAYERS][];
        for (int i = 0; i < LAYERS; i++) {
            layers[i] = new float[quads.get(i).size() * STRIDE];
            for (int q = 0; q < quads.get(i).size(); q++) System.arraycopy(quads.get(i).get(q), 0, layers[i], q * STRIDE, STRIDE);
        }
        out.put(g.name, new Section(layers, g.ox / 16, g.oy / 16, g.oz / 16));
    }

    private static void collect(BBModel.Group g, List<BBModel.Group> path, int[] layerOf, List<List<float[]>> quads, Map<String, Section> out) {
        path.add(g);
        for (BBModel.Quad q : g.quadArray) {
            if (layerOf[q.texture] < 0) continue;
            float[] d = new float[STRIDE];
            for (int v = 0; v < 4; v++) {
                float[] p = {q.pos[v * 3], q.pos[v * 3 + 1], q.pos[v * 3 + 2]};
                for (int i = path.size() - 1; i >= 0; i--) {
                    BBModel.Group a = path.get(i);
                    BBModel.rotate(p, new float[]{a.ox, a.oy, a.oz}, new float[]{a.rx, a.ry, a.rz});
                }
                for (int k = 0; k < 3; k++) d[v * 5 + k] = p[k] / 16;
                d[v * 5 + 3] = q.uv[v * 2];
                d[v * 5 + 4] = q.uv[v * 2 + 1];
            }
            Vector3f a = new Vector3f(d[5] - d[0], d[6] - d[1], d[7] - d[2]), b = new Vector3f(d[10] - d[0], d[11] - d[1], d[12] - d[2]);
            Vector3f n = a.cross(b);
            if (n.lengthSquared() > 1.0E-12F) n.normalize();
            d[20] = n.x; d[21] = n.y; d[22] = n.z;
            quads.get(layerOf[q.texture]).add(d);
        }
        for (BBModel.Group c : g.childArray) {
            if (c.name.startsWith("furnace_fuel_")) bakeSection(c, layerOf, out);   // shown one at a time
            else collect(c, path, layerOf, quads, out);
        }
        path.remove(path.size() - 1);
    }

    // ---- drawing ----------------------------------------------------------------------------------------------
    private static void draw(float[] d, PoseStack ps, VertexConsumer vc, float[] rgb, float shade, int light, int overlay) {
        if (d.length == 0) return;
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        float r = rgb[0] * shade, g = rgb[1] * shade, b = rgb[2] * shade;
        for (int q = 0; q < d.length; q += STRIDE) {
            float x = d[q + 20], y = d[q + 21], z = d[q + 22];
            float nx = nm.m00() * x + nm.m10() * y + nm.m20() * z;
            float ny = nm.m01() * x + nm.m11() * y + nm.m21() * z;
            float nz = nm.m02() * x + nm.m12() * y + nm.m22() * z;
            for (int v = q; v < q + 20; v += 5) {
                x = d[v]; y = d[v + 1]; z = d[v + 2];
                vc.vertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32,
                        r, g, b, 1.0F, d[v + 3], d[v + 4], overlay, light, nx, ny, nz);
            }
        }
    }

    public JetRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(JetEntity jet) { return SKINS[jet.skin()]; }

    @Override
    public void render(JetEntity jet, float entityYaw, float pt, PoseStack ps, MultiBufferSource buffers, int packedLight) {
        Model mdl = model;
        if (mdl == null) return;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dist = jet.distanceToSqr(cam);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, jet.yRotO, jet.getYRot())));
        // The cabin floor itself stays level, so only viewers outside see the jet lean into turns.
        float bank = Mth.lerp(pt, jet.bankO, jet.bank);
        if (Math.abs(bank) > 0.05F && !jet.pointSealed(cam.x, cam.y, cam.z, jet.frame())) {
            ps.translate(0, ROLL_Y, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(bank));
            ps.translate(0, -ROLL_Y, 0);
        }

        int mode = Mth.clamp(jet.lightMode(), 0, 2), block = LightTexture.block(packedLight), sky = LightTexture.sky(packedLight);
        int cabinLight = LightTexture.pack(Math.max(block, mode == 2 ? 9 : 14), sky);
        boolean cabin = dist < CABIN_DIST_SQR, glow = dist < GLOW_DIST_SQR;
        float gear = 1 - SubmarineRenderer.smooth(Mth.lerp(pt, jet.thrusterDeployO, jet.thrusterDeploy));
        float door = Mth.lerp(pt, jet.outerProgressO, jet.airlock.outerProgress);
        float fan = Mth.lerp(pt, jet.propellerAngleO, jet.propellerAngle);
        ResourceLocation skin = SKINS[jet.skin()];

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(skin));
        draw(mdl.exterior.layers[SKIN], ps, vc, WHITE, 1, packedLight, OverlayTexture.NO_OVERLAY);
        if (cabin) draw(mdl.interior.layers[SKIN], ps, vc, CABIN_WASH[mode], 1, cabinLight, OverlayTexture.NO_OVERLAY);
        drawMoving(mdl, SKIN, ps, vc, packedLight, gear, door, fan);
        if (cabin) {
            vc = buffers.getBuffer(INTERIOR_TYPE);
            draw(mdl.interior.layers[CABIN], ps, vc, CABIN_WASH[mode], 1, cabinLight, OverlayTexture.NO_OVERLAY);
            draw(mdl.interior.layers[LAMP], ps, vc, LAMP_TINT[mode], 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            int level = jet.fuelLevel();
            draw(mdl.fuel[level].layers[CABIN], ps, vc, WHITE, 1, level > 0 ? LightTexture.FULL_BRIGHT : cabinLight, OverlayTexture.NO_OVERLAY);
        }
        if (glow) {
            vc = buffers.getBuffer(GLOW_TYPE);
            draw(mdl.exterior.layers[GLOW], ps, vc, WHITE, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            if (cabin) draw(mdl.interior.layers[GLOW], ps, vc, WHITE, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            drawMoving(mdl, GLOW, ps, vc, LightTexture.FULL_BRIGHT, gear, door, fan);
        }
        if (dist < ITEMS_DIST_SQR) SubmarineRenderer.renderTableItems(jet, ps, buffers, cabinLight);

        // The see-through type ignores world light, so dim the panes by hand.
        float daylight = jet.level() instanceof ClientLevel cl ? cl.getSkyDarken(pt) : 1;
        float shade = Mth.clamp(Math.max(block / 15F, sky / 15F * daylight), 0.2F, 1);
        if (cabin) draw(mdl.glass.layers[WINDOW], ps, buffers.getBuffer(WINDOW_TYPE), WHITE, shade, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(skin));
        float thrust = Math.abs(jet.throttle()) + (jet.isAirborne() ? 0.25F : 0);
        if (thrust > 0.05F) {
            float flicker = 0.1F * Mth.sin((jet.tickCount + pt) * 1.7F);
            drawFlame(mdl.flameLeft, ps, vc, thrust * (1 + flicker));
            drawFlame(mdl.flameRight, ps, vc, thrust * (1 - flicker));
        }
        draw(mdl.glass.layers[GLASS], ps, vc, WHITE, shade, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        if (jet.lightsOn()) {
            ps.pushPose();
            ps.translate(0, 0.94, 4.2);   // from the submarine's lamps to the jet's
            SubmarineRenderer.renderBeams(ps, buffers);
            ps.popPose();
        }
        SubmarineRenderer.renderHoveredPart(jet, ps, buffers);
        ps.popPose();
        super.render(jet, entityYaw, pt, ps, buffers, packedLight);
    }

    /** gear and door go from 0 (folded, closed) to 1 (down, open). */
    private static void drawMoving(Model mdl, int layer, PoseStack ps, VertexConsumer vc, int light, float gear, float door, float fan) {
        if (gear > 0.05F) {
            ps.pushPose();
            ps.translate(0, 1 - gear, 0);
            draw(mdl.gear.layers[layer], ps, vc, WHITE, 1, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        drawTurned(mdl.door, layer, ps, vc, light, 100 * SubmarineRenderer.smooth(Math.min(1, door * 1.6F)));   // swings up like a wing
        drawTurned(mdl.fanLeft, layer, ps, vc, light, fan);
        drawTurned(mdl.fanRight, layer, ps, vc, light, -fan);
        float slide = (door - 0.3F) / 0.7F;
        if (slide <= 0) return;
        float hull = 2.125F, unfold = Math.min(1, slide * 3);
        for (int i = 0; i < mdl.steps.length; i++) {        // the steps fan out from the topmost one
            ps.pushPose();
            ps.translate(hull, 0, 0);
            ps.scale(unfold, 1, 1);
            ps.translate(-hull - (1 - slide) * 0.75F * i, (1 - slide) * 0.5F * i, 0);
            draw(mdl.steps[i].layers[layer], ps, vc, WHITE, 1, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
    }

    private static void drawTurned(Section s, int layer, PoseStack ps, VertexConsumer vc, int light, float degrees) {
        if (s.layers[layer].length == 0) return;
        ps.pushPose();
        ps.translate(s.ox, s.oy, s.oz);
        ps.mulPose(Axis.ZP.rotationDegrees(degrees));
        ps.translate(-s.ox, -s.oy, -s.oz);
        draw(s.layers[layer], ps, vc, WHITE, 1, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    private static void drawFlame(Section s, PoseStack ps, VertexConsumer vc, float length) {
        ps.pushPose();
        ps.translate(s.ox, s.oy, s.oz);
        ps.scale(1, 1, length);
        ps.translate(-s.ox, -s.oy, -s.oz);
        draw(s.layers[GLASS], ps, vc, WHITE, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    /** Closed, parked and without the cabin furniture: for the item icon. In blocks; the caller scales. */
    static void renderIcon(int skinIndex, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        Model mdl = model;
        if (mdl == null) return;
        ResourceLocation skin = SKINS[skinIndex];
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(skin));
        draw(mdl.exterior.layers[SKIN], ps, vc, WHITE, 1, light, overlay);
        draw(mdl.interior.layers[SKIN], ps, vc, WHITE, 1, light, overlay);   // seats and dashboard under the canopy
        drawMoving(mdl, SKIN, ps, vc, light, 1, 0, 0);
        draw(mdl.glass.layers[GLASS], ps, buffers.getBuffer(RenderType.entityTranslucentEmissive(skin)), WHITE, 1, LightTexture.FULL_BRIGHT, overlay);
    }
}
