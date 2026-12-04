package net.chickalo.bugsbugsandmorebugs.entity.springtail.client;

import net.chickalo.bugsbugsandmorebugs.entity.springtail.GiantSpringtailPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public final class GiantSpringtailRenderState extends LivingEntityRenderState {
    public GiantSpringtailPose pose = GiantSpringtailPose.values()[0];
    public final AnimationState animation = new AnimationState();
    public final AnimationState hurtState = new AnimationState();
}
