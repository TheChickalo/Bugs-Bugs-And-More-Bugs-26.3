package net.chickalo.bugsbugsandmorebugs.entity.caveisopod.client;

import net.chickalo.bugsbugsandmorebugs.entity.caveisopod.CaveIsopodPose;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import java.util.EnumMap;

/** Generated from species/cave_isopod/blockbench/cave_isopod.bbmodel (64x32, box UV). Not yet compiled or tested in game. */
public final class CaveIsopodModel extends EntityModel<CaveIsopodRenderState> {
    private static final float WALK_TIME_SCALE = 6.0F, WALK_SPEED_SCALE = 12.0F;
    private final EnumMap<CaveIsopodPose, KeyframeAnimation> poses = new EnumMap<>(CaveIsopodPose.class);
    private final KeyframeAnimation walk, hurt, death;
    public CaveIsopodModel(ModelPart root) {
        super(root);
        for (CaveIsopodPose pose : CaveIsopodPose.values()) poses.put(pose, CaveIsopodAnimations.definition(pose).bake(root));
        walk = CaveIsopodAnimations.walk().bake(root);
        hurt = CaveIsopodAnimations.hurt().bake(root);
        death = CaveIsopodAnimations.death().bake(root);
    }
    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("segment_4", CubeListBuilder.create().texOffs(18, 0).addBox(-5.5F, -2.5F, -2.0F, 11.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.1130F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 1.0F));
        PartDefinition p3 = p2.addOrReplaceChild("leg_4_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, 0.5F, -1.0F, 0.0F, -0.03491F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("leg_4_left_upper", CubeListBuilder.create().texOffs(12, 6).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p5 = p4.addOrReplaceChild("leg_4_left_lower", CubeListBuilder.create().texOffs(12, 8).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p6 = p2.addOrReplaceChild("leg_4_right", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, 0.5F, -1.0F, 0.0F, 0.03491F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("leg_4_right_upper", CubeListBuilder.create().texOffs(58, 10).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p8 = p7.addOrReplaceChild("leg_4_right_lower", CubeListBuilder.create().texOffs(58, 12).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p9 = p2.addOrReplaceChild("segment_3", CubeListBuilder.create().texOffs(0, 10).addBox(-5.0F, -2.5F, -2.0F, 10.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.1010F, -0.1400F)), PartPose.offset(0.0F, 0.0F, -2.0F));
        PartDefinition p10 = p9.addOrReplaceChild("leg_3_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0F, 0.5F, -1.0F, 0.0F, 0.03491F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("leg_3_left_upper", CubeListBuilder.create().texOffs(40, 20).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_3_left_lower", CubeListBuilder.create().texOffs(46, 20).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p13 = p9.addOrReplaceChild("leg_3_right", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0F, 0.5F, -1.0F, 0.0F, -0.03491F, 0.0F));
        PartDefinition p14 = p13.addOrReplaceChild("leg_3_right_upper", CubeListBuilder.create().texOffs(52, 20).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p15 = p14.addOrReplaceChild("leg_3_right_lower", CubeListBuilder.create().texOffs(58, 20).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p16 = p9.addOrReplaceChild("segment_2", CubeListBuilder.create().texOffs(24, 10).addBox(-5.0F, -2.5F, -2.0F, 10.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.0890F, -0.1400F)), PartPose.offset(0.0F, 0.0F, -2.0F));
        PartDefinition p17 = p16.addOrReplaceChild("leg_2_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0F, 0.5F, -1.0F, 0.0F, 0.10472F, 0.0F));
        PartDefinition p18 = p17.addOrReplaceChild("leg_2_left_upper", CubeListBuilder.create().texOffs(30, 22).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p19 = p18.addOrReplaceChild("leg_2_left_lower", CubeListBuilder.create().texOffs(36, 22).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p20 = p16.addOrReplaceChild("leg_2_right", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0F, 0.5F, -1.0F, 0.0F, -0.10472F, 0.0F));
        PartDefinition p21 = p20.addOrReplaceChild("leg_2_right_upper", CubeListBuilder.create().texOffs(42, 22).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p22 = p21.addOrReplaceChild("leg_2_right_lower", CubeListBuilder.create().texOffs(48, 22).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p23 = p16.addOrReplaceChild("segment_1", CubeListBuilder.create().texOffs(44, 0).addBox(-4.0F, -2.5F, -2.0F, 8.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.0770F, -0.1400F)), PartPose.offset(0.0F, 0.0F, -2.0F));
        PartDefinition p24 = p23.addOrReplaceChild("leg_1_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.0F, 0.5F, -1.0F, 0.0F, 0.17453F, 0.0F));
        PartDefinition p25 = p24.addOrReplaceChild("leg_1_left_upper", CubeListBuilder.create().texOffs(54, 22).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p26 = p25.addOrReplaceChild("leg_1_left_lower", CubeListBuilder.create().texOffs(30, 24).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p27 = p23.addOrReplaceChild("leg_1_right", CubeListBuilder.create(), PartPose.offsetAndRotation(3.0F, 0.5F, -1.0F, 0.0F, -0.17453F, 0.0F));
        PartDefinition p28 = p27.addOrReplaceChild("leg_1_right_upper", CubeListBuilder.create().texOffs(36, 24).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p29 = p28.addOrReplaceChild("leg_1_right_lower", CubeListBuilder.create().texOffs(42, 24).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p30 = p23.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(30, 20).addBox(-2.0F, -1.0F, -3.6F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, -2.0F));
        PartDefinition p31 = p30.addOrReplaceChild("antennule_left", CubeListBuilder.create().texOffs(0, 6).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -1.0F, -3.0F, -0.17453F, 0.5236F, 0.0F));
        PartDefinition p32 = p30.addOrReplaceChild("antennule_right", CubeListBuilder.create().texOffs(6, 6).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -1.0F, -3.0F, -0.17453F, -0.5236F, 0.0F));
        PartDefinition p33 = p30.addOrReplaceChild("antenna_left", CubeListBuilder.create().texOffs(48, 10).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, -0.5F, -2.5F, 0.0F, 0.87266F, 0.0F));
        PartDefinition p34 = p30.addOrReplaceChild("antenna_right", CubeListBuilder.create().texOffs(0, 20).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -0.5F, -2.5F, 0.0F, -0.87266F, 0.0F));
        PartDefinition p35 = p2.addOrReplaceChild("segment_5", CubeListBuilder.create().texOffs(18, 5).addBox(-5.5F, -2.5F, 0.0F, 11.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.1250F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p36 = p35.addOrReplaceChild("leg_5_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, 0.5F, 1.0F, 0.0F, -0.10472F, 0.0F));
        PartDefinition p37 = p36.addOrReplaceChild("leg_5_left_upper", CubeListBuilder.create().texOffs(48, 24).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p38 = p37.addOrReplaceChild("leg_5_left_lower", CubeListBuilder.create().texOffs(54, 24).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p39 = p35.addOrReplaceChild("leg_5_right", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, 0.5F, 1.0F, 0.0F, 0.10472F, 0.0F));
        PartDefinition p40 = p39.addOrReplaceChild("leg_5_right_upper", CubeListBuilder.create().texOffs(0, 25).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p41 = p40.addOrReplaceChild("leg_5_right_lower", CubeListBuilder.create().texOffs(6, 25).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p42 = p35.addOrReplaceChild("segment_6", CubeListBuilder.create().texOffs(0, 15).addBox(-5.0F, -2.5F, 0.0F, 10.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.1370F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p43 = p42.addOrReplaceChild("leg_6_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0F, 0.5F, 1.0F, 0.0F, -0.17453F, 0.0F));
        PartDefinition p44 = p43.addOrReplaceChild("leg_6_left_upper", CubeListBuilder.create().texOffs(12, 25).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p45 = p44.addOrReplaceChild("leg_6_left_lower", CubeListBuilder.create().texOffs(18, 25).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p46 = p42.addOrReplaceChild("leg_6_right", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0F, 0.5F, 1.0F, 0.0F, 0.17453F, 0.0F));
        PartDefinition p47 = p46.addOrReplaceChild("leg_6_right_upper", CubeListBuilder.create().texOffs(24, 25).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p48 = p47.addOrReplaceChild("leg_6_right_lower", CubeListBuilder.create().texOffs(30, 26).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p49 = p42.addOrReplaceChild("segment_7", CubeListBuilder.create().texOffs(24, 15).addBox(-4.5F, -2.5F, 0.0F, 9.0F, 3.0F, 2.0F, new CubeDeformation(-0.0550F, -0.1490F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p50 = p49.addOrReplaceChild("leg_7_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.5F, 0.5F, 1.0F, 0.0F, -0.24435F, 0.0F));
        PartDefinition p51 = p50.addOrReplaceChild("leg_7_left_upper", CubeListBuilder.create().texOffs(36, 26).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.43633F));
        PartDefinition p52 = p51.addOrReplaceChild("leg_7_left_lower", CubeListBuilder.create().texOffs(42, 26).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95993F));
        PartDefinition p53 = p49.addOrReplaceChild("leg_7_right", CubeListBuilder.create(), PartPose.offsetAndRotation(3.5F, 0.5F, 1.0F, 0.0F, 0.24435F, 0.0F));
        PartDefinition p54 = p53.addOrReplaceChild("leg_7_right_upper", CubeListBuilder.create().texOffs(48, 26).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.43633F));
        PartDefinition p55 = p54.addOrReplaceChild("leg_7_right_lower", CubeListBuilder.create().texOffs(54, 26).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95993F));
        PartDefinition p56 = p49.addOrReplaceChild("pleon", CubeListBuilder.create().texOffs(44, 5).addBox(-4.0F, -2.5F, 0.0F, 8.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, 2.0F));
        PartDefinition p57 = p56.addOrReplaceChild("telson", CubeListBuilder.create().texOffs(46, 15).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p58 = p57.addOrReplaceChild("uropod_left", CubeListBuilder.create().texOffs(10, 20).addBox(-1.0F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -0.5F, 1.5F, 0.0F, -0.34907F, 0.0F));
        PartDefinition p59 = p57.addOrReplaceChild("uropod_right", CubeListBuilder.create().texOffs(20, 20).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -0.5F, 1.5F, 0.0F, 0.34907F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }
    @Override public void setupAnim(CaveIsopodRenderState state) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean dying = state.deathTime > 0.0F;
        if (!dying) {
            if (state.pose.locomotion) walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, WALK_TIME_SCALE, WALK_SPEED_SCALE);
            poses.get(state.pose).apply(state.animation, state.ageInTicks, 1.0F);
            hurt.apply(state.hurtState, state.ageInTicks, 1.0F);
        } else {
            // Same weighted absolute-time sampling as AphidModel.applyAt.
            death.applyWalk(state.deathTime, 1.0F, 1.0F, 1.0F);
        }
    }
}
