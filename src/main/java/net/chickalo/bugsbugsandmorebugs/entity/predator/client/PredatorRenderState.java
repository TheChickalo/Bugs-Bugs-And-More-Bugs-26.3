package net.chickalo.bugsbugsandmorebugs.entity.predator.client;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.AnimationState;

public class PredatorRenderState extends LivingEntityRenderState {
    public PredatorPose pose = PredatorPose.IDLE;
    public PredatorGait gait = PredatorGait.GROUND;
    public int variant;
    public final AnimationState[] poseStates = new AnimationState[PredatorPose.values().length];
    /** Body yaw change per tick (degrees), drives the additive turn clip. */
    public float turnRate;
    public float hurtTicks;
    /** 0 floor, 1 wall, 2 ceiling (whip scorpion). */
    public int attach;
    public Direction attachFace = Direction.UP;

    public PredatorRenderState() {
        for (int i = 0; i < poseStates.length; i++) poseStates[i] = new AnimationState();
    }
}
