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

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Renders the hull straight from the Blockbench project, animating the named groups. */
public class SubmarineRenderer extends EntityRenderer<SubmarineEntity> {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceLocation MODEL_LOCATION = new ResourceLocation(SubmarineModule.MODID, "models/entity/submarine_hq.bbmodel");
    private static final ResourceLocation DEFAULT_TEXTURE = new ResourceLocation(SubmarineModule.MODID, "textures/entity/submarine/hull_purple.png");
    private static final Set<String> INTERIOR_GROUPS = Set.of("interior", "lights", "door_inner", "airlock_water", "engine_fire");
    private static final Set<String> INTERIOR_TEXTURES = Set.of("interior_wall", "floor_tile", "ceiling_panel", "airlock_wall", "airlock_grate");
    private static final float[][] AMBIENT_TINT = {{1.0F, 0.62F, 0.9F}, {0.55F, 0.95F, 1.0F}, {0.52F, 0.40F, 0.72F}};
    private static final float[][] INTERIOR_WASH = {{1.0F, 0.84F, 0.95F}, {0.82F, 0.97F, 1.0F}, {0.72F, 0.62F, 0.88F}};
    private static final double[][] WATER_SAMPLES = {{0, 0}, {0, 4.0}, {0, -4.0}, {2.5, 0}, {-2.5, 0}};
    private static final double INTERIOR_DETAIL_DIST_SQR = 36.0D * 36.0D;

    private static final int ANIM_NONE = 0;
    private static final int ANIM_HATCH_OUTER = 1;
    private static final int ANIM_DOOR_INNER = 2;
    private static final int ANIM_AIRLOCK_WATER = 3;
    private static final int ANIM_THRUSTER_LEFT = 4;
    private static final int ANIM_THRUSTER_RIGHT = 5;
    private static final int ANIM_PROPELLER_LEFT = 6;
    private static final int ANIM_PROPELLER_RIGHT = 7;
    private static final int ANIM_ENGINE_FIRE = 8;

    static BBModel model;
    private static RenderType[] types;
    private static boolean[] emissive, interiorTex, ambientTex, headlightTex, translucentTex;

    // Reusable per-tick scratch structures (render thread only)
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();
    private static final BlockPos.MutableBlockPos SCRATCH_ABOVE = new BlockPos.MutableBlockPos();
    private static final Map<Integer, WaterMaskCache> WATER_MASK_CACHE = new HashMap<>();

    public static final ResourceManagerReloadListener RELOADER = rm -> {
        try {
            model = BBModel.load(rm, MODEL_LOCATION, SubmarineModule.MODID);
            int n = model.textures.size();
            types = new RenderType[n]; emissive = new boolean[n]; interiorTex = new boolean[n]; ambientTex = new boolean[n]; headlightTex = new boolean[n]; translucentTex = new boolean[n];
            for (int i = 0; i < n; i++) {
                BBModel.Texture t = model.textures.get(i);
                emissive[i] = t.name().startsWith("glow_");
                interiorTex[i] = INTERIOR_TEXTURES.contains(t.name());
                ambientTex[i] = t.name().equals("glow_ambient");
                headlightTex[i] = t.name().equals("glow_headlight");
                translucentTex[i] = t.name().startsWith("glass_") || t.name().equals("glow_holo");
                // glow_* textures are drawn full-bright; only the hologram one needs blending
                types[i] = t.name().startsWith("glass_") ? RenderType.entityTranslucent(t.location())
                        : t.name().equals("glow_holo") ? RenderType.entityTranslucentEmissive(t.location()) : RenderType.entityCutout(t.location());
            }
            bakeGroupMetadata(model.root, false);
            WATER_MASK_CACHE.clear();
        } catch (Exception ex) {
            LOGGER.error("Could not load submarine model {}", MODEL_LOCATION, ex);
            model = null;
        }
    };

    private static void bakeGroupMetadata(BBModel.Group g, boolean parentInterior) {
        g.interior = parentInterior || INTERIOR_GROUPS.contains(g.name);
        g.animType = switch (g.name) {
            case "hatch_outer" -> ANIM_HATCH_OUTER;
            case "door_inner" -> ANIM_DOOR_INNER;
            case "airlock_water" -> ANIM_AIRLOCK_WATER;
            case "thruster_left" -> ANIM_THRUSTER_LEFT;
            case "thruster_right" -> ANIM_THRUSTER_RIGHT;
            case "propeller_left" -> ANIM_PROPELLER_LEFT;
            case "propeller_right" -> ANIM_PROPELLER_RIGHT;
            case "engine_fire" -> ANIM_ENGINE_FIRE;
            default -> ANIM_NONE;
        };
        // Group opaque quads by texture to batch draw calls, while keeping translucent quads last
        if (g.quadArray.length > 1) {
            Arrays.sort(g.quadArray, (a, b) -> {
                boolean ta = translucentTex[a.texture];
                boolean tb = translucentTex[b.texture];
                if (ta != tb) return ta ? 1 : -1;
                return Integer.compare(a.texture, b.texture);
            });
        }
        for (BBModel.Group child : g.childArray) {
            bakeGroupMetadata(child, g.interior);
        }
    }

    public SubmarineRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(SubmarineEntity e) {
        return DEFAULT_TEXTURE;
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
        renderGroup(model.root, sub, partialTick, ps, c);
        ps.popPose();

        // Distance-cull fine interior details (table items & subtle floor/ceiling light halos) beyond 36 blocks
        Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double camDistSqr = sub.distanceToSqr(camPos.x, camPos.y, camPos.z);
        if (camDistSqr <= INTERIOR_DETAIL_DIST_SQR) {
            renderTableItems(sub, ps, buffers, interiorLight);
            renderAmbientGlows(ps, buffers, AMBIENT_TINT[mode], mode == 2 ? 0.06F : 0.11F);
        }

        renderWaterMask(sub, partialTick, ps, buffers);
        if (sub.lightsOn()) renderBeams(ps, buffers);
        renderHoveredPart(sub, ps, buffers);
        ps.popPose();
        super.render(sub, entityYaw, partialTick, ps, buffers, packedLight);
    }

    private record Ctx(MultiBufferSource buffers, int light, int interiorLight,
                       float[] tint, float[] wash, boolean lights) {}

    private void renderGroup(BBModel.Group g, SubmarineEntity sub, float pt, PoseStack ps, Ctx c) {
        boolean pushed = false;
        if (g.animType != ANIM_NONE || g.hasRotation) {
            ps.pushPose();
            pushed = true;
            if (g.animType != ANIM_NONE && !animate(g, sub, pt, ps)) {
                ps.popPose();
                return;
            }
            if (g.hasRotation) {
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.ZP.rotationDegrees(g.rz));
                ps.mulPose(Axis.YP.rotationDegrees(g.ry));
                ps.mulPose(Axis.XP.rotationDegrees(g.rx));
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
        }

        BBModel.Quad[] quads = g.quadArray;
        if (quads.length > 0) {
            Matrix4f pose = ps.last().pose();
            Matrix3f normal = ps.last().normal();
            boolean inner = g.interior;
            float[] tint = c.tint();
            float[] wash = c.wash();
            boolean lightsOn = c.lights();
            int extLight = c.light();
            int intLight = c.interiorLight();
            MultiBufferSource buffers = c.buffers();
            int lastTex = -1;
            VertexConsumer vc = null;

            for (int qi = 0; qi < quads.length; qi++) {
                BBModel.Quad q = quads[qi];
                int t = q.texture;
                if (t != lastTex) {
                    vc = buffers.getBuffer(types[t]);
                    lastTex = t;
                }
                boolean isHeadlight = headlightTex[t];
                boolean glow = emissive[t] && !(isHeadlight && !lightsOn);
                boolean isInner = inner || interiorTex[t];
                int light = glow ? LightTexture.FULL_BRIGHT : isInner ? intLight : extLight;
                float r = 1F, gr = 1F, b = 1F;
                if (ambientTex[t]) {
                    r = tint[0]; gr = tint[1]; b = tint[2];
                } else if (isInner && !glow) {
                    r = wash[0]; gr = wash[1]; b = wash[2];
                }
                if (isHeadlight && !lightsOn) {
                    r = gr = b = 0.45F;
                }
                float[] pos = q.pos;
                float[] uv = q.uv;
                float nx = q.nx, ny = q.ny, nz = q.nz;
                vc.vertex(pose, pos[0], pos[1], pos[2]).color(r, gr, b, 1F).uv(uv[0], uv[1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
                vc.vertex(pose, pos[3], pos[4], pos[5]).color(r, gr, b, 1F).uv(uv[2], uv[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
                vc.vertex(pose, pos[6], pos[7], pos[8]).color(r, gr, b, 1F).uv(uv[4], uv[5]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
                vc.vertex(pose, pos[9], pos[10], pos[11]).color(r, gr, b, 1F).uv(uv[6], uv[7]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
            }
        }

        BBModel.Group[] children = g.childArray;
        for (int ci = 0; ci < children.length; ci++) {
            renderGroup(children[ci], sub, pt, ps, c);
        }
        if (pushed) {
            ps.popPose();
        }
    }

    /** Groups skipped by the item icon: nothing of them is visible (or meaningful) from outside a closed hull. */
    private static final Set<String> ICON_SKIP_GROUPS = Set.of("interior", "lights", "door_inner", "airlock_water", "engine_fire");

    /**
     * Static exterior-only draw for the item icon, in model pixels (caller scales). No animation, water mask,
     * beams or per-entity lookups, and the cabin is skipped, so it costs roughly the hull's quads and nothing else.
     */
    static boolean renderExterior(PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (model == null) return false;
        renderStaticGroup(model.root, ps, buffers, light, overlay);
        return true;
    }

    private static void renderStaticGroup(BBModel.Group g, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (g.interior || ICON_SKIP_GROUPS.contains(g.name)) return;
        if (g.hasRotation) {
            ps.pushPose();
            ps.translate(g.ox, g.oy, g.oz);
            ps.mulPose(Axis.ZP.rotationDegrees(g.rz));
            ps.mulPose(Axis.YP.rotationDegrees(g.ry));
            ps.mulPose(Axis.XP.rotationDegrees(g.rx));
            ps.translate(-g.ox, -g.oy, -g.oz);
        }
        BBModel.Quad[] quads = g.quadArray;
        if (quads.length > 0) {
            Matrix4f pose = ps.last().pose();
            Matrix3f normal = ps.last().normal();
            int lastTex = -1;
            VertexConsumer vc = null;
            for (BBModel.Quad q : quads) {
                int t = q.texture;
                if (interiorTex[t]) continue;
                if (t != lastTex) {
                    vc = buffers.getBuffer(types[t]);
                    lastTex = t;
                }
                int l = emissive[t] ? LightTexture.FULL_BRIGHT : light;
                float[] pos = q.pos;
                float[] uv = q.uv;
                for (int v = 0; v < 4; v++) {
                    vc.vertex(pose, pos[v * 3], pos[v * 3 + 1], pos[v * 3 + 2]).color(1F, 1F, 1F, 1F)
                            .uv(uv[v * 2], uv[v * 2 + 1]).overlayCoords(overlay).uv2(l)
                            .normal(normal, q.nx, q.ny, q.nz).endVertex();
                }
            }
        }
        for (BBModel.Group child : g.childArray) {
            renderStaticGroup(child, ps, buffers, light, overlay);
        }
        if (g.hasRotation) ps.popPose();
    }

    /** Animated groups, by baked animType. Returns false to skip drawing the group. */
    private static boolean animate(BBModel.Group g, SubmarineEntity sub, float pt, PoseStack ps) {
        AirlockController a = sub.airlock;
        switch (g.animType) {
            case ANIM_HATCH_OUTER -> {
                float p = smooth(Mth.lerp(pt, sub.outerProgressO, a.outerProgress));
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.XP.rotationDegrees(80 * p));    // swings up and out like an awning
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case ANIM_DOOR_INNER -> {
                float p = smooth(Mth.lerp(pt, sub.innerProgressO, a.innerProgress));
                ps.translate(20 * p, 0, 0);                     // slides into the bulkhead
            }
            case ANIM_AIRLOCK_WATER -> {
                if (a.water < 0.02F) return false;
                ps.translate(g.ox, g.oy, g.oz);
                ps.scale(1, a.water, 1);
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case ANIM_THRUSTER_LEFT -> {
                float d = smooth(Mth.lerp(pt, sub.thrusterDeployO, sub.thrusterDeploy));
                ps.translate(16 * d, 0, -4 * d);
            }
            case ANIM_THRUSTER_RIGHT -> {
                float d = smooth(Mth.lerp(pt, sub.thrusterDeployO, sub.thrusterDeploy));
                ps.translate(-16 * d, 0, -4 * d);
            }
            case ANIM_PROPELLER_LEFT -> {
                float ang = Mth.lerp(pt, sub.propellerAngleO, sub.propellerAngle);
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.ZP.rotationDegrees(ang));
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case ANIM_PROPELLER_RIGHT -> {
                float ang = Mth.lerp(pt, sub.propellerAngleO, sub.propellerAngle);
                ps.translate(g.ox, g.oy, g.oz);
                ps.mulPose(Axis.ZP.rotationDegrees(-ang));
                ps.translate(-g.ox, -g.oy, -g.oz);
            }
            case ANIM_ENGINE_FIRE -> {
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
     * Water surface Y levels are sampled once per tick per submarine (instead of every frame) to avoid 40+
     * getFluidState() calls per frame.
     */
    private static void renderWaterMask(SubmarineEntity sub, float pt, PoseStack ps, MultiBufferSource buffers) {
        Level level = sub.level();
        double subY = Mth.lerp(pt, sub.yOld, sub.getY());
        WaterMaskCache cache = WATER_MASK_CACHE.get(sub.getId());
        if (cache == null) {
            if (WATER_MASK_CACHE.size() > 16) WATER_MASK_CACHE.clear();
            cache = new WaterMaskCache();
            WATER_MASK_CACHE.put(sub.getId(), cache);
        }

        if (cache.tick != sub.tickCount) {
            cache.tick = sub.tickCount;
            cache.count = 0;
            SubFrame f = sub.frame();
            int minY = Mth.floor(sub.getY());
            int maxY = Mth.floor(sub.getY() + SubmarineGeometry.HEIGHT);
            for (double[] s : WATER_SAMPLES) {
                int bx = Mth.floor(f.worldX(s[0], s[1]));
                int bz = Mth.floor(f.worldZ(s[0], s[1]));
                for (int by = minY; by <= maxY; by++) {
                    SCRATCH_POS.set(bx, by, bz);
                    FluidState fs = level.getFluidState(SCRATCH_POS);
                    if (!fs.is(FluidTags.WATER)) continue;
                    SCRATCH_ABOVE.set(bx, by + 1, bz);
                    if (level.getFluidState(SCRATCH_ABOVE).is(FluidTags.WATER)) continue;
                    double sy = by + fs.getHeight(level, SCRATCH_POS);
                    boolean dup = false;
                    for (int i = 0; i < cache.count; i++) {
                        if (Math.abs(cache.surfaces[i] - sy) < 0.01) { dup = true; break; }
                    }
                    if (!dup && cache.count < cache.surfaces.length) cache.surfaces[cache.count++] = sy;
                }
            }
        }
        if (cache.count == 0) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.waterMask());
        Matrix4f m = ps.last().pose();
        boolean dryAirlock = sub.airlock.airlockDry(sub.isInWaterFlag());
        for (int i = 0; i < cache.count; i++) {
            float ly = (float) (cache.surfaces[i] - subY);
            emitWaterMaskBoxes(vc, m, SubmarineGeometry.CABIN, ly);
            if (dryAirlock) emitWaterMaskBoxes(vc, m, SubmarineGeometry.AIRLOCK, ly);
        }
    }

    private static final class WaterMaskCache {
        int tick = Integer.MIN_VALUE;
        int count = 0;
        final double[] surfaces = new double[4];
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

    /** Two soft additive light cones from the chin lamps (zero per-frame array allocations). */
    private static void renderBeams(PoseStack ps, MultiBufferSource buffers) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = ps.last().pose();
        final float cy = 1.125F, z0 = 5.57F, z1 = z0 + 12F;
        final float a = 0.22F, r0 = 0.22F, r1 = 2.6F;
        final float ny0 = cy - r0, ny1 = cy + r0;
        final float fy0 = cy - r1 * 0.7F, fy1 = cy + r1 * 0.5F;
        for (int side = -1; side <= 1; side += 2) {
            float cx = side * 1.0625F;
            float nx0 = cx - r0, nx1 = cx + r0;
            float fx0 = cx - r1, fx1 = cx + r1;
            emitBeamSide(vc, m, nx0, ny0, nx1, ny0, fx1, fy0, fx0, fy0, z0, z1, a);
            emitBeamSide(vc, m, nx1, ny0, nx1, ny1, fx1, fy1, fx1, fy0, z0, z1, a);
            emitBeamSide(vc, m, nx1, ny1, nx0, ny1, fx0, fy1, fx1, fy1, z0, z1, a);
            emitBeamSide(vc, m, nx0, ny1, nx0, ny0, fx0, fy0, fx0, fy1, z0, z1, a);
        }
    }

    private static void emitBeamSide(VertexConsumer vc, Matrix4f m,
                                     float nxA, float nyA, float nxB, float nyB,
                                     float fxB, float fyB, float fxA, float fyA,
                                     float z0, float z1, float alpha) {
        vc.vertex(m, nxA, nyA, z0).color(1F, 0.97F, 0.82F, alpha).endVertex();
        vc.vertex(m, nxB, nyB, z0).color(1F, 0.97F, 0.82F, alpha).endVertex();
        vc.vertex(m, fxB, fyB, z1).color(1F, 0.97F, 0.82F, 0F).endVertex();
        vc.vertex(m, fxA, fyA, z1).color(1F, 0.97F, 0.82F, 0F).endVertex();

        vc.vertex(m, fxA, fyA, z1).color(1F, 0.97F, 0.82F, 0F).endVertex();
        vc.vertex(m, fxB, fyB, z1).color(1F, 0.97F, 0.82F, 0F).endVertex();
        vc.vertex(m, nxB, nyB, z0).color(1F, 0.97F, 0.82F, alpha).endVertex();
        vc.vertex(m, nxA, nyA, z0).color(1F, 0.97F, 0.82F, alpha).endVertex();
    }

    /** Outline the part under the crosshair so players can see what a right-click will do. */
    private static void renderHoveredPart(SubmarineEntity sub, PoseStack ps, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        double reach = mc.player.getBlockReach();
        double maxDist = reach + 10.0D;
        if (sub.distanceToSqr(mc.player) > maxDist * maxDist) return;
        Vec3 eye = mc.player.getEyePosition();
        SubmarineCollision.Hit h = SubmarineCollision.raycast(mc.level, mc.player, eye, mc.player.getViewVector(1F), reach);
        if (h == null || h.sub() != sub || h.part() == null) return;
        double[] b = h.part().box;
        LevelRenderer.renderLineBox(ps, buffers.getBuffer(RenderType.lines()), b[0], b[1], b[2], b[3], b[4], b[5], 0.4F, 1F, 1F, 0.6F);
    }
}
