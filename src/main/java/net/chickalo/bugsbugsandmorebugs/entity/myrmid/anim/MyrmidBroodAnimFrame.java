package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

/** Plain per-frame snapshot of a MyrmidBroodAnimator, copied into the brood render state. */
public final class MyrmidBroodAnimFrame {
    public String stateClip;
    public float stateTime, stateWeight;
    public String oneShotClip;
    public float oneShotTime, oneShotWeight;

    public void clear() {
        stateClip = oneShotClip = null;
        stateTime = stateWeight = oneShotTime = oneShotWeight = 0F;
    }
}
