package net.chickalo.bugsbugsandmorebugs.entity.predator.client.model;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** GENERATED from design/predators/antlion.bbmodel (25 bones, 64x64 box UV). */
public final class AntlionModel extends PredatorModel {
    public static final PredatorModel.Spec SPEC =
        PredatorModel.Spec.builder()
            .idle("rest")
            .noIdleWhile(PredatorGait.FLY)
            .hurt("hurt")
            .death("death")
            .gait(PredatorGait.FLY, "fly", 0.0F, 0.0F)
            .pose(PredatorPose.TAKEOFF, "takeoff")
            .pose(PredatorPose.LAND, "land")
            .pose(PredatorPose.WING_ADJUST, "wing_adjust")
            .variantScale(0, 0.8F)
            .build();

    public AntlionModel(ModelPart root) {
        super(root, AntlionAnimations.clips(), SPEC);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(38, 0).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(14, 10).addBox(1.5F, -1.0F, -2.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(14, 10).mirror().addBox(-2.5F, -1.0F, -2.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -0.5F, -4.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(52, 0).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F)), PartPose.offsetAndRotation(0.5F, -1.5F, -2.0F, -0.48869F, -0.31416F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("antenna_club_r", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p5 = p2.addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(52, 0).mirror().addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F)).mirror(false), PartPose.offsetAndRotation(-0.5F, -1.5F, -2.0F, -0.48869F, 0.31416F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("antenna_club_l", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p7 = p1.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.5F, 0.0F, -0.06981F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("abdomen_tip", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 8.0F));
        PartDefinition p9 = p1.addOrReplaceChild("forewing_r", CubeListBuilder.create().texOffs(20, 10).addBox(0.0F, 0.0F, -1.0F, 14.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -2.0F, -3.0F));
        PartDefinition p10 = p1.addOrReplaceChild("hindwing_r", CubeListBuilder.create().texOffs(0, 15).addBox(0.0F, 0.0F, -0.5F, 13.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -2.0F, -1.0F));
        PartDefinition p11 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.0F, -3.5F, 0.0F, 0.43633F, -0.34907F));
        PartDefinition p12 = p11.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p13 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.0F, -2.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p14 = p13.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p15 = p1.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.0F, -0.5F, 0.0F, -0.43633F, -0.34907F));
        PartDefinition p16 = p15.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p17 = p1.addOrReplaceChild("forewing_l", CubeListBuilder.create().texOffs(20, 10).mirror().addBox(-14.0F, 0.0F, -1.0F, 14.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-1.5F, -2.0F, -3.0F));
        PartDefinition p18 = p1.addOrReplaceChild("hindwing_l", CubeListBuilder.create().texOffs(0, 15).mirror().addBox(-13.0F, 0.0F, -0.5F, 13.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-1.5F, -2.0F, -1.0F));
        PartDefinition p19 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -3.5F, 0.0F, -0.43633F, 0.34907F));
        PartDefinition p20 = p19.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p21 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -2.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p22 = p21.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p23 = p1.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -0.5F, 0.0F, 0.43633F, 0.34907F));
        PartDefinition p24 = p23.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
