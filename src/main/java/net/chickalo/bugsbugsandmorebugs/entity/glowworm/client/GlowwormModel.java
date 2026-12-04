package net.chickalo.bugsbugsandmorebugs.entity.glowworm.client;

import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormPose;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import java.util.EnumMap;

/** Generated from species/glowworm/blockbench/glowworm.bbmodel (32x32, box UV). Not yet compiled or tested in game. */
public final class GlowwormModel extends EntityModel<GlowwormRenderState> {
    private static final float WALK_TIME_SCALE = 2.0F, WALK_SPEED_SCALE = 8.0F;
    private final EnumMap<GlowwormPose, KeyframeAnimation> poses = new EnumMap<>(GlowwormPose.class);
    private final KeyframeAnimation walk, hurt, death;
    public GlowwormModel(ModelPart root) {
        super(root);
        for (GlowwormPose pose : GlowwormPose.values()) poses.put(pose, GlowwormAnimations.definition(pose).bake(root));
        walk = GlowwormAnimations.crawl().bake(root);
        hurt = GlowwormAnimations.hurt().bake(root);
        death = GlowwormAnimations.death().bake(root);
    }
    // BBMB round 2A joint clearance
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("body", CubeListBuilder.create().texOffs(10, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(22, 0).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -1.5F));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create().texOffs(22, 4).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -2.0F));
        PartDefinition p4 = p1.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(10, 5).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.0550F, -0.0770F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 1.5F));
        PartDefinition p5 = p4.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(18, 8).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.0550F, -0.0890F, -0.1400F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p6 = p5.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(6, 9).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition p7 = p1.addOrReplaceChild("snares", CubeListBuilder.create(), PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("snare_0", CubeListBuilder.create().texOffs(6, 0).addBox(0.0F, -7.0F, -0.5F, 0.0F, 7.0F, 1.0F, new CubeDeformation(0.0450F, 0.0000F, 0.0000F)).texOffs(18, 5).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(26, 8).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, 0.0F, -3.0F));
        PartDefinition p9 = p7.addOrReplaceChild("snare_1", CubeListBuilder.create().texOffs(2, 0).addBox(0.0F, -10.0F, -0.5F, 0.0F, 10.0F, 1.0F, new CubeDeformation(0.0450F, 0.0000F, 0.0000F)).texOffs(14, 9).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(26, 10).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(2, 11).addBox(-0.5F, -8.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, 0.0F, -1.0F));
        PartDefinition p10 = p7.addOrReplaceChild("snare_2", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -12.0F, -0.5F, 0.0F, 12.0F, 1.0F, new CubeDeformation(0.0450F, 0.0000F, 0.0000F)).texOffs(14, 11).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(18, 12).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(22, 12).addBox(-0.5F, -8.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(26, 12).addBox(-0.5F, -11.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, 0.0F, 1.0F));
        PartDefinition p11 = p7.addOrReplaceChild("snare_3", CubeListBuilder.create().texOffs(4, 0).addBox(0.0F, -9.0F, -0.5F, 0.0F, 9.0F, 1.0F, new CubeDeformation(0.0450F, 0.0000F, 0.0000F)).texOffs(0, 13).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(4, 13).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(8, 13).addBox(-0.5F, -8.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, 0.0F, 3.0F));
        PartDefinition p12 = p7.addOrReplaceChild("snare_4", CubeListBuilder.create().texOffs(8, 0).addBox(0.0F, -6.0F, -0.5F, 0.0F, 6.0F, 1.0F, new CubeDeformation(0.0450F, 0.0000F, 0.0000F)).texOffs(12, 13).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(16, 14).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 5.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }
    @Override public void setupAnim(GlowwormRenderState state) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean dying = state.deathTime > 0.0F;
        if (!dying) {
            if (state.pose.locomotion || (state.attached && state.pose == GlowwormPose.HANGING_IDLE)) walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, WALK_TIME_SCALE, WALK_SPEED_SCALE);
            poses.get(state.pose).apply(state.animation, state.ageInTicks, 1.0F);
            hurt.apply(state.hurtState, state.ageInTicks, 1.0F);
        } else {
            // Same weighted absolute-time sampling as AphidModel.applyAt.
            death.applyWalk(state.deathTime, 1.0F, 1.0F, 1.0F);
        }
        ModelPart r = root().getChild("root");
        if (state.attached) {
            // Hang from the ceiling: flip about the ground pivot and lift by the hitbox height (16 px per block).
            r.zRot += (float) Math.PI;
            r.y -= 16.0F * GlowwormRenderState.HITBOX_HEIGHT;
        }
        r.getChild("body").getChild("snares").visible = state.attached && state.pose != GlowwormPose.HIDDEN && state.pose != GlowwormPose.CRAWL;
    }
}
