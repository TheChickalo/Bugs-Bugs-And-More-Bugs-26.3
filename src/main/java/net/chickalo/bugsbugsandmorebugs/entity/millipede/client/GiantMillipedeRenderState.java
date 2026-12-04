package net.chickalo.bugsbugsandmorebugs.entity.millipede.client;

import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedePose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public final class GiantMillipedeRenderState extends LivingEntityRenderState {
    public GiantMillipedePose pose = GiantMillipedePose.values()[0];
    public final AnimationState animation = new AnimationState();
    public final AnimationState hurtState = new AnimationState();
}
