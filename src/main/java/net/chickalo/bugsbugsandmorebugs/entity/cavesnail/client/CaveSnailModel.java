package net.chickalo.bugsbugsandmorebugs.entity.cavesnail.client;

import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailPose;
import net.chickalo.bugsbugsandmorebugs.entity.snail.client.SnailAnimations;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import java.util.EnumMap;

/**
 * Cave Snail. Bone names match SnailModel exactly, so every existing SnailAnimations clip is baked unchanged;
 * cave-only overlays (antennae, feeding taps, hurt, death) come from CaveSnailAnimations.
 * Generated from species/cave_snail/blockbench/cave_snail.bbmodel. Not yet compiled or tested in game.
 */
public final class CaveSnailModel extends EntityModel<CaveSnailRenderState> {
    public static final float SCALE = 0.85F;
    private final EnumMap<SnailPose, KeyframeAnimation> poses = new EnumMap<>(SnailPose.class);
    private final KeyframeAnimation antennae, feed, hurt, death;
    public CaveSnailModel(ModelPart root) {
        super(root);
        for (SnailPose pose : SnailPose.values()) poses.put(pose, SnailAnimations.definition(pose).bake(root));
        antennae = CaveSnailAnimations.antennae().bake(root);
        feed = CaveSnailAnimations.feed().bake(root);
        hurt = CaveSnailAnimations.hurt().bake(root);
        death = CaveSnailAnimations.death().bake(root);
    }
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p1 = p0.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -10.0F, -7.0F, 12.0F, 10.0F, 14.0F, new CubeDeformation(0.0F)).texOffs(52, 0).addBox(-5.0F, -12.0F, -6.0F, 10.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)).texOffs(0, 24).addBox(-4.0F, -14.0F, -5.0F, 8.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)).texOffs(100, 12).addBox(-2.0F, -15.0F, -3.0F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.0F, 3.0F));
        PartDefinition p2 = p0.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("foot_front", CubeListBuilder.create().texOffs(52, 14).addBox(-5.0F, -1.0F, -12.0F, 10.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("foot_back", CubeListBuilder.create().texOffs(52, 14).addBox(-5.0F, -1.0F, 0.0F, 10.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition p5 = p2.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 0).addBox(-4.0F, -4.0F, -8.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.0F, -4.0F));
        PartDefinition p6 = p5.addOrReplaceChild("left_eye", CubeListBuilder.create().texOffs(96, 12).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(118, 17).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, -4.0F, -5.5F, 0.0F, 0.0F, -0.10472F));
        PartDefinition p7 = p5.addOrReplaceChild("right_eye", CubeListBuilder.create().texOffs(96, 12).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(118, 17).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -4.0F, -5.5F, 0.0F, 0.0F, 0.10472F));
        PartDefinition p8 = p5.addOrReplaceChild("left_tentacle", CubeListBuilder.create().texOffs(118, 12).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, -7.5F, 0.31416F, 0.38397F, 0.0F));
        PartDefinition p9 = p5.addOrReplaceChild("right_tentacle", CubeListBuilder.create().texOffs(118, 12).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, -7.5F, 0.31416F, -0.38397F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
    @Override public void setupAnim(CaveSnailRenderState state) {
        root().getAllParts().forEach(ModelPart::resetPose);
        poses.get(state.pose).apply(state.animation, state.ageInTicks, 1.0F);
        if (!state.pose.protectedInShell() && state.deathTime <= 0.0F) antennae.applyWalk(state.ageInTicks, 1.0F, 1.0F, 1.0F);
        if (state.pose == SnailPose.EATING) feed.applyWalk(state.ageInTicks, 1.0F, 1.0F, 1.0F);
        hurt.apply(state.hurtState, state.ageInTicks, 1.0F);
        if (state.deathTime > 0.0F) death.applyWalk(state.deathTime, 1.0F, 1.0F, 1.0F);
        ModelPart body = root().getChild("root");
        if (state.climbing) { body.xRot -= (float) (Math.PI / 2); body.z -= state.babySnail ? 3.0F : 6.0F; }
        float s = state.babySnail ? SCALE * 0.5F : SCALE;
        body.xScale = body.yScale = body.zScale = s;
    }
}
