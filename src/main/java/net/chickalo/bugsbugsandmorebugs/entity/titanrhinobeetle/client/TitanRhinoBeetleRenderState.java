package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import java.util.ArrayList;
import java.util.List;

/** Everything the model needs for one frame. Filled by {@link TitanRhinoBeetleAnimator#extract}. */
public class TitanRhinoBeetleRenderState extends LivingEntityRenderState {
    /** Active keyframe clips with their sampled time and blend weight (already faded). */
    public final List<BeetleClip.Playback> clips = new ArrayList<>();
    /** Gait cycles accumulated from distance travelled and yaw turned (interpolated). */
    public float gaitPhase;
    /** Signed forward ground speed in blocks/second (smoothed). */
    public float groundSpeed;
    /** Yaw rate in degrees/second, + = turning left (smoothed). */
    public float turnRate;
    /** 0 = standing (clips own the legs), 1 = procedural locomotion owns legs and body. */
    public float locomotionWeight;
    /** Weight of terrain IK while standing (0 while a leg-owning one-shot plays). */
    public float terrainWeight;
    /** Body pitch/roll (BB degrees: + pitch = front up, + roll = right side up) and drop (px). */
    public float terrainPitch, terrainRoll, terrainBodyDrop;
    /** Per-foot ground height relative to the entity's feet, model pixels, rig leg order. */
    public final float[] footGround = new float[6];
    /** 0..1, multiplied into vanilla head look (yRot / xRot). */
    public float headTrackingWeight = 1F;
    /** Index into TitanRhinoBeetleRenderer.TEXTURES (natural colour variant). */
    public int variant;
}
