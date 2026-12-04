package net.chickalo.bugsbugsandmorebugs.entity.millipede.client;

import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedePose;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import java.util.EnumMap;

/** Generated from species/giant_millipede/blockbench/giant_millipede.bbmodel (64x32, box UV). Not yet compiled or tested in game. */
public final class GiantMillipedeModel extends EntityModel<GiantMillipedeRenderState> {
    private static final float WALK_TIME_SCALE = 3.0F, WALK_SPEED_SCALE = 8.0F;
    private final EnumMap<GiantMillipedePose, KeyframeAnimation> poses = new EnumMap<>(GiantMillipedePose.class);
    private final KeyframeAnimation walk, hurt, death;
    private final ModelPart[] joints = new ModelPart[8];
    public GiantMillipedeModel(ModelPart root) {
        super(root);
        for (GiantMillipedePose pose : GiantMillipedePose.values()) poses.put(pose, GiantMillipedeAnimations.definition(pose).bake(root));
        walk = GiantMillipedeAnimations.walk().bake(root);
        hurt = GiantMillipedeAnimations.hurt().bake(root);
        death = GiantMillipedeAnimations.death().bake(root);
        var lookup = root.createPartLookup();
        for (int i = 0; i < joints.length; i++) joints[i] = lookup.apply("ring_" + (i + 2));
    }
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("ring_1", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.10F)), PartPose.offset(0.0F, -4.0F, -10.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 14).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_left", CubeListBuilder.create().texOffs(42, 14).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -1.0F, -3.0F, -0.2618F, 0.5236F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("antenna_right", CubeListBuilder.create().texOffs(50, 14).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -1.0F, -3.0F, -0.2618F, -0.5236F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("ring_2", CubeListBuilder.create().texOffs(16, 0).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.02F, 0.02F, -0.1F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p6 = p5.addOrReplaceChild("ring_3", CubeListBuilder.create().texOffs(32, 0).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.10F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p7 = p6.addOrReplaceChild("ring_4", CubeListBuilder.create().texOffs(48, 0).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.02F, 0.02F, -0.1F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p8 = p7.addOrReplaceChild("ring_5", CubeListBuilder.create().texOffs(0, 7).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.10F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p9 = p8.addOrReplaceChild("ring_6", CubeListBuilder.create().texOffs(16, 7).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.02F, 0.02F, -0.1F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p10 = p9.addOrReplaceChild("ring_7", CubeListBuilder.create().texOffs(32, 7).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.10F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p11 = p10.addOrReplaceChild("ring_8", CubeListBuilder.create().texOffs(48, 7).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.02F, 0.02F, -0.1F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p12 = p11.addOrReplaceChild("ring_9", CubeListBuilder.create().texOffs(0, 14).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.10F)), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition p13 = p12.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(30, 14).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.02F)), PartPose.offset(0.0F, 0.5F, 3.0F));
        PartDefinition p14 = p12.addOrReplaceChild("legs_9_left", CubeListBuilder.create().texOffs(42, 18).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(50, 18).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p15 = p12.addOrReplaceChild("legs_9_right", CubeListBuilder.create().texOffs(30, 19).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(16, 20).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p16 = p11.addOrReplaceChild("legs_8_left", CubeListBuilder.create().texOffs(38, 20).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(46, 20).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p17 = p11.addOrReplaceChild("legs_8_right", CubeListBuilder.create().texOffs(54, 20).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 21).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p18 = p10.addOrReplaceChild("legs_7_left", CubeListBuilder.create().texOffs(8, 21).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 21).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p19 = p10.addOrReplaceChild("legs_7_right", CubeListBuilder.create().texOffs(16, 22).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(32, 22).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p20 = p10.addOrReplaceChild("gland_7_left", CubeListBuilder.create().texOffs(58, 14).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, -0.5F, 1.5F));
        PartDefinition p21 = p10.addOrReplaceChild("gland_7_right", CubeListBuilder.create().texOffs(58, 16).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -0.5F, 1.5F));
        PartDefinition p22 = p9.addOrReplaceChild("legs_6_left", CubeListBuilder.create().texOffs(40, 22).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(48, 22).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p23 = p9.addOrReplaceChild("legs_6_right", CubeListBuilder.create().texOffs(56, 22).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 23).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p24 = p8.addOrReplaceChild("legs_5_left", CubeListBuilder.create().texOffs(8, 23).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 23).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p25 = p8.addOrReplaceChild("legs_5_right", CubeListBuilder.create().texOffs(16, 24).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(32, 24).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p26 = p8.addOrReplaceChild("gland_5_left", CubeListBuilder.create().texOffs(58, 18).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, -0.5F, 1.5F));
        PartDefinition p27 = p8.addOrReplaceChild("gland_5_right", CubeListBuilder.create().texOffs(40, 28).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -0.5F, 1.5F));
        PartDefinition p28 = p7.addOrReplaceChild("legs_4_left", CubeListBuilder.create().texOffs(40, 24).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(48, 24).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p29 = p7.addOrReplaceChild("legs_4_right", CubeListBuilder.create().texOffs(56, 24).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 25).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p30 = p6.addOrReplaceChild("legs_3_left", CubeListBuilder.create().texOffs(8, 25).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 25).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p31 = p6.addOrReplaceChild("legs_3_right", CubeListBuilder.create().texOffs(16, 26).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(32, 26).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p32 = p6.addOrReplaceChild("gland_3_left", CubeListBuilder.create().texOffs(44, 28).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, -0.5F, 1.5F));
        PartDefinition p33 = p6.addOrReplaceChild("gland_3_right", CubeListBuilder.create().texOffs(48, 28).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -0.5F, 1.5F));
        PartDefinition p34 = p5.addOrReplaceChild("legs_2_left", CubeListBuilder.create().texOffs(40, 26).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(48, 26).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p35 = p5.addOrReplaceChild("legs_2_right", CubeListBuilder.create().texOffs(56, 26).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 27).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p36 = p1.addOrReplaceChild("legs_1_left", CubeListBuilder.create().texOffs(8, 27).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 27).addBox(-3.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-1.5F, 1.5F, 1.5F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p37 = p1.addOrReplaceChild("legs_1_right", CubeListBuilder.create().texOffs(16, 28).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(32, 28).addBox(0.0F, -0.5F, 0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(1.5F, 1.5F, 1.5F, 0.0F, 0.0F, 1.0472F));
        return LayerDefinition.create(mesh, 64, 32);
    }
    @Override public void setupAnim(GiantMillipedeRenderState state) {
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
        // Preserve the original carapace; limit extreme joint overlap.
        for (ModelPart joint : joints) {
            joint.yRot = Math.max(-0.38F, Math.min(0.38F, joint.yRot));
            joint.xRot = Math.max(-0.10F, Math.min(0.10F, joint.xRot));
            joint.zRot = Math.max(-0.10F, Math.min(0.10F, joint.zRot));
        }
    }
}
