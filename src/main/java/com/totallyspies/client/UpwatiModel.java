package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Blockbench-authored 3D model for the UPWATI underwater breathing helmet.
 * Renders opaque purple/magenta/lavender helmet parts first, followed by the
 * translucent aqua-cyan bubble visor so the player's face remains visible inside.
 */
@OnlyIn(Dist.CLIENT)
public final class UpwatiModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "upwati"), "main");
    public static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/upwati.png");

    private static UpwatiModel instance;

    private final ModelPart head;
    private final ModelPart shell;
    private final ModelPart trim;
    private final ModelPart earPods;
    private final ModelPart breathingHose;
    private final ModelPart visor;

    private UpwatiModel(ModelPart root) {
        this.head = root.getChild("head");
        this.shell = this.head.getChild("shell");
        this.trim = this.head.getChild("trim");
        this.earPods = this.head.getChild("ear_pods");
        this.breathingHose = this.head.getChild("breathing_hose");
        this.visor = this.head.getChild("visor");
    }

    public static UpwatiModel get() {
        if (instance == null) {
            instance = new UpwatiModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER_LOCATION));
        }
        return instance;
    }

    public static void invalidateCache() {
        instance = null;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition shell = head.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -10.0F, -1.8F, 9.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(30, 0).addBox(-2.5F, -10.5F, -1.6F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 8).addBox(-4.5F, -9.0F, 4.0F, 9.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 12).addBox(-6.0F, -7.0F, -2.5F, 2.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 12).mirror().addBox(4.0F, -7.0F, -2.5F, 2.0F, 5.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(20, 12).addBox(-5.0F, -9.0F, -2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(20, 12).mirror().addBox(4.0F, -9.0F, -2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(36, 12).addBox(-5.0F, -2.5F, -3.5F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.2F))
                .texOffs(36, 12).mirror().addBox(4.0F, -2.5F, -3.5F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.2F)).mirror(false)
                .texOffs(64, 64).addBox(-5.0F, -1.0F, -3.5F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(64, 64).mirror().addBox(4.0F, -1.0F, -3.5F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(64, 84).addBox(-3.0F, -1.0F, -5.4F, 6.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 22).addBox(-5.0F, -8.0F, 4.0F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 24).addBox(-5.5F, -6.5F, 4.0F, 11.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(20, 22).addBox(-5.0F, -2.5F, 4.0F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(64, 92).addBox(-4.0F, -1.0F, 4.0F, 8.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);

        shell.addOrReplaceChild("shell_cheek_r_r1", CubeListBuilder.create()
                .texOffs(64, 76).mirror().addBox(-0.5F, -1.0F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(3.9F, -0.2F, -4.6F, 0.0F, 0.733F, 0.0F));
        shell.addOrReplaceChild("shell_cheek_l_r1", CubeListBuilder.create()
                .texOffs(64, 76).addBox(-0.5F, -1.0F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.9F, -0.2F, -4.6F, 0.0F, -0.733F, 0.0F));

        PartDefinition trim = head.addOrReplaceChild("trim", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-4.0F, -9.7F, -1.9F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.15F))
                .texOffs(0, 48).addBox(-2.0F, -10.6F, -1.4F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.15F))
                .texOffs(28, 48).addBox(-2.0F, -7.8F, 5.4F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F))
                .texOffs(42, 48).addBox(-1.0F, -5.5F, 5.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F))
                .texOffs(64, 100).addBox(-0.5F, -5.0F, 5.7F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.18F)), PartPose.ZERO);

        trim.addOrReplaceChild("trim_back_upper_r_r1", CubeListBuilder.create()
                .texOffs(18, 48).mirror().addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.1F)).mirror(false),
                PartPose.offsetAndRotation(3.1F, -7.8F, 5.1F, 0.4189F, 0.0F, 0.3142F));
        trim.addOrReplaceChild("trim_back_upper_l_r1", CubeListBuilder.create()
                .texOffs(18, 48).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-3.1F, -7.8F, 5.1F, 0.4189F, 0.0F, -0.3142F));
        trim.addOrReplaceChild("trim_side_upper_r_r1", CubeListBuilder.create()
                .texOffs(34, 32).mirror().addBox(-0.5F, -3.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.2F)).mirror(false),
                PartPose.offsetAndRotation(5.2F, -6.9F, -1.8F, -0.6632F, 0.0F, -0.3142F));
        trim.addOrReplaceChild("trim_side_upper_l_r1", CubeListBuilder.create()
                .texOffs(34, 32).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-5.2F, -6.9F, -1.8F, -0.6632F, 0.0F, 0.3142F));
        trim.addOrReplaceChild("trim_side_lower_r_r1", CubeListBuilder.create()
                .texOffs(28, 32).mirror().addBox(-0.5F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.15F)).mirror(false)
                .texOffs(28, 32).addBox(-11.1F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(5.3F, -3.2F, -3.6F, -0.0698F, 0.0F, 0.0F));
        trim.addOrReplaceChild("trim_cheek_r_r1", CubeListBuilder.create()
                .texOffs(18, 32).mirror().addBox(-0.5F, -1.0F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.15F)).mirror(false),
                PartPose.offsetAndRotation(4.1F, -0.6F, -5.0F, 0.2443F, 0.733F, -0.1745F));
        trim.addOrReplaceChild("trim_cheek_l_r1", CubeListBuilder.create()
                .texOffs(18, 32).addBox(-0.5F, -1.0F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-4.1F, -0.6F, -5.0F, 0.2443F, -0.733F, 0.1745F));
        trim.addOrReplaceChild("trim_chin_vent_bot_r1", CubeListBuilder.create()
                .texOffs(52, 52).addBox(-1.5F, -0.25F, -0.95F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.36F))
                .texOffs(52, 52).addBox(-1.5F, -1.05F, -0.95F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.36F))
                .texOffs(0, 32).addBox(-3.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, -5.7F, 0.384F, 0.0F, 0.0F));

        head.addOrReplaceChild("ear_pods", CubeListBuilder.create()
                .texOffs(24, 64).addBox(-6.5F, -5.0F, -2.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.12F))
                .texOffs(24, 64).addBox(-6.5F, -4.5F, -2.5F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(24, 72).addBox(-6.5F, -5.5F, -1.5F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(12, 74).addBox(-7.3F, -5.0F, -2.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.08F))
                .texOffs(0, 64).addBox(-7.3F, -4.5F, -2.5F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.18F))
                .texOffs(0, 72).addBox(-7.3F, -5.5F, -1.5F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.18F))
                .texOffs(24, 64).mirror().addBox(5.5F, -5.0F, -2.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.12F)).mirror(false)
                .texOffs(24, 64).mirror().addBox(5.5F, -4.5F, -2.5F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(24, 72).mirror().addBox(5.5F, -5.5F, -1.5F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(12, 74).mirror().addBox(6.3F, -5.0F, -2.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.08F)).mirror(false)
                .texOffs(0, 64).mirror().addBox(6.3F, -4.5F, -2.5F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.18F)).mirror(false)
                .texOffs(0, 72).mirror().addBox(6.3F, -5.5F, -1.5F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.18F)).mirror(false),
                PartPose.ZERO);

        PartDefinition breathingHose = head.addOrReplaceChild("breathing_hose", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -10.7F, 5.4F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
                .texOffs(44, 64).addBox(-1.5F, -10.2F, 5.4F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F))
                .texOffs(44, 80).addBox(-1.0F, -9.5F, 5.4F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
                .texOffs(44, 64).addBox(-1.5F, -9.0F, 5.4F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F))
                .texOffs(44, 80).addBox(-1.0F, -8.3F, 5.4F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)), PartPose.ZERO);

        breathingHose.addOrReplaceChild("hose_rib_07_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -10.9F, 6.4F, -3.0369F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_06_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -11.6F, 6.2F, -2.8274F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_06_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -12.2F, 5.8F, -2.5482F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_05_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -12.8F, 5.3F, -2.3038F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_05_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -13.3F, 4.7F, -2.0595F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_04_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -13.6F, 4.0F, -1.8151F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_04_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -13.7F, 3.2F, -1.5708F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_03_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -13.6F, 2.4F, -1.3265F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_03_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -13.3F, 1.7F, -1.0821F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_02_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -12.8F, 1.1F, -0.8378F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_02_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -12.2F, 0.6F, -0.5934F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_joint_01_r1", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -11.6F, 0.2F, -0.384F, 0.0F, 0.0F));
        breathingHose.addOrReplaceChild("hose_rib_01_r1", CubeListBuilder.create()
                .texOffs(44, 64).addBox(-1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -10.9F, 0.0F, -0.1396F, 0.0F, 0.0F));

        PartDefinition visor = head.addOrReplaceChild("visor", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-3.0F, -7.0F, -7.6F, 6.0F, 4.0F, 1.0F, new CubeDeformation(-0.25F))
                .texOffs(64, 16).addBox(-3.5F, -9.2F, -5.6F, 7.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F))
                .texOffs(64, 24).addBox(-5.5F, -7.4F, -5.6F, 1.0F, 5.0F, 4.0F, new CubeDeformation(-0.25F))
                .texOffs(64, 24).mirror().addBox(4.5F, -7.4F, -5.6F, 1.0F, 5.0F, 4.0F, new CubeDeformation(-0.25F)).mirror(false),
                PartPose.ZERO);

        visor.addOrReplaceChild("visor_bot_corner_r_r1", CubeListBuilder.create()
                .texOffs(104, 24).mirror().addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F)).mirror(false),
                PartPose.offsetAndRotation(3.55F, -2.2F, -5.95F, 0.6109F, -0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_bot_corner_l_r1", CubeListBuilder.create()
                .texOffs(104, 24).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-3.55F, -2.2F, -5.95F, 0.6109F, 0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_top_corner_r_r1", CubeListBuilder.create()
                .texOffs(104, 16).mirror().addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F)).mirror(false),
                PartPose.offsetAndRotation(3.55F, -7.55F, -5.9F, -0.6109F, -0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_top_corner_l_r1", CubeListBuilder.create()
                .texOffs(104, 16).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-3.55F, -7.55F, -5.9F, -0.6109F, 0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_top_side_r_r1", CubeListBuilder.create()
                .texOffs(90, 24).mirror().addBox(-0.5F, -1.5F, -2.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F)).mirror(false),
                PartPose.offsetAndRotation(4.0F, -7.8F, -3.6F, 0.0F, 0.0F, -0.7854F));
        visor.addOrReplaceChild("visor_top_side_l_r1", CubeListBuilder.create()
                .texOffs(90, 24).addBox(-0.5F, -1.5F, -2.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-4.0F, -7.8F, -3.6F, 0.0F, 0.0F, 0.7854F));
        visor.addOrReplaceChild("visor_front_cheek_r_r1", CubeListBuilder.create()
                .texOffs(76, 24).mirror().addBox(-0.5F, -2.0F, -1.5F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F)).mirror(false),
                PartPose.offsetAndRotation(3.9F, -4.9F, -6.1F, 0.0F, 0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_front_cheek_l_r1", CubeListBuilder.create()
                .texOffs(76, 24).addBox(-0.5F, -2.0F, -1.5F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-3.9F, -4.9F, -6.1F, 0.0F, -0.7854F, 0.0F));
        visor.addOrReplaceChild("visor_front_bot_bevel_r1", CubeListBuilder.create()
                .texOffs(82, 16).addBox(-3.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.0F, -2.1F, -6.3F, 0.7854F, 0.0F, 0.0F));
        visor.addOrReplaceChild("visor_front_top_bevel_r1", CubeListBuilder.create()
                .texOffs(82, 0).addBox(-3.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, -6.2F, -0.7854F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    public void renderOnHead(ModelPart playerHead, PoseStack pose, MultiBufferSource buffer,
                             int light, int overlay, boolean foil) {
        head.copyFrom(playerHead);
        renderTwoPass(pose, buffer, light, overlay, foil, false);
    }

    public void renderItem(PoseStack pose, MultiBufferSource buffer, int light, int overlay, boolean foil) {
        head.setPos(0.0F, 0.0F, 0.0F);
        head.setRotation(0.0F, 0.0F, 0.0F);
        renderTwoPass(pose, buffer, light, overlay, foil, true);
    }

    private void renderTwoPass(PoseStack pose, MultiBufferSource buffer, int light, int overlay,
                               boolean foil, boolean itemMode) {
        // Pass 1: Opaque helmet shell, magenta trim, ear pods, and ribbed breathing hose
        shell.visible = true;
        trim.visible = true;
        earPods.visible = true;
        breathingHose.visible = true;
        visor.visible = false;
        VertexConsumer opaqueConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, RenderType.entityCutoutNoCull(TEXTURE), itemMode, foil);
        head.render(pose, opaqueConsumer, light, overlay);

        // Pass 2: Crystal-clear translucent baby-blue visor glass (culled so inner pane back-faces don't obscure the face)
        shell.visible = false;
        trim.visible = false;
        earPods.visible = false;
        breathingHose.visible = false;
        visor.visible = true;
        VertexConsumer glassConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, RenderType.entityTranslucentCull(TEXTURE), itemMode, foil);
        head.render(pose, glassConsumer, light, overlay);

        // Restore visibility
        shell.visible = true;
        trim.visible = true;
        earPods.visible = true;
        breathingHose.visible = true;
        visor.visible = true;
    }
}
