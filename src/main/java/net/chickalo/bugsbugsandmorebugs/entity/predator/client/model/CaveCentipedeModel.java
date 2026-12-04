package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/cave_centipede.bbmodel (73 bones, 64x64 box UV). */
public final class CaveCentipedeModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .idle("idle")
            .turn("turn")
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.GROUND, "walk", 8.0F, 12.0F)
            .gait(PredatorGait.RUN, "run", 9.0F, 12.0F)
            .gait(PredatorGait.CLIMB, "climb", 5.0F, 8.0F)
            .gait(PredatorGait.CEILING, "climb", 5.0F, 8.0F)
            .pose(PredatorPose.THREAT, "threat")
            .pose(PredatorPose.ATTACK_PREP, "attack_prep")
            .pose(PredatorPose.ATTACK, "attack")
            .pose(PredatorPose.RECOVER, "recover")
            .pose(PredatorPose.FEED, "feed")
            .variantScale(0, 0.62F)
            .hideForVariant(0, "plate0")
            .hideForVariant(0, "plate1")
            .hideForVariant(0, "plate2")
            .hideForVariant(0, "plate3")
            .hideForVariant(0, "plate4")
            .hideForVariant(0, "plate5")
            .hideForVariant(0, "plate6")
            .hideForVariant(0, "plate7")
            .hideForVariant(0, "plate8")
            .hideForVariant(0, "plate9")
            .variantScale(1, 0.85F)
            .build();

    public CaveCentipedeModel(ModelPart root) {
        super(root, CaveCentipedeAnimations.clips(), SPEC);
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("seg0", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.0650F, -0.1400F)), PartPose.offset(0.0F, -3.5F, -9.0F));
        PartDefinition p2 = p1.addOrReplaceChild("plate0", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.0650F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p3 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p4 = p3.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p6 = p5.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("seg1", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.0770F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p8 = p7.addOrReplaceChild("plate1", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.0770F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p9 = p7.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p10 = p9.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p11 = p7.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p12 = p11.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p13 = p7.addOrReplaceChild("seg2", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.0890F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p14 = p13.addOrReplaceChild("plate2", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.0890F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p15 = p13.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p16 = p15.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p17 = p13.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p18 = p17.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p19 = p13.addOrReplaceChild("seg3", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1010F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p20 = p19.addOrReplaceChild("plate3", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1010F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p21 = p19.addOrReplaceChild("leg3_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p22 = p21.addOrReplaceChild("leg3_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p23 = p19.addOrReplaceChild("leg3_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p24 = p23.addOrReplaceChild("leg3_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p25 = p19.addOrReplaceChild("seg4", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1130F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p26 = p25.addOrReplaceChild("plate4", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1130F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p27 = p25.addOrReplaceChild("leg4_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p28 = p27.addOrReplaceChild("leg4_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p29 = p25.addOrReplaceChild("leg4_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p30 = p29.addOrReplaceChild("leg4_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p31 = p25.addOrReplaceChild("seg5", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1250F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p32 = p31.addOrReplaceChild("plate5", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1250F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p33 = p31.addOrReplaceChild("leg5_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p34 = p33.addOrReplaceChild("leg5_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p35 = p31.addOrReplaceChild("leg5_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p36 = p35.addOrReplaceChild("leg5_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p37 = p31.addOrReplaceChild("seg6", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1370F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p38 = p37.addOrReplaceChild("plate6", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1370F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p39 = p37.addOrReplaceChild("leg6_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p40 = p39.addOrReplaceChild("leg6_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p41 = p37.addOrReplaceChild("leg6_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p42 = p41.addOrReplaceChild("leg6_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p43 = p37.addOrReplaceChild("seg7", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1490F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p44 = p43.addOrReplaceChild("plate7", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1490F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p45 = p43.addOrReplaceChild("leg7_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p46 = p45.addOrReplaceChild("leg7_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p47 = p43.addOrReplaceChild("leg7_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p48 = p47.addOrReplaceChild("leg7_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p49 = p43.addOrReplaceChild("seg8", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1610F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p50 = p49.addOrReplaceChild("plate8", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1610F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p51 = p49.addOrReplaceChild("leg8_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p52 = p51.addOrReplaceChild("leg8_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p53 = p49.addOrReplaceChild("leg8_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p54 = p53.addOrReplaceChild("leg8_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p55 = p49.addOrReplaceChild("seg9", CubeListBuilder.create().texOffs(22, 10).addBox(-3.5F, -1.5F, 0.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(-0.0550F, -0.1730F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p56 = p55.addOrReplaceChild("plate9", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -1.0F, -1.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(-0.0550F, -0.1730F, -0.1400F)), PartPose.offset(0.0F, -1.5F, 2.0F));
        PartDefinition p57 = p55.addOrReplaceChild("leg9_r", CubeListBuilder.create().texOffs(42, 18).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, 0.0F, -0.17453F));
        PartDefinition p58 = p57.addOrReplaceChild("leg9_r_knee", CubeListBuilder.create().texOffs(56, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition p59 = p55.addOrReplaceChild("leg9_l", CubeListBuilder.create().texOffs(42, 18).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.0F, 0.17453F));
        PartDefinition p60 = p59.addOrReplaceChild("leg9_l_knee", CubeListBuilder.create().texOffs(56, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition p61 = p55.addOrReplaceChild("ultimate_r", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 0.0F, 4.0F, 0.0F, 0.31416F, 0.0F));
        PartDefinition p62 = p55.addOrReplaceChild("ultimate_l", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.5F, 0.0F, 4.0F, 0.0F, -0.31416F, 0.0F));
        PartDefinition p63 = p55.addOrReplaceChild("telson", CubeListBuilder.create().texOffs(22, 18).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p64 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 10).addBox(-3.0F, -1.5F, -5.0F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p65 = p64.addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, -5.0F, -0.24435F, -0.38397F, 0.0F));
        PartDefinition p66 = p65.addOrReplaceChild("antenna_tip_r", CubeListBuilder.create().texOffs(38, 0).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.20944F, 0.0F, 0.0F));
        PartDefinition p67 = p64.addOrReplaceChild("forcipule_r", CubeListBuilder.create().texOffs(44, 10).addBox(-1.0F, -0.5F, -4.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 1.0F, -4.0F, 0.0F, -0.17453F, 0.0F));
        PartDefinition p68 = p67.addOrReplaceChild("fang_r", CubeListBuilder.create().texOffs(34, 18).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.61087F, 0.0F));
        PartDefinition p69 = p64.addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(20, 0).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.0F, -1.0F, -5.0F, -0.24435F, 0.38397F, 0.0F));
        PartDefinition p70 = p69.addOrReplaceChild("antenna_tip_l", CubeListBuilder.create().texOffs(38, 0).mirror().addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.20944F, 0.0F, 0.0F));
        PartDefinition p71 = p64.addOrReplaceChild("forcipule_l", CubeListBuilder.create().texOffs(44, 10).mirror().addBox(-1.0F, -0.5F, -4.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-2.5F, 1.0F, -4.0F, 0.0F, 0.17453F, 0.0F));
        PartDefinition p72 = p71.addOrReplaceChild("fang_l", CubeListBuilder.create().texOffs(34, 18).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -0.61087F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
