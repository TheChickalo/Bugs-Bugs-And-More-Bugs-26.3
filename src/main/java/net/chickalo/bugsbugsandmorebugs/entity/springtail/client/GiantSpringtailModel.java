package net.chickalo.bugsbugsandmorebugs.entity.springtail.client;

import net.chickalo.bugsbugsandmorebugs.entity.springtail.GiantSpringtailPose;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import java.util.EnumMap;

/** Generated from species/giant_springtail/blockbench/giant_springtail.bbmodel (64x32, box UV). Not yet compiled or tested in game. */
public final class GiantSpringtailModel extends EntityModel<GiantSpringtailRenderState> {
    private static final float WALK_TIME_SCALE = 8.0F, WALK_SPEED_SCALE = 10.0F;
    private final EnumMap<GiantSpringtailPose, KeyframeAnimation> poses = new EnumMap<>(GiantSpringtailPose.class);
    private final KeyframeAnimation hurt, death;
    private final ModelPart[] hips = new ModelPart[6], upper = new ModelPart[6], lower = new ModelPart[6];
    public GiantSpringtailModel(ModelPart root) {
        super(root);
        for (GiantSpringtailPose pose : GiantSpringtailPose.values()) poses.put(pose, GiantSpringtailAnimations.definition(pose).bake(root));
        var lookup = root.createPartLookup();
        String[] pairs = {"front", "middle", "rear"};
        for (int i = 0; i < 6; i++) {
            String name = "leg_" + pairs[i / 2] + (i % 2 == 0 ? "_right" : "_left");
            hips[i] = lookup.apply(name);
            upper[i] = lookup.apply(name + "_upper");
            lower[i] = lookup.apply(name + "_lower");
        }
        hurt = GiantSpringtailAnimations.hurt().bake(root);
        death = GiantSpringtailAnimations.death().bake(root);
    }
    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 9).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(56, 0).addBox(-1.0F, 0.5F, -4.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -0.5F, -3.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_left", CubeListBuilder.create().texOffs(30, 9).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -1.5F, -3.5F, -0.61087F, 0.43633F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("antenna_left_tip", CubeListBuilder.create().texOffs(30, 14).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.34907F, 0.08727F, 0.0F));
        PartDefinition p5 = p2.addOrReplaceChild("antenna_right", CubeListBuilder.create().texOffs(16, 15).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -1.5F, -3.5F, -0.61087F, -0.43633F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("antenna_right_tip", CubeListBuilder.create().texOffs(0, 16).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.0900F, -0.0900F, 0.0250F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.34907F, -0.08727F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(20, 0).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p8 = p7.addOrReplaceChild("abdomen_tip", CubeListBuilder.create().texOffs(16, 9).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0250F, -0.0900F, -0.0900F)), PartPose.offsetAndRotation(0.0F, 0.5F, 5.0F, 0.10472F, 0.0F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("furcula", CubeListBuilder.create().texOffs(40, 0).addBox(-1.5F, 0.0F, -7.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(40, 8).addBox(0.5F, 0.0F, -7.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 2.5F, -0.20944F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("leg_front_right", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 1.5F, -2.0F, 0.0F, 0.65F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("leg_front_right_upper", CubeListBuilder.create().texOffs(56, 2).addBox(0.0F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.10F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create().texOffs(40, 16).addBox(0.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(1.8F, 0.0F, 0.0F, 0.0F, 0.0F, 1.20F));
        PartDefinition p13 = p1.addOrReplaceChild("leg_front_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 1.5F, -2.0F, 0.0F, -0.65F, 0.0F));
        PartDefinition p14 = p13.addOrReplaceChild("leg_front_left_upper", CubeListBuilder.create().texOffs(56, 4).addBox(-1.8F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.10F));
        PartDefinition p15 = p14.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create().texOffs(50, 16).addBox(-3.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(-1.8F, 0.0F, 0.0F, 0.0F, 0.0F, -1.20F));
        PartDefinition p16 = p1.addOrReplaceChild("leg_middle_right", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 1.5F, 0.0F, 0.0F, 0.00F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("leg_middle_right_upper", CubeListBuilder.create().texOffs(56, 6).addBox(0.0F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.10F));
        PartDefinition p18 = p17.addOrReplaceChild("leg_middle_right_lower", CubeListBuilder.create().texOffs(40, 18).addBox(0.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(1.8F, 0.0F, 0.0F, 0.0F, 0.0F, 1.20F));
        PartDefinition p19 = p1.addOrReplaceChild("leg_middle_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 1.5F, 0.0F, 0.0F, 0.00F, 0.0F));
        PartDefinition p20 = p19.addOrReplaceChild("leg_middle_left_upper", CubeListBuilder.create().texOffs(56, 8).addBox(-1.8F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.10F));
        PartDefinition p21 = p20.addOrReplaceChild("leg_middle_left_lower", CubeListBuilder.create().texOffs(50, 18).addBox(-3.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(-1.8F, 0.0F, 0.0F, 0.0F, 0.0F, -1.20F));
        PartDefinition p22 = p1.addOrReplaceChild("leg_rear_right", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 1.5F, 1.5F, 0.0F, -0.65F, 0.0F));
        PartDefinition p23 = p22.addOrReplaceChild("leg_rear_right_upper", CubeListBuilder.create().texOffs(56, 10).addBox(0.0F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.10F));
        PartDefinition p24 = p23.addOrReplaceChild("leg_rear_right_lower", CubeListBuilder.create().texOffs(26, 19).addBox(0.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(1.8F, 0.0F, 0.0F, 0.0F, 0.0F, 1.20F));
        PartDefinition p25 = p1.addOrReplaceChild("leg_rear_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 1.5F, 1.5F, 0.0F, 0.65F, 0.0F));
        PartDefinition p26 = p25.addOrReplaceChild("leg_rear_left_upper", CubeListBuilder.create().texOffs(56, 12).addBox(-1.8F, -0.28F, -0.28F, 1.8F, 0.56F, 0.56F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.10F));
        PartDefinition p27 = p26.addOrReplaceChild("leg_rear_left_lower", CubeListBuilder.create().texOffs(10, 20).addBox(-3.0F, -0.28F, -0.28F, 3.0F, 0.56F, 0.56F, new CubeDeformation(0.0250F, -0.0560F, -0.0560F)), PartPose.offsetAndRotation(-1.8F, 0.0F, 0.0F, 0.0F, 0.0F, -1.20F));
        return LayerDefinition.create(mesh, 64, 32);
    }
    @Override public void setupAnim(GiantSpringtailRenderState state) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean dying = state.deathTime > 0.0F;
        if (!dying) {
            poses.get(state.pose).apply(state.animation, state.ageInTicks, 1.0F);
            if (state.pose.locomotion) {
                // Outward-facing hips; mirrored tripod phases. Keep all six feet separated.
                float amount = Math.max(0.0F, Math.min(1.0F, state.walkAnimationSpeed * 3.0F));
                for (int i = 0; i < 6; i++) {
                    int pair = i / 2;
                    float side = i % 2 == 0 ? 1.0F : -1.0F;
                    double phase = state.walkAnimationPos * 5.0 + ((pair + i % 2) % 2) * Math.PI;
                    float swing = (float)Math.sin(phase) * amount;
                    float lift = Math.max(0.0F, (float)Math.cos(phase)) * amount;
                    hips[i].yRot = side * ((1 - pair) * 0.65F + swing * 0.16F);
                    upper[i].zRot = side * (-0.10F - lift * 0.25F);
                    lower[i].zRot = side * (1.20F + lift * 0.10F);
                }
            }
            hurt.apply(state.hurtState, state.ageInTicks, 1.0F);
        } else {
            // Same weighted absolute-time sampling as AphidModel.applyAt.
            death.applyWalk(state.deathTime, 1.0F, 1.0F, 1.0F);
        }
    }
}
