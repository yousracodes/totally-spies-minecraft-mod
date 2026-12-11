package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Animated 3D clamshell Compowder sculpted as a sleek rounded pebble/saucer compact
 * matching the classic pastel-pink, deep-plum, and emerald-orb reference design.
 * Always renders in authentic reference colors regardless of equipped spy suit.
 */
public final class CompowderModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "compowder"), "main"
    );
    public static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/compowder_3d.png"
    );

    private final ModelPart baseShell;
    private final ModelPart baseInterior;
    private final ModelPart greenOrb;
    private final ModelPart lidHinge;
    private final ModelPart lidShell;
    private final ModelPart innerScreen;

    public CompowderModel(ModelPart root) {
        this.baseShell = root.getChild("base_shell");
        this.baseInterior = root.getChild("base_interior");
        this.greenOrb = root.getChild("green_orb");
        this.lidHinge = root.getChild("lid_hinge");
        this.lidShell = lidHinge.getChild("lid_shell");
        this.innerScreen = lidHinge.getChild("inner_screen");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // === BOTTOM HALF: Deep plum tapered saucer bowl + dark seam + sculpted pink clasp housing ===
        root.addOrReplaceChild("base_shell", CubeListBuilder.create()
                        // Dark equatorial seam ring
                        .texOffs(0, 40).addBox(-5.2F, -0.15F, -3.7F, 10.4F, 0.45F, 7.4F)
                        .texOffs(0, 40).addBox(-4.2F, -0.15F, -4.4F, 8.4F, 0.45F, 8.8F)
                        .texOffs(0, 40).addBox(-5.9F, -0.15F, -2.5F, 11.8F, 0.45F, 5.0F)

                        // Tier 1: Wide upper plum bowl
                        .texOffs(0, 22).addBox(-4.8F, 0.30F, -3.5F, 9.6F, 1.05F, 7.0F)
                        .texOffs(0, 22).addBox(-3.8F, 0.30F, -4.15F, 7.6F, 1.05F, 8.3F)
                        .texOffs(0, 22).addBox(-5.5F, 0.30F, -2.3F, 11.0F, 1.05F, 4.6F)

                        // Tier 2: Tapered lower plum bowl
                        .texOffs(0, 22).addBox(-3.8F, 1.30F, -2.8F, 7.6F, 0.85F, 5.6F)
                        .texOffs(0, 22).addBox(-4.5F, 1.30F, -1.8F, 9.0F, 0.85F, 3.6F)
                        .texOffs(0, 22).addBox(-2.9F, 1.30F, -3.3F, 5.8F, 0.85F, 6.6F)

                        // Tier 3: Flat rounded bottom foot
                        .texOffs(0, 32).addBox(-2.7F, 2.10F, -2.0F, 5.4F, 0.45F, 4.0F)

                        // Front sculpted pastel-pink clasp bezel housing (wraps around the green orb)
                        .texOffs(34, 0).addBox(-1.65F, -1.15F, 3.35F, 3.3F, 2.75F, 1.65F)
                        .texOffs(34, 0).addBox(-1.95F, -0.75F, 3.55F, 3.9F, 1.95F, 1.35F)
                        // Recessed dark ring socket inside clasp
                        .texOffs(34, 6).addBox(-1.25F, -0.70F, 4.40F, 2.5F, 1.85F, 0.70F)

                        // Back rounded hinge cap
                        .texOffs(34, 0).addBox(-1.9F, -0.75F, -4.95F, 3.8F, 1.35F, 0.90F),
                PartPose.ZERO);

        // === INSIDE BASE: Dark blue keypad tray, 5 yellow keys, side blue keys, cyan lower bar ===
        root.addOrReplaceChild("base_interior", CubeListBuilder.create()
                        // Inner dark blue deck
                        .texOffs(0, 46).addBox(-4.4F, -0.22F, -3.2F, 8.8F, 0.30F, 6.4F)
                        // 5 raised yellow keypad buttons
                        .texOffs(48, 0).addBox(-3.45F, -0.46F, -1.45F, 1.2F, 0.32F, 1.4F)
                        .texOffs(48, 0).addBox(-2.05F, -0.46F, -1.45F, 1.2F, 0.32F, 1.4F)
                        .texOffs(48, 0).addBox(-0.65F, -0.46F, -1.45F, 1.3F, 0.32F, 1.4F)
                        .texOffs(48, 0).addBox(0.85F, -0.46F, -1.45F, 1.2F, 0.32F, 1.4F)
                        .texOffs(48, 0).addBox(2.25F, -0.46F, -1.45F, 1.2F, 0.32F, 1.4F)
                        // Side blue auxiliary keys
                        .texOffs(48, 6).addBox(-4.35F, -0.38F, -1.2F, 0.75F, 0.25F, 2.3F)
                        .texOffs(48, 6).addBox(3.60F, -0.38F, -1.2F, 0.75F, 0.25F, 2.3F)
                        // Cyan lower status strip
                        .texOffs(48, 12).addBox(-2.2F, -0.34F, 0.55F, 4.4F, 0.24F, 1.45F),
                PartPose.ZERO);

        // === EMISSIVE EMERALD GREEN ORB nestled in the front clasp ===
        root.addOrReplaceChild("green_orb", CubeListBuilder.create()
                        .texOffs(48, 18).addBox(-0.95F, -0.45F, 4.55F, 1.9F, 1.40F, 0.75F, new CubeDeformation(0.06F))
                        .texOffs(48, 18).addBox(-0.70F, -0.70F, 4.60F, 1.4F, 1.90F, 0.65F, new CubeDeformation(0.04F)),
                PartPose.ZERO);

        // === TOP LID: Pivoted at back hinge (y = -0.15, z = -4.4) ===
        PartDefinition lidHinge = root.addOrReplaceChild("lid_hinge", CubeListBuilder.create(),
                PartPose.offset(0.0F, -0.15F, -4.4F));

        // Glossy pastel-pink domed saucer lid + circular top cap + hot-pink heart emblem + inner bezel
        lidHinge.addOrReplaceChild("lid_shell", CubeListBuilder.create()
                        // Tier 1: Wide lower lid rim (matches equator oval)
                        .texOffs(0, 0).addBox(-4.9F, -0.95F, 0.75F, 9.8F, 0.95F, 7.2F)
                        .texOffs(0, 0).addBox(-3.9F, -0.95F, 0.10F, 7.8F, 0.95F, 8.5F)
                        .texOffs(0, 0).addBox(-5.65F, -0.90F, 1.95F, 11.3F, 0.90F, 4.8F)

                        // Tier 2: Smooth mid dome
                        .texOffs(0, 0).addBox(-4.0F, -1.75F, 1.35F, 8.0F, 0.85F, 6.0F)
                        .texOffs(0, 0).addBox(-4.75F, -1.65F, 2.35F, 9.5F, 0.75F, 4.0F)
                        .texOffs(0, 0).addBox(-3.0F, -1.75F, 0.75F, 6.0F, 0.85F, 7.2F)

                        // Tier 3: Upper dome crown
                        .texOffs(0, 10).addBox(-3.0F, -2.25F, 2.05F, 6.0F, 0.55F, 4.6F)
                        .texOffs(0, 10).addBox(-3.6F, -2.18F, 2.75F, 7.2F, 0.48F, 3.2F)

                        // Recessed circular top cap on crown (signature ring from reference pic)
                        .texOffs(34, 12).addBox(-2.15F, -2.42F, 2.55F, 4.3F, 0.24F, 3.4F)

                        // Hot-pink heart emblem near front-top of lid
                        .texOffs(48, 28).addBox(-0.85F, -2.02F, 6.25F, 1.7F, 0.30F, 1.35F)

                        // Inner dark purple bezel around screen (recessed inside lid so it never pokes through when closed)
                        .texOffs(0, 46).addBox(-3.8F, -0.24F, 1.45F, 7.6F, 0.24F, 5.8F),
                PartPose.ZERO);

        // Emissive glowing blue inner oval screen on underside of lid
        lidHinge.addOrReplaceChild("inner_screen", CubeListBuilder.create()
                        .texOffs(30, 46).addBox(-3.45F, 0.02F, 1.75F, 6.9F, 0.18F, 5.2F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack pose, MultiBufferSource buffer, int light, int overlay,
                       boolean foil, float openProgress, boolean alertPulse, float timeSec) {
        float clampedOpen = Mth.clamp(openProgress, 0.0F, 1.0F);
        // Smooth ease-out hinge opening (~110 degrees)
        float eased = 1.0F - (1.0F - clampedOpen) * (1.0F - clampedOpen);
        lidHinge.xRot = eased * 1.92F;

        VertexConsumer cutout = ItemRenderer.getFoilBufferDirect(buffer, RenderType.entityCutoutNoCull(TEXTURE), true, foil);

        // Always render in authentic reference colors (never tinted by spy suit or theme)
        baseShell.render(pose, cutout, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        if (clampedOpen > 0.03F) {
            baseInterior.render(pose, cutout, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }

        pose.pushPose();
        lidHinge.translateAndRotate(pose);
        lidShell.render(pose, cutout, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();

        // Emissive emerald green jewel orb (subtle glow normally, pulses brightly on incoming Jerry call)
        float pulse = alertPulse ? (0.76F + 0.24F * Mth.sin(timeSec * 8.0F)) : 0.96F;
        VertexConsumer emissive = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        greenOrb.render(pose, emissive, LightTexture.FULL_BRIGHT, overlay, pulse, 1.0F, pulse, 1.0F);

        // Emissive inner blue screen when opened
        if (clampedOpen > 0.05F) {
            pose.pushPose();
            lidHinge.translateAndRotate(pose);
            float screenGlow = alertPulse ? (0.78F + 0.22F * Mth.sin(timeSec * 6.5F)) : 0.96F;
            innerScreen.render(pose, emissive, LightTexture.FULL_BRIGHT, overlay,
                    alertPulse ? 0.65F * screenGlow : 0.92F,
                    1.0F * screenGlow,
                    1.0F,
                    1.0F);
            pose.popPose();
        }
    }
}
