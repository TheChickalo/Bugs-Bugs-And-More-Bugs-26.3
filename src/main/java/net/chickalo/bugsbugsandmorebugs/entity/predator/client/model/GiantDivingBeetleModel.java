package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/giant_diving_beetle.bbmodel (22 bones, 64x64 box UV). */
public final class GiantDivingBeetleModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .idle("swim_idle")
            .turn("turn")
            .idleOnlyInWater()
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.SWIM, "swim", 5.0F, 8.0F)
            .gait(PredatorGait.ACCELERATE, "accelerate", 6.0F, 8.0F)
            .gait(PredatorGait.CRAWL, "crawl", 5.0F, 8.0F)
            .pose(PredatorPose.SURFACE, "surface")
            .pose(PredatorPose.DIVE, "dive")
            .pose(PredatorPose.ATTACK_PREP, "attack_prep")
            .pose(PredatorPose.ATTACK, "attack")
            .variantScale(0, 0.8F)
            .build();

    public GiantDivingBeetleModel(ModelPart root) {
        super(root, GiantDivingBeetleAnimations.clips(), SPEC);
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32).addBox(-4.5F, -2.0F, -6.0F, 9.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(0, 17).addBox(-4.0F, 1.0F, -1.0F, 8.0F, 2.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(42, 32).addBox(-3.0F, -1.5F, -3.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition p3 = p2.addOrReplaceChild("mandible_r", CubeListBuilder.create().texOffs(14, 46).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.0F, -3.0F, 0.0F, 0.34907F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(28, 32).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(2.5F, -1.0F, -2.5F, -0.31416F, -0.5236F, 0.0F));
        PartDefinition p5 = p2.addOrReplaceChild("mandible_l", CubeListBuilder.create().texOffs(14, 46).mirror().addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -3.0F, 0.0F, -0.34907F, 0.0F));
        PartDefinition p6 = p2.addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(28, 32).mirror().addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F)).mirror(false), PartPose.offsetAndRotation(-2.5F, -1.0F, -2.5F, -0.31416F, 0.5236F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("elytron_r", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -0.5F, 0.0F, 5.0F, 4.0F, 13.0F, new CubeDeformation(0.0F)).texOffs(14, 41).addBox(-1.5F, 0.0F, 13.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, -2.0F, -1.0F));
        PartDefinition p8 = p1.addOrReplaceChild("elytron_l", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-2.5F, -0.5F, 0.0F, 5.0F, 4.0F, 13.0F, new CubeDeformation(0.0F)).mirror(false).texOffs(14, 41).mirror().addBox(-2.5F, 0.0F, 13.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-2.5F, -2.0F, -1.0F));
        PartDefinition p9 = p1.addOrReplaceChild("air_bubble", CubeListBuilder.create().texOffs(0, 41).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, 12.0F));
        PartDefinition p10 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(20, 46).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 1.5F, -4.0F, 0.0F, 0.69813F, -0.17453F));
        PartDefinition p11 = p10.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(48, 41).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(3.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p12 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(20, 46).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 1.5F, -0.5F, 0.0F, 0.08727F, -0.17453F));
        PartDefinition p13 = p12.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(48, 41).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(3.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p14 = p1.addOrReplaceChild("hind_r", CubeListBuilder.create().texOffs(0, 46).addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 1.5F, 3.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition p15 = p14.addOrReplaceChild("paddle_r", CubeListBuilder.create().texOffs(26, 41).addBox(0.0F, -0.5F, -1.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(20, 46).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 1.5F, -4.0F, 0.0F, -0.69813F, 0.17453F));
        PartDefinition p17 = p16.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(48, 41).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p18 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(20, 46).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 1.5F, -0.5F, 0.0F, -0.08727F, 0.17453F));
        PartDefinition p19 = p18.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(48, 41).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p20 = p1.addOrReplaceChild("hind_l", CubeListBuilder.create().texOffs(0, 46).mirror().addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-4.0F, 1.5F, 3.0F, 0.0F, 0.7854F, 0.0F));
        PartDefinition p21 = p20.addOrReplaceChild("paddle_l", CubeListBuilder.create().texOffs(26, 41).mirror().addBox(-8.0F, -0.5F, -1.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, 0.5236F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
