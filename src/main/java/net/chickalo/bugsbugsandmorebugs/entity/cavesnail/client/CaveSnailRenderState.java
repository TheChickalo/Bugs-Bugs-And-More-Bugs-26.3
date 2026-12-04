package net.chickalo.bugsbugsandmorebugs.entity.cavesnail.client;

import net.chickalo.bugsbugsandmorebugs.entity.snail.client.SnailRenderState;
import net.minecraft.world.entity.AnimationState;

/** Extends the existing snail render state (pose, animation, babySnail, climbing, variant, mossy). */
public final class CaveSnailRenderState extends SnailRenderState {
    public final AnimationState hurtState = new AnimationState();
    public int caveVariant;
}
