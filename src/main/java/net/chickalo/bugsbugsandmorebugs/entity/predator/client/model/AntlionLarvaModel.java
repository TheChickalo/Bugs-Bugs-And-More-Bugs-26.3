package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/antlion_larva.bbmodel (24 bones, 64x64 box UV). */
public final class AntlionLarvaModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.GROUND, "walk", 5.0F, 8.0F)
            .gait(PredatorGait.RETREAT, "retreat", 6.0F, 8.0F)
            .pose(PredatorPose.WAIT, "buried_idle")
            .pose(PredatorPose.EMERGE, "emerge")
            .pose(PredatorPose.BURROW, "burrow")
            .pose(PredatorPose.THREAT, "threat")
            .pose(PredatorPose.ATTACK, "attack")
            .pose(PredatorPose.PUPATE, "pupate")
            .variantScale(0, 0.75F)
            .build();

    public AntlionLarvaModel(ModelPart root) {
        super(root, AntlionLarvaAnimations.clips(), SPEC);
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, -1.5F, -4.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(30, 16).addBox(-2.5F, -1.0F, -4.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition p3 = p2.addOrReplaceChild("mandible_r", CubeListBuilder.create().texOffs(16, 16).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)).texOffs(12, 23).addBox(-1.5F, -0.5F, -4.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 0.0F, -4.0F, 0.0F, -0.24435F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("mandible_tip_r", CubeListBuilder.create().texOffs(0, 23).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.95993F, 0.0F));
        PartDefinition p5 = p2.addOrReplaceChild("mandible_l", CubeListBuilder.create().texOffs(16, 16).mirror().addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false).texOffs(12, 23).mirror().addBox(0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, -4.0F, 0.0F, 0.24435F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("mandible_tip_l", CubeListBuilder.create().texOffs(0, 23).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, -0.95993F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -4.0F, 0.0F, 9.0F, 7.0F, 9.0F, new CubeDeformation(0.0F)).texOffs(36, 0).addBox(-3.5F, -5.0F, 1.0F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(48, 16).addBox(-2.5F, -2.0F, 9.0F, 5.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("bristles0_r", CubeListBuilder.create().texOffs(18, 23).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -2.0F, 2.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p9 = p7.addOrReplaceChild("bristles1_r", CubeListBuilder.create().texOffs(18, 23).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -2.0F, 5.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p10 = p7.addOrReplaceChild("bristles0_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-4.5F, -2.0F, 2.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p11 = p7.addOrReplaceChild("bristles1_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-4.5F, -2.0F, 5.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p12 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(24, 23).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 1.0F, -3.5F, 0.0F, 0.5236F, -0.17453F));
        PartDefinition p13 = p12.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(8, 23).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2618F));
        PartDefinition p14 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(24, 23).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 1.0F, -2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p15 = p14.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(8, 23).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2618F));
        PartDefinition p16 = p1.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(24, 23).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 1.0F, -0.5F, 0.0F, -0.5236F, -0.17453F));
        PartDefinition p17 = p16.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(8, 23).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2618F));
        PartDefinition p18 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(24, 23).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.0F, 1.0F, -3.5F, 0.0F, -0.5236F, 0.17453F));
        PartDefinition p19 = p18.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(8, 23).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2618F));
        PartDefinition p20 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(24, 23).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.0F, 1.0F, -2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p21 = p20.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(8, 23).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2618F));
        PartDefinition p22 = p1.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(24, 23).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.0F, 1.0F, -0.5F, 0.0F, 0.5236F, 0.17453F));
        PartDefinition p23 = p22.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(8, 23).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2618F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
