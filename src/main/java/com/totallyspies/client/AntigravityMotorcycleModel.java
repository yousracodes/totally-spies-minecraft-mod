package com.totallyspies.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Anti-gravity motorcycle (Riftglider model). Minecraft 1.20.1, Mojang mappings. Front of the bike faces -Z. */
public class AntigravityMotorcycleModel<T extends Entity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation("totallyspies", "antigravity_motorcycle"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart steering;
    private final ModelPart frontWheel;
    private final ModelPart rearWheel;
    private final ModelPart frontThrust;
    private final ModelPart rearThrust;
    private final ModelPart exhaustLeft;
    private final ModelPart jetLeft;
    private final ModelPart exhaustRight;
    private final ModelPart jetRight;

    public AntigravityMotorcycleModel(ModelPart root) {
        super(RenderType::entityTranslucent); // needed for the windshield and thrust beams
        this.root = root;
        ModelPart riftglider = root.getChild("riftglider");
        this.body = riftglider.getChild("body");
        this.steering = this.body.getChild("steering");
        this.frontWheel = this.steering.getChild("front_wheel");
        this.rearWheel = this.body.getChild("rear_wheel");
        this.frontThrust = this.steering.getChild("front_thrust");
        this.rearThrust = this.body.getChild("rear_thrust");
        this.exhaustLeft = this.body.getChild("exhaust_left");
        this.jetLeft = this.exhaustLeft.getChild("jet_left");
        this.exhaustRight = this.body.getChild("exhaust_right");
        this.jetRight = this.exhaustRight.getChild("jet_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition riftglider = mesh.getRoot().addOrReplaceChild("riftglider", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = riftglider.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-2.0F, -1.0F, -5.0F, 4.0F, 5.0F, 9.0F) // engine
                .texOffs(36, 14).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 3.0F, 5.0F) // cylinders
                .texOffs(80, 12).addBox(-2.0F, 4.0F, -4.0F, 4.0F, 2.0F, 8.0F) // belly_pan
                .texOffs(0, 23).addBox(-1.0F, 5.5F, -3.0F, 2.0F, 1.0F, 6.0F) // belly_light
                .texOffs(0, 0).addBox(-1.5F, -2.5F, -5.0F, 3.0F, 2.0F, 12.0F, new CubeDeformation(-0.03F)) // frame
                .texOffs(16, 54).addBox(-4.5F, 3.0F, 2.0F, 2.0F, 1.0F, 1.0F) // footpeg_left
                .texOffs(37, 54).addBox(2.5F, 3.0F, 2.0F, 2.0F, 1.0F, 1.0F) // footpeg_right
                .texOffs(36, 22).addBox(-2.0F, -4.5F, 1.0F, 4.0F, 2.0F, 6.0F) // seat
                .texOffs(37, 52).addBox(-3.0F, 1.5F, 10.5F, 6.0F, 1.0F, 1.0F) // rear_axle
                , PartPose.offset(0.0F, -10.0F, 0.0F));
        PartDefinition fairingLeft = body.addOrReplaceChild("fairing_left", CubeListBuilder.create()
                .texOffs(108, 0).addBox(-1.0F, -1.0F, -1.0F, 1.0F, 5.0F, 6.0F) // fairing_left
                , PartPose.offsetAndRotation(-2.0F, -2.0F, -5.0F, 0.2443F, 0.0F, 0.0F));
        PartDefinition fairingRight = body.addOrReplaceChild("fairing_right", CubeListBuilder.create()
                .texOffs(108, 11).addBox(0.0F, -1.0F, -1.0F, 1.0F, 5.0F, 6.0F) // fairing_right
                , PartPose.offsetAndRotation(2.0F, -2.0F, -5.0F, 0.2443F, 0.0F, 0.0F));
        PartDefinition tank = body.addOrReplaceChild("tank", CubeListBuilder.create()
                .texOffs(56, 12).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 4.0F, 7.0F) // tank
                .texOffs(0, 30).addBox(-1.5F, -5.0F, -5.0F, 3.0F, 1.0F, 5.0F) // tank_top
                , PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1047F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(80, 22).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.1F)) // tail_base
                .texOffs(105, 30).addBox(-1.5F, -2.5F, 0.0F, 3.0F, 1.0F, 5.0F) // tail_seat
                .texOffs(95, 48).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 1.0F, 3.0F) // tail_tip
                .texOffs(87, 53).addBox(-1.5F, -0.75F, 5.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.1F)) // tail_light
                .texOffs(112, 42).addBox(-2.75F, -1.5F, 2.0F, 1.0F, 1.0F, 5.0F) // tail_fin_left
                .texOffs(42, 43).addBox(1.75F, -1.5F, 2.0F, 1.0F, 1.0F, 5.0F) // tail_fin_right
                , PartPose.offsetAndRotation(0.0F, -2.5F, 6.0F, 0.3491F, 0.0F, 0.0F));
        PartDefinition swingarmLeft = body.addOrReplaceChild("swingarm_left", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-0.75F, -1.0F, 0.0F, 1.0F, 2.0F, 10.0F) // swingarm_left
                , PartPose.offsetAndRotation(-2.0F, 1.5F, 3.0F, -0.0524F, 0.0F, 0.0F));
        PartDefinition swingarmRight = body.addOrReplaceChild("swingarm_right", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-0.25F, -1.0F, 0.0F, 1.0F, 2.0F, 10.0F) // swingarm_right
                , PartPose.offsetAndRotation(2.0F, 1.5F, 3.0F, -0.0524F, 0.0F, 0.0F));
        PartDefinition exhaustLeft = body.addOrReplaceChild("exhaust_left", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-0.75F, -0.5F, -3.0F, 1.0F, 1.0F, 5.0F) // exhaust_pipe_left
                .texOffs(0, 14).addBox(-1.75F, -1.0F, 2.0F, 2.0F, 2.0F, 7.0F) // exhaust_can_left
                .texOffs(37, 49).addBox(-1.75F, -1.0F, 9.0F, 2.0F, 2.0F, 1.0F) // exhaust_tip_left
                , PartPose.offsetAndRotation(-3.0F, 3.0F, 3.0F, 0.2793F, -0.0524F, 0.0F));
        PartDefinition exhaustRight = body.addOrReplaceChild("exhaust_right", CubeListBuilder.create()
                .texOffs(12, 48).addBox(-0.25F, -0.5F, -3.0F, 1.0F, 1.0F, 5.0F) // exhaust_pipe_right
                .texOffs(18, 14).addBox(-0.25F, -1.0F, 2.0F, 2.0F, 2.0F, 7.0F) // exhaust_can_right
                .texOffs(43, 49).addBox(-0.25F, -1.0F, 9.0F, 2.0F, 2.0F, 1.0F) // exhaust_tip_right
                , PartPose.offsetAndRotation(3.0F, 3.0F, 3.0F, 0.2793F, 0.0524F, 0.0F));
        PartDefinition jetLeft = exhaustLeft.addOrReplaceChild("jet_left", CubeListBuilder.create()
                .texOffs(24, 48).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F) // jet_left
                , PartPose.offset(-0.75F, 0.0F, 10.0F));
        PartDefinition jetRight = exhaustRight.addOrReplaceChild("jet_right", CubeListBuilder.create()
                .texOffs(54, 48).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F) // jet_right
                , PartPose.offset(0.75F, 0.0F, 10.0F));
        PartDefinition steering = body.addOrReplaceChild("steering", CubeListBuilder.create()
                .texOffs(95, 52).addBox(-4.0F, -2.0F, 0.0F, 8.0F, 1.0F, 1.0F) // handlebar
                .texOffs(105, 48).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.05F)) // clamp
                .texOffs(49, 54).addBox(-4.0F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)) // mirror_stalk_left
                .texOffs(73, 54).addBox(3.0F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)) // mirror_stalk_right
                .texOffs(43, 54).addBox(-5.5F, -4.0F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.15F)) // mirror_left
                .texOffs(67, 54).addBox(3.5F, -4.0F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.15F)) // mirror_right
                .texOffs(113, 52).addBox(-3.0F, 8.5F, -5.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)) // front_axle
                , PartPose.offset(0.0F, -7.0F, -6.0F));
        PartDefinition fork = steering.addOrReplaceChild("fork", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-3.0F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F) // fork_leg_left
                .texOffs(104, 0).addBox(2.0F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F) // fork_leg_right
                .texOffs(124, 0).addBox(-3.0F, 1.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.3F)) // fork_cover_left
                .texOffs(124, 6).addBox(2.0F, 1.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.3F)) // fork_cover_right
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5061F, 0.0F, 0.0F));
        PartDefinition gripLeft = steering.addOrReplaceChild("grip_left", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-2.5F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)) // grip_left
                .texOffs(77, 54).addBox(-3.75F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F)) // grip_cap_left
                , PartPose.offsetAndRotation(-4.0F, -1.5F, 0.5F, 0.0F, 0.384F, -0.1396F));
        PartDefinition gripRight = steering.addOrReplaceChild("grip_right", CubeListBuilder.create()
                .texOffs(8, 54).addBox(-0.5F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)) // grip_right
                .texOffs(81, 54).addBox(2.75F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F)) // grip_cap_right
                , PartPose.offsetAndRotation(4.0F, -1.5F, 0.5F, 0.0F, -0.384F, 0.1396F));
        PartDefinition headlight = steering.addOrReplaceChild("headlight", CubeListBuilder.create()
                .texOffs(100, 22).addBox(-2.0F, -2.5F, -3.0F, 4.0F, 4.0F, 4.0F) // cowl
                .texOffs(115, 48).addBox(-1.5F, -1.0F, -3.5F, 3.0F, 2.0F, 1.0F) // lamp
                , PartPose.offsetAndRotation(0.0F, 1.0F, -2.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition windshield = steering.addOrReplaceChild("windshield", CubeListBuilder.create()
                .texOffs(87, 48).addBox(-1.5F, -3.5F, -0.5F, 3.0F, 4.0F, 1.0F) // glass
                , PartPose.offsetAndRotation(0.0F, -1.5F, -4.0F, -0.6981F, 0.0F, 0.0F));
        PartDefinition frontWheel = steering.addOrReplaceChild("front_wheel", CubeListBuilder.create()
                .texOffs(67, 48).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F) // front_core
                , PartPose.offset(0.0F, 9.0F, -5.0F));
        PartDefinition frontTyre1 = frontWheel.addOrReplaceChild("front_tyre_1", CubeListBuilder.create()
                .texOffs(47, 31).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // front_tyre_1
                , PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition frontTyre2 = frontWheel.addOrReplaceChild("front_tyre_2", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // front_tyre_2
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));
        PartDefinition frontTyre3 = frontWheel.addOrReplaceChild("front_tyre_3", CubeListBuilder.create()
                .texOffs(14, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // front_tyre_3
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition frontTyre4 = frontWheel.addOrReplaceChild("front_tyre_4", CubeListBuilder.create()
                .texOffs(28, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // front_tyre_4
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, 0.0F));
        PartDefinition frontTyre5 = frontWheel.addOrReplaceChild("front_tyre_5", CubeListBuilder.create()
                .texOffs(61, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // front_tyre_5
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition frontTyre6 = frontWheel.addOrReplaceChild("front_tyre_6", CubeListBuilder.create()
                .texOffs(75, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // front_tyre_6
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.927F, 0.0F, 0.0F));
        PartDefinition frontTyre7 = frontWheel.addOrReplaceChild("front_tyre_7", CubeListBuilder.create()
                .texOffs(89, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // front_tyre_7
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -4.7124F, 0.0F, 0.0F));
        PartDefinition frontTyre8 = frontWheel.addOrReplaceChild("front_tyre_8", CubeListBuilder.create()
                .texOffs(103, 36).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // front_tyre_8
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -5.4978F, 0.0F, 0.0F));
        PartDefinition frontFender1 = steering.addOrReplaceChild("front_fender_1", CubeListBuilder.create()
                .texOffs(29, 30).addBox(-2.0F, -6.4F, -2.5F, 4.0F, 1.0F, 5.0F) // front_fender_1
                , PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.384F, 0.0F, 0.0F));
        PartDefinition frontFender2 = steering.addOrReplaceChild("front_fender_2", CubeListBuilder.create()
                .texOffs(69, 30).addBox(-2.0F, -6.4F, -2.5F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.05F)) // front_fender_2
                , PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, -0.4189F, 0.0F, 0.0F));
        PartDefinition frontThrust = steering.addOrReplaceChild("front_thrust", CubeListBuilder.create()
                .texOffs(16, 23).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(-0.03F)) // front_beam
                , PartPose.offset(0.0F, 13.5F, -5.0F));
        PartDefinition rearWheel = body.addOrReplaceChild("rear_wheel", CubeListBuilder.create()
                .texOffs(77, 48).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F) // rear_core
                , PartPose.offset(0.0F, 2.0F, 11.0F));
        PartDefinition rearTyre1 = rearWheel.addOrReplaceChild("rear_tyre_1", CubeListBuilder.create()
                .texOffs(42, 37).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // rear_tyre_1
                , PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rearTyre2 = rearWheel.addOrReplaceChild("rear_tyre_2", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // rear_tyre_2
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));
        PartDefinition rearTyre3 = rearWheel.addOrReplaceChild("rear_tyre_3", CubeListBuilder.create()
                .texOffs(14, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // rear_tyre_3
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition rearTyre4 = rearWheel.addOrReplaceChild("rear_tyre_4", CubeListBuilder.create()
                .texOffs(28, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // rear_tyre_4
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, 0.0F));
        PartDefinition rearTyre5 = rearWheel.addOrReplaceChild("rear_tyre_5", CubeListBuilder.create()
                .texOffs(56, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // rear_tyre_5
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition rearTyre6 = rearWheel.addOrReplaceChild("rear_tyre_6", CubeListBuilder.create()
                .texOffs(70, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // rear_tyre_6
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.927F, 0.0F, 0.0F));
        PartDefinition rearTyre7 = rearWheel.addOrReplaceChild("rear_tyre_7", CubeListBuilder.create()
                .texOffs(84, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F) // rear_tyre_7
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -4.7124F, 0.0F, 0.0F));
        PartDefinition rearTyre8 = rearWheel.addOrReplaceChild("rear_tyre_8", CubeListBuilder.create()
                .texOffs(98, 42).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.06F)) // rear_tyre_8
                , PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -5.4978F, 0.0F, 0.0F));
        PartDefinition rearFender1 = body.addOrReplaceChild("rear_fender_1", CubeListBuilder.create()
                .texOffs(87, 30).addBox(-2.0F, -6.4F, -2.5F, 4.0F, 1.0F, 5.0F) // rear_fender_1
                , PartPose.offsetAndRotation(0.0F, 2.0F, 11.0F, -0.4887F, 0.0F, 0.0F));
        PartDefinition rearThrust = body.addOrReplaceChild("rear_thrust", CubeListBuilder.create()
                .texOffs(56, 23).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(-0.03F)) // rear_beam
                , PartPose.offset(0.0F, 6.5F, 11.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /**
     * @param limbSwingAmount speed from 0 to 1: wheels spin faster and the exhaust jets get longer
     * @param netHeadYaw      steering in degrees: turns the handlebar and leans the bike
     */
    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float speed = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float steer = Mth.clamp(netHeadYaw, -30.0F, 30.0F) * Mth.DEG_TO_RAD;

        // idle float
        // Bob less with a rider aboard, so the seat doesn't rise into them.
        float bob = entity != null && entity.isVehicle() ? 0.2F : 0.6F;
        this.body.y += Mth.sin(ageInTicks * 0.08F) * bob;
        this.body.xRot += Mth.sin(ageInTicks * 0.08F + 1.2F) * 0.014F;
        this.body.zRot += steer * 0.8F;
        this.steering.yRot += steer;

        // wheels: limbSwing is the distance travelled
        this.frontWheel.xRot += ageInTicks * 0.10F + limbSwing;
        this.rearWheel.xRot += ageInTicks * 0.10F + limbSwing;

        // thrust flicker
        float flicker = Mth.sin(ageInTicks * 1.7F) * 0.14F;
        this.frontThrust.yScale = 1.0F + flicker;
        this.rearThrust.yScale = 1.0F - flicker;
        this.jetLeft.zScale = 0.6F + speed * 1.2F + flicker;
        this.jetRight.zScale = 0.6F + speed * 1.2F - flicker;
    }
}
