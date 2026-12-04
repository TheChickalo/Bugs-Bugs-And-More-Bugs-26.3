package net.chickalo.bugsbugsandmorebugs.entity.glowworm.client;

import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public final class GlowwormRenderState extends LivingEntityRenderState {
    public GlowwormPose pose = GlowwormPose.values()[0];
    public final AnimationState animation = new AnimationState();
    public final AnimationState hurtState = new AnimationState();
    public static final float HITBOX_HEIGHT = 0.2F;
    public boolean attached;
    public float glow = 1.0F;
}
