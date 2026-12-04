package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/burrow_spider.bbmodel (28 bones, 64x64 box UV). */
public final class BurrowSpiderModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .idle("idle")
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.GROUND, "walk", 5.0F, 8.0F)
            .gait(PredatorGait.RETREAT, "retreat", 6.0F, 8.0F)
            .gait(PredatorGait.CLIMB, "walk", 5.0F, 8.0F)
            .pose(PredatorPose.BURROW, "burrow")
            .pose(PredatorPose.WAIT, "wait")
            .pose(PredatorPose.EMERGE, "emerge")
            .pose(PredatorPose.THREAT, "threat")
            .pose(PredatorPose.ATTACK_PREP, "attack_prep")
            .pose(PredatorPose.ATTACK, "attack")
            .pose(PredatorPose.SILK, "silk")
            .variantScale(0, 0.7F)
            .variantScale(1, 0.7F)
            .build();

    public BurrowSpiderModel(ModelPart root) {
        super(root, BurrowSpiderAnimations.clips(), SPEC);
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 17).addBox(-4.0F, -2.0F, -6.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(40, 36).addBox(-1.5F, -3.0F, -5.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -4.0F, 0.0F, 9.0F, 7.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.10472F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("spinnerets", CubeListBuilder.create().texOffs(50, 36).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.5F, 10.0F));
        PartDefinition p4 = p1.addOrReplaceChild("chelicera_r", CubeListBuilder.create().texOffs(0, 29).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -1.0F, -6.0F, -0.13963F, 0.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("fang_r", CubeListBuilder.create().texOffs(58, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 3.5F, -2.5F, 0.69813F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("palp_r", CubeListBuilder.create().texOffs(10, 29).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 1.0F, -6.0F, 0.43633F, -0.17453F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("palp_tip_r", CubeListBuilder.create().texOffs(32, 36).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 2.0F, -4.0F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(40, 29).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(4.0F, 0.0F, -4.5F, 0.0F, 0.73304F, -0.34907F));
        PartDefinition p9 = p8.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(40, 17).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p10 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(0, 36).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(4.0F, 0.0F, -2.0F, 0.0F, 0.24435F, -0.34907F));
        PartDefinition p11 = p10.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(48, 17).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p12 = p1.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(16, 36).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.02F)), PartPose.offsetAndRotation(4.0F, 0.0F, 0.5F, 0.0F, -0.27925F, -0.34907F));
        PartDefinition p13 = p12.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(56, 17).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p14 = p1.addOrReplaceChild("leg3_r", CubeListBuilder.create().texOffs(20, 29).addBox(0.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(4.0F, 0.0F, 2.0F, 0.0F, -0.73304F, -0.34907F));
        PartDefinition p15 = p14.addOrReplaceChild("leg3_r_knee", CubeListBuilder.create().texOffs(32, 17).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(7.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p16 = p1.addOrReplaceChild("chelicera_l", CubeListBuilder.create().texOffs(0, 29).mirror().addBox(-1.0F, 0.0F, -3.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, -1.0F, -6.0F, -0.13963F, 0.0F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("fang_l", CubeListBuilder.create().texOffs(58, 36).mirror().addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 3.5F, -2.5F, 0.69813F, 0.0F, 0.0F));
        PartDefinition p18 = p1.addOrReplaceChild("palp_l", CubeListBuilder.create().texOffs(10, 29).mirror().addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.0F, 1.0F, -6.0F, 0.43633F, 0.17453F, 0.0F));
        PartDefinition p19 = p18.addOrReplaceChild("palp_tip_l", CubeListBuilder.create().texOffs(32, 36).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 2.0F, -4.0F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p20 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(40, 29).mirror().addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 0.0F, -4.5F, 0.0F, -0.73304F, 0.34907F));
        PartDefinition p21 = p20.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(40, 17).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p22 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 0.0F, -2.0F, 0.0F, -0.24435F, 0.34907F));
        PartDefinition p23 = p22.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(48, 17).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p24 = p1.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(16, 36).mirror().addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.02F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 0.0F, 0.5F, 0.0F, 0.27925F, 0.34907F));
        PartDefinition p25 = p24.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(56, 17).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p26 = p1.addOrReplaceChild("leg3_l", CubeListBuilder.create().texOffs(20, 29).mirror().addBox(-8.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 0.0F, 2.0F, 0.0F, 0.73304F, 0.34907F));
        PartDefinition p27 = p26.addOrReplaceChild("leg3_l_knee", CubeListBuilder.create().texOffs(32, 17).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-7.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
