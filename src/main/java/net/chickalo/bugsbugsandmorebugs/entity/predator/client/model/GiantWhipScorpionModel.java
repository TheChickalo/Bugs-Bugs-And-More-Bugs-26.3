package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/giant_whip_scorpion.bbmodel (29 bones, 64x64 box UV). */
public final class GiantWhipScorpionModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .idle("idle")
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.GROUND, "walk", 4.0F, 8.0F)
            .gait(PredatorGait.SIDEWAYS, "sideways", 5.0F, 8.0F)
            .gait(PredatorGait.CLIMB, "climb", 4.0F, 8.0F)
            .gait(PredatorGait.CEILING, "ceiling", 3.5F, 8.0F)
            .pose(PredatorPose.PROBE, "probe")
            .pose(PredatorPose.WARNING, "warning")
            .pose(PredatorPose.ATTACK_PREP, "attack_prep")
            .pose(PredatorPose.ATTACK, "attack")
            .pose(PredatorPose.RECOVER, "recover")
            .variantScale(0, 0.75F)
            .variantScale(1, 0.75F)
            .build();

    public GiantWhipScorpionModel(ModelPart root) {
        super(root, GiantWhipScorpionAnimations.clips(), SPEC);
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -1.0F, -6.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(0, 32).addBox(-6.0F, -0.5F, -5.0F, 12.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)).texOffs(0, 39).addBox(-1.0F, -2.0F, -5.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("opisthosoma", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -0.5F, 0.0F, 8.0F, 2.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p3 = p1.addOrReplaceChild("palp_r", CubeListBuilder.create().texOffs(36, 13).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 0.0F, -6.0F, 0.0F, -0.48869F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("palp_tibia_r", CubeListBuilder.create().texOffs(0, 23).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).texOffs(40, 32).addBox(-1.5F, -0.5F, -6.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 2.61799F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("palp_claw_r", CubeListBuilder.create().texOffs(56, 32).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.69813F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("whip0_r", CubeListBuilder.create().texOffs(18, 23).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(5.0F, 0.0F, -4.0F, 0.10472F, -0.66323F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("whip1_r", CubeListBuilder.create().texOffs(18, 23).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.10472F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("whip2_r", CubeListBuilder.create().texOffs(18, 23).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.25F)), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.10472F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("whip3_r", CubeListBuilder.create().texOffs(18, 23).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F)), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.10472F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(8, 39).addBox(0.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 0.0F, -3.0F, 0.0F, 0.43633F, -0.27925F));
        PartDefinition p11 = p10.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(36, 32).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(7.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.55851F));
        PartDefinition p12 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(8, 39).addBox(0.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 0.0F, -0.5F, 0.0F, -0.13963F, -0.27925F));
        PartDefinition p13 = p12.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(36, 32).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(7.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.55851F));
        PartDefinition p14 = p1.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(8, 39).addBox(0.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 0.0F, 2.0F, 0.0F, -0.66323F, -0.27925F));
        PartDefinition p15 = p14.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(36, 32).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(7.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.55851F));
        PartDefinition p16 = p1.addOrReplaceChild("palp_l", CubeListBuilder.create().texOffs(36, 13).mirror().addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.5F, 0.0F, -6.0F, 0.0F, 0.48869F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("palp_tibia_l", CubeListBuilder.create().texOffs(0, 23).mirror().addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false).texOffs(40, 32).mirror().addBox(-1.5F, -0.5F, -6.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, -2.61799F, 0.0F));
        PartDefinition p18 = p17.addOrReplaceChild("palp_claw_l", CubeListBuilder.create().texOffs(56, 32).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, -0.69813F, 0.0F));
        PartDefinition p19 = p1.addOrReplaceChild("whip0_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.15F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, -4.0F, 0.10472F, 0.66323F, 0.0F));
        PartDefinition p20 = p19.addOrReplaceChild("whip1_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.2F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, -0.10472F, 0.0F));
        PartDefinition p21 = p20.addOrReplaceChild("whip2_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.25F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, -0.10472F, 0.0F));
        PartDefinition p22 = p21.addOrReplaceChild("whip3_l", CubeListBuilder.create().texOffs(18, 23).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, -0.10472F, 0.0F));
        PartDefinition p23 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(8, 39).mirror().addBox(-8.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, -3.0F, 0.0F, -0.43633F, 0.27925F));
        PartDefinition p24 = p23.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(36, 32).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-7.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55851F));
        PartDefinition p25 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(8, 39).mirror().addBox(-8.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, -0.5F, 0.0F, 0.13963F, 0.27925F));
        PartDefinition p26 = p25.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(36, 32).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-7.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55851F));
        PartDefinition p27 = p1.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(8, 39).mirror().addBox(-8.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-5.0F, 0.0F, 2.0F, 0.0F, 0.66323F, 0.27925F));
        PartDefinition p28 = p27.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(36, 32).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-7.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55851F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
