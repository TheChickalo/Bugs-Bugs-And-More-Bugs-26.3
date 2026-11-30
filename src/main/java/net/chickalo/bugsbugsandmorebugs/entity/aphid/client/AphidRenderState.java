package net.chickalo.bugsbugsandmorebugs.entity.aphid.client;

import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidAnimation;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state for the aphid: one AnimationState + blend weight per animation id. */
public final class AphidRenderState extends LivingEntityRenderState {
    private final AnimationState[] states = new AnimationState[AphidAnimation.VALUES.length];
    private final float[] blends = new float[AphidAnimation.VALUES.length];
    /** True while fleeing: locomotion uses aphid.scurry instead of aphid.walk. */
    public boolean scurrying;
    /** Texture variant index (see AphidRenderer.VARIANTS). */
    public int variant;

    public AphidRenderState() {
        for (int i = 0; i < states.length; i++) states[i] = new AnimationState();
    }

    public AnimationState state(AphidAnimation a) {
        return states[a.ordinal()];
    }

    public boolean isPlaying(AphidAnimation a) {
        return states[a.ordinal()].isStarted();
    }

    public float blend(AphidAnimation a) {
        return blends[a.ordinal()];
    }

    public void setBlend(AphidAnimation a, float value) {
        blends[a.ordinal()] = value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }
}
