package net.chickalo.bugsbugsandmorebugs.entity.caveisopod.client;

import net.chickalo.bugsbugsandmorebugs.entity.caveisopod.CaveIsopodPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public final class CaveIsopodRenderState extends LivingEntityRenderState {
    public CaveIsopodPose pose = CaveIsopodPose.values()[0];
    public final AnimationState animation = new AnimationState();
    public final AnimationState hurtState = new AnimationState();
    public int variant;
}
