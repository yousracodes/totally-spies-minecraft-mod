package com.totallyspies.submarine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.submarine.SubmarineCollision;
import com.totallyspies.submarine.SubmarineEntity;
import com.totallyspies.submarine.SubmarineGeometry;
import com.totallyspies.submarine.SubmarineModule;
import com.totallyspies.submarine.math.AirlockController;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.Set;

/** Renders the hull straight from the Blockbench project, animating the named groups. */
public class SubmarineRenderer extends EntityRenderer<SubmarineEntity> {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceLocation MODEL_LOCATION = new ResourceLocation(SubmarineModule.MODID, "models/entity/submarine_hq.bbmodel");
    private static final Set<String> INTERIOR_GROUPS = Set.of("interior", "lights", "door_inner", "airlock_water", "engine_fire");
    private static final Set<String> INTERIOR_TEXTURES = Set.of("interior_wall", "floor_tile", "ceiling_panel", "airlock_wall", "airlock_grate");
    private static final float[][] AMBIENT_TINT = {{1.0F, 0.62F, 0.9F}, {0.55F, 0.95F, 1.0F}, {0.52F, 0.40F, 0.72F}};
    private static final float[][] INTERIOR_WASH = {{1.0F, 0.84F, 0.95F}, {0.82F, 0.97F, 1.0F}, {0.72F, 0.62F, 0.88F}};

    static BBModel model;
    private static RenderType[] types;
    private static boolean[] emissive, interiorTex, ambientTex, headlightTex;

    public static final ResourceManagerReloadListener RELOADER = rm -> {
        try {
            model = BBModel.load(rm, MODEL_LOCATION, SubmarineModule.MODID);
            int n = model.textures.size();
            types = new RenderType[n]; emissive = new boolean[n]; interiorTex = new boolean[n]; ambientTex = new boolean[n]; headlightTex = new boolean[n];
            for (int i = 0; i < n; i++) {
                BBModel.Texture t = model.textures.get(i);
                emissive[i] = t.name().startsWith("glow_");
                interiorTex[i] = INTERIOR_TEXTURES.contains(t.name());
                ambientTex[i] = t.name().equals("glow_ambient");
                headlightTex[i] = t.name().equals("glow_headlight");
                // glow_* textures are drawn full-bright; only the hologram one needs blending
                types[i] = t.name().startsWith("glass_") ? RenderType.entityTranslucent(t.location())
                        : t.name().equals("glow_holo") ? RenderType.entityTranslucentEmissive(t.location()) : RenderType.entityCutout(t.location());
            }
        } catch (Exception ex) {
            LOGGER.error("Could not load submarine model {}", MODEL_LOCATION, ex);
            model = null;
        }
    };

    public SubmarineRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(SubmarineEntity e) {
        return new ResourceLocation(SubmarineModule.MODID, "textures/entity/submarine/hull_purple.png");
    }

    @Override
    public void render(SubmarineEntity sub, float entityYaw, float partialTick, PoseStack ps, MultiBufferSource buffers, int packedLight) {
        if (model == null) return;
        float yaw = Mth.rotLerp(partialTick, sub.yRotO, sub.getYRot());
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        // light: exterior uses the world light at the hull; the cabin has its own lighting unless switched to dim
        int mode = Mth.clamp(sub.lightMode(), 0, 2);
        int interiorBlock = mode == 2 ? 9 : 14;
        int interiorLight = LightTexture.pack(Math.max(LightTexture.block(packedLight), interiorBlock), LightTexture.sky(packedLight));
        Ctx c = new Ctx(buffers, packedLight, interiorLight, AMBIENT_TINT[mode], INTERIOR_WASH[mode], sub.lightsOn());
        ps.pushPose();
        ps.scale(1 / 16F, 1 / 16F, 1 / 16F);
        renderGroup(model.root, sub, partialTick, ps, c, false);
        ps.popPose();
        renderTableItems(sub, ps, buffers, interiorLight);
        renderAmbientGlows(ps, buffers, AMBIENT_TINT[mode], mode == 2 ? 0.06F : 0.11F);
        renderWaterMask(sub, partialTick, ps, buffers);
        if (sub.lightsOn()) renderBeams(ps, buffers);
        renderHoveredPart(sub, ps, buffers);
        ps.popPose();
        super.render(sub, entityYaw, partialTick, ps, buffers, packedLight);
    }

    private record Ctx(MultiBufferSource buffers, int light, int interiorLight, float[] tint, float[] wash, boolean lights) {}

    private void renderGroup(BBModel.Group g, SubmarineEntity sub, float pt, PoseStack ps, Ctx c, boolean interior) {
        boolean inner = interior || INTERIOR_GROUPS.contains(g.name);
        ps.pushPose();
        if (!animate(g, sub, pt, ps)) { ps.popPose(); return; }
        if (g.rx != 0 || g.ry != 0 || g.rz != 0) {
            ps.translate(g.ox, g.oy, g.oz);
            ps.mulPose(Axis.ZP.rotationDegrees(g.rz)); ps.mulPose(Axis.YP.rotationDegrees(g.ry)); ps.mulPose(Axis.XP.rotationDegrees(g.rx));
            ps.translate(-g.ox, -g.oy, -g.oz);
        }
        Matrix4f pose = ps.last().pose();
        Matrix3f normal = ps.last().normal();
        for (BBModel.Quad q : g.quads) {
            int t = q.texture;
            boolean glow = emissive[t] && !(headlightTex[t] && !c.lights());
            int light = glow ? LightTexture.FULL_BRIGHT : (inner || interiorTex[t]) ? c.interiorLight() : c.light();
            float r = 1, gr = 1, b = 1;
            if (ambientTex[t]) {
                r = c.tint()[0]; gr = c.tint()[1]; b = c.tint()[2];
            } else if ((inner || interiorTex[t]) && !glow) {
                r = c.wash()[0]; gr = c.wash()[1]; b = c.wash()[2];
            }
            if (headlightTex[t] && !c.lights()) { r = gr = b = 0.45F; }
            VertexConsumer vc = c.buffers().getBuffer(types[t]);
            for (int i = 0; i < 4; i++) {
                vc.vertex(pose, q.pos[i * 3], q.pos[i * 3 + 1], q.pos[i * 3 + 2]).color(r, gr, b, 1F)
                        .uv(q.uv[i * 2], q.uv[i * 2 + 1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(normal, q.nx, q.ny, q.nz).endVertex();
            }
        }
        for (BBModel.Group child : g.children) renderGroup(child, sub, pt, ps, c, inner);
        ps.popPose();
    }

    /** Animated groups, by name. Returns false to skip drawing the group. Pivots come from the Blockbench groups. */
    private static boolean animate(BBModel.Group g, SubmarineEntity sub, float pt, PoseStack ps) {
        AirlockController a = sub.airlock;
        switch (g.name) {
            case "hatch_outer" -> {
                float p = smooth(Mth.lerp(pt, sub.outerProgressO, a.outerProgress));
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.XP.rotationDegrees(80 * p));    // swings up and out like an awning
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case "door_inner" -> {
                float p = smooth(Mth.lerp(pt, sub.innerProgressO, a.innerProgress));
                ps.translate(20 * p, 0, 0);                     // slides into the bulkhead
            }
            case "airlock_water" -> {
                if (a.water < 0.02F) return false;
                ps.translate(g.ox, g.oy, g.oz);
                ps.scale(1, a.water, 1);
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case "thruster_left", "thruster_right" -> {
                float d = smooth(Mth.lerp(pt, sub.thrusterDeployO, sub.thrusterDeploy));
                ps.translate((g.name.endsWith("left") ? 16 : -16) * d, 0, -4 * d);
            }
            case "propeller_left", "propeller_right" -> {
                float ang = Mth.lerp(pt, sub.propellerAngleO, sub.propellerAngle);
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.ZP.rotationDegrees(g.name.endsWith("left") ? ang : -ang));
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case "engine_fire" -> {
                if (!sub.hasFuelVisual()) return false;
                float t = (sub.tickCount + pt) * (Math.abs(sub.throttle()) > 0.05F ? 0.45F : 0.25F);
                float flicker = 0.92F + 0.14F * Mth.sin(t) + 0.05F * Mth.sin(t * 2.3F);
                ps.translate(g.ox, g.oy, g.oz);
                ps.scale(1.0F, flicker, 1.0F);
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            default -> { }
        }
        return true;
    }

    private static float smooth(float t) { return t * t * (3 - 2 * t); }

    /** Renders 3D items/blocks placed on the submarine's coffee table and corner table. */
    private static void renderTableItems(SubmarineEntity sub, PoseStack ps, MultiBufferSource buffers, int packedLight) {
        ItemRenderer ir = Minecraft.getInstance().getItemRenderer();
        SubmarineGeometry.TableSpot[] spots = SubmarineGeometry.TABLE_SPOTS;
        for (int i = 0; i < spots.length; i++) {
            ItemStack stack = sub.getTableItem(i);
            if (stack.isEmpty()) continue;
            SubmarineGeometry.TableSpot s = spots[i];
            ps.pushPose();
            ps.translate(s.x(), s.y(), s.z());
            ps.mulPose(Axis.YP.rotationDegrees(s.yawOffset()));
            if (stack.getItem() instanceof BlockItem) {
                ps.translate(0.0, 0.22, 0.0);
                ps.scale(0.45F, 0.45F, 0.45F);
            } else {
                ps.translate(0.0, 0.025, 0.0);
                ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                ps.scale(0.45F, 0.45F, 0.45F);
            }
            ir.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, ps, buffers, sub.level(), sub.getId() + i);
            ps.popPose();
        }
    }

    /**
     * Depth-only water mask (same technique as vanilla's Boat waterPatch): writes depth at the world water-surface
     * plane inside the sealed cabin (and dry airlock) before RenderType.translucent() runs, so the water surface
     * plane never slices visibly through the interior while ascending or descending through the ocean surface.
     */
    private static void renderWaterMask(SubmarineEntity sub, float pt, PoseStack ps, MultiBufferSource buffers) {
        Level level = sub.level();
        double subX = Mth.lerp(pt, sub.xOld, sub.getX());
        double subY = Mth.lerp(pt, sub.yOld, sub.getY());
        double subZ = Mth.lerp(pt, sub.zOld, sub.getZ());
        float yaw = Mth.rotLerp(pt, sub.yRotO, sub.getYRot());
        SubFrame f = new SubFrame(subX, subY, subZ, yaw);

        // Find distinct water surface Y levels intersecting the hull's height
        double[] surfaces = new double[4];
        int surfaceCount = 0;
        int minY = Mth.floor(subY);
        int maxY = Mth.floor(subY + SubmarineGeometry.HEIGHT);
        double[][] samples = {{0, 0}, {0, 4.0}, {0, -4.0}, {2.5, 0}, {-2.5, 0}};
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        for (double[] s : samples) {
            int bx = Mth.floor(f.worldX(s[0], s[1]));
            int bz = Mth.floor(f.worldZ(s[0], s[1]));
            for (int by = minY; by <= maxY; by++) {
                pos.set(bx, by, bz);
                FluidState fs = level.getFluidState(pos);
                if (!fs.is(FluidTags.WATER)) continue;
                above.set(bx, by + 1, bz);
                if (level.getFluidState(above).is(FluidTags.WATER)) continue;
                double sy = by + fs.getHeight(level, pos);
                boolean dup = false;
                for (int i = 0; i < surfaceCount; i++) {
                    if (Math.abs(surfaces[i] - sy) < 0.01) { dup = true; break; }
                }
                if (!dup && surfaceCount < surfaces.length) surfaces[surfaceCount++] = sy;
            }
        }
        if (surfaceCount == 0) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.waterMask());
        Matrix4f m = ps.last().pose();
        boolean dryAirlock = sub.airlock.airlockDry(sub.isInWaterFlag());
        for (int i = 0; i < surfaceCount; i++) {
            float ly = (float) (surfaces[i] - subY);
            emitWaterMaskBoxes(vc, m, SubmarineGeometry.CABIN, ly);
            if (dryAirlock) emitWaterMaskBoxes(vc, m, SubmarineGeometry.AIRLOCK, ly);
        }
    }

    private static void emitWaterMaskBoxes(VertexConsumer vc, Matrix4f m, double[][] boxes, float ly) {
        final float pad = 0.08F;
        final float eps = 0.015F;
        for (double[] b : boxes) {
            if (ly < b[1] - 0.15 || ly > b[4] + 0.15) continue;
            float x0 = (float) b[0] - pad, x1 = (float) b[3] + pad;
            float z0 = (float) b[2] - pad, z1 = (float) b[5] + pad;
            float yUp = ly + eps;
            float yDown = ly - eps;
            // Upward-facing quad (occludes water top face when viewing from above)
            vc.vertex(m, x0, yUp, z0).endVertex();
            vc.vertex(m, x0, yUp, z1).endVertex();
            vc.vertex(m, x1, yUp, z1).endVertex();
            vc.vertex(m, x1, yUp, z0).endVertex();
            // Downward-facing quad (occludes water underside when viewing from below)
            vc.vertex(m, x0, yDown, z0).endVertex();
            vc.vertex(m, x1, yDown, z0).endVertex();
            vc.vertex(m, x1, yDown, z1).endVertex();
            vc.vertex(m, x0, yDown, z1).endVertex();
        }
    }

    /** Soft cozy additive glow halos emitted by the cabin light strips in the selected light mode color. */
    private static void renderAmbientGlows(PoseStack ps, MultiBufferSource buffers, float[] tint, float alpha) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = ps.last().pose();
        float r = tint[0], g = tint[1], b = tint[2];
        // Port & starboard ceiling light rails: gentle downward glow curtains
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 1.875F;
            emitGlowCurtain(vc, m, x, 3.92F, -3.4F, x, 3.92F, 3.05F, x - side * 0.35F, 2.75F, -3.4F, x - side * 0.35F, 2.75F, 3.05F, r, g, b, alpha);
        }
        // Center ceiling light panel: soft downward bloom
        emitGlowCurtain(vc, m, -0.5F, 3.92F, -1.0F, 0.5F, 3.92F, -1.0F, -0.95F, 2.65F, -1.35F, 0.95F, 2.65F, -1.35F, r, g, b, alpha);
        emitGlowCurtain(vc, m, -0.5F, 3.92F, 0.5F, 0.5F, 3.92F, 0.5F, -0.95F, 2.65F, 0.85F, 0.95F, 2.65F, 0.85F, r, g, b, alpha);
        // Under-sofa cozy floor spill
        emitGlowCurtain(vc, m, 1.94F, 1.03F, -1.6F, 1.94F, 1.03F, 1.35F, 1.15F, 1.02F, -1.6F, 1.15F, 1.02F, 1.35F, r, g, b, alpha * 1.25F);
        // Under-coffee-table cozy floor spill
        emitGlowCurtain(vc, m, 0.92F, 1.03F, -0.88F, 1.56F, 1.03F, -0.88F, 0.65F, 1.02F, -1.15F, 1.83F, 1.02F, -1.15F, r, g, b, alpha);
        emitGlowCurtain(vc, m, 0.92F, 1.03F, 0.62F, 1.56F, 1.03F, 0.62F, 0.65F, 1.02F, 0.90F, 1.83F, 1.02F, 0.90F, r, g, b, alpha);
    }

    private static void emitGlowCurtain(VertexConsumer vc, Matrix4f m,
                                        float x0, float y0, float z0, float x1, float y1, float z1,
                                        float x2, float y2, float z2, float x3, float y3, float z3,
                                        float r, float g, float b, float a) {
        // Double-sided faded quad (bright at strip, 0 alpha at outer edge)
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 0F).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 0F).endVertex();

        vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 0F).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 0F).endVertex();
    }

    /** Two soft additive light cones from the chin lamps (render-only; see README for real block light). */
    private static void renderBeams(PoseStack ps, MultiBufferSource buffers) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = ps.last().pose();
        for (int side = -1; side <= 1; side += 2) {
            float cx = side * 1.0625F, cy = 1.125F, z0 = 5.57F, z1 = z0 + 12F;
            float a = 0.22F, r0 = 0.22F, r1 = 2.6F;
            float[][] near = {{cx - r0, cy - r0}, {cx + r0, cy - r0}, {cx + r0, cy + r0}, {cx - r0, cy + r0}};
            float[][] far = {{cx - r1, cy - r1 * 0.7F}, {cx + r1, cy - r1 * 0.7F}, {cx + r1, cy + r1 * 0.5F}, {cx - r1, cy + r1 * 0.5F}};
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                quad(vc, m, near[i][0], near[i][1], z0, near[j][0], near[j][1], z0, far[j][0], far[j][1], z1, far[i][0], far[i][1], z1, a);
                quad(vc, m, far[i][0], far[i][1], z1, far[j][0], far[j][1], z1, near[j][0], near[j][1], z0, near[i][0], near[i][1], z0, a);
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, float alpha) {
        boolean firstNear = z0 < z2;
        float an = firstNear ? alpha : 0, af = firstNear ? 0 : alpha;
        vc.vertex(m, x0, y0, z0).color(1F, 0.97F, 0.82F, an).endVertex();
        vc.vertex(m, x1, y1, z1).color(1F, 0.97F, 0.82F, an).endVertex();
        vc.vertex(m, x2, y2, z2).color(1F, 0.97F, 0.82F, af).endVertex();
        vc.vertex(m, x3, y3, z3).color(1F, 0.97F, 0.82F, af).endVertex();
    }

    /** Outline the part under the crosshair so players can see what a right-click will do. */
    private static void renderHoveredPart(SubmarineEntity sub, PoseStack ps, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Vec3 eye = mc.player.getEyePosition();
        SubmarineCollision.Hit h = SubmarineCollision.raycast(mc.level, mc.player, eye, mc.player.getViewVector(1F), mc.player.getBlockReach());
        if (h == null || h.sub() != sub || h.part() == null) return;
        double[] b = h.part().box;
        LevelRenderer.renderLineBox(ps, buffers.getBuffer(RenderType.lines()), b[0], b[1], b[2], b[3], b[4], b[5], 0.4F, 1F, 1F, 0.6F);
    }
}
