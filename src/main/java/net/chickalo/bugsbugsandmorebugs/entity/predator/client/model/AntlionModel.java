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

    private final ModelPart foreR, foreL, hindR, hindL;
    public AntlionModel(ModelPart root) {
        super(root, AntlionAnimations.clips(), SPEC);
        var lookup = root.createPartLookup();
        foreR = lookup.apply("forewing_r"); foreL = lookup.apply("forewing_l");
        hindR = lookup.apply("hindwing_r"); hindL = lookup.apply("hindwing_l");
    }
    @Override public void setupAnim(net.chickalo.bugsbugsandmorebugs.entity.predator.client.PredatorRenderState state) {
        super.setupAnim(state);
        if (state.deathTime <= 0.0F && state.gait != PredatorGait.FLY
                && state.pose != PredatorPose.TAKEOFF && state.pose != PredatorPose.LAND) {
            // Never add multiple folded-wing rotations. Keep the two pairs in separate layers.
            float adjust = state.pose == PredatorPose.WING_ADJUST ? (float)Math.sin(state.ageInTicks * 0.2F) * 0.025F : 0.0F;
            fold(foreR, -1.26F + adjust); fold(foreL, 1.26F - adjust);
            fold(hindR, -1.42F); fold(hindL, 1.42F);
        }
    }
    private static void fold(ModelPart wing, float yaw) {
        wing.resetPose();
        wing.xRot = 0.0F; wing.yRot = yaw; wing.zRot = 0.0F;
    }

    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(38, 0).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.02F)).texOffs(14, 10).addBox(1.5F, -1.0F, -2.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(14, 10).mirror().addBox(-2.5F, -1.0F, -2.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -0.5F, -4.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(52, 0).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F)), PartPose.offsetAndRotation(0.5F, -1.5F, -2.0F, -0.48869F, -0.31416F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("antenna_club_r", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p5 = p2.addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(52, 0).mirror().addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.25F)).mirror(false), PartPose.offsetAndRotation(-0.5F, -1.5F, -2.0F, -0.48869F, 0.31416F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("antenna_club_l", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p7 = p1.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.5F, 0.0F, -0.06981F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("abdomen_tip", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offset(0.0F, 0.0F, 8.0F));
        PartDefinition p9 = p1.addOrReplaceChild("forewing_r", CubeListBuilder.create().texOffs(20, 10).addBox(0.0F, 0.0F, -1.5F, 14.0F, 0.0F, 3.0F, new CubeDeformation(0.0350F, 0.0450F, 0.0350F)), PartPose.offset(1.65F, -2.85F, -3.0F));
        PartDefinition p10 = p1.addOrReplaceChild("hindwing_r", CubeListBuilder.create().texOffs(0, 15).addBox(0.0F, 0.0F, -1.5F, 13.0F, 0.0F, 3.0F, new CubeDeformation(0.0350F, 0.0450F, 0.0350F)), PartPose.offset(1.65F, -2.3F, 0.0F));
        PartDefinition p11 = p1.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.0F, -3.5F, 0.0F, 0.43633F, -0.34907F));
        PartDefinition p12 = p11.addOrReplaceChild("leg0_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p13 = p1.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.0F, -2.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p14 = p13.addOrReplaceChild("leg1_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p15 = p1.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(32, 15).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.0F, -0.5F, 0.0F, -0.43633F, -0.34907F));
        PartDefinition p16 = p15.addOrReplaceChild("leg2_r_knee", CubeListBuilder.create().texOffs(10, 10).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)), PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.34907F));
        PartDefinition p17 = p1.addOrReplaceChild("forewing_l", CubeListBuilder.create().texOffs(20, 10).mirror().addBox(-14.0F, 0.0F, -1.5F, 14.0F, 0.0F, 3.0F, new CubeDeformation(0.0350F, 0.0450F, 0.0350F)).mirror(false), PartPose.offset(-1.65F, -2.85F, -3.0F));
        PartDefinition p18 = p1.addOrReplaceChild("hindwing_l", CubeListBuilder.create().texOffs(0, 15).mirror().addBox(-13.0F, 0.0F, -1.5F, 13.0F, 0.0F, 3.0F, new CubeDeformation(0.0350F, 0.0450F, 0.0350F)).mirror(false), PartPose.offset(-1.65F, -2.3F, 0.0F));
        PartDefinition p19 = p1.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -3.5F, 0.0F, -0.43633F, 0.34907F));
        PartDefinition p20 = p19.addOrReplaceChild("leg0_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p21 = p1.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -2.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p22 = p21.addOrReplaceChild("leg1_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        PartDefinition p23 = p1.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(32, 15).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, -0.5F, 0.0F, 0.43633F, 0.34907F));
        PartDefinition p24 = p23.addOrReplaceChild("leg2_l_knee", CubeListBuilder.create().texOffs(10, 10).mirror().addBox(-0.5F, -0.5F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.0900F, 0.0250F, -0.0900F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.34907F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
