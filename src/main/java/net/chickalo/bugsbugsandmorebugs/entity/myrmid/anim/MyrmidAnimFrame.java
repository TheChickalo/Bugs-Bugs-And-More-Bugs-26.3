package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import java.util.HashMap;
import java.util.Map;

/** Plain per-frame snapshot of an animator, copied into the render state. */
public final class MyrmidAnimFrame {
    public float animSeconds;
    public float locoPhase;
    public float runBlend;
    public String stateClip;
    public float stateTime;
    public float stateWeight;
    public String prevStateClip;
    public float prevStateTime;
    public float prevStateWeight;
    public String oneShotClip;
    public float oneShotTime;
    public float oneShotWeight;
    public MyrmidPersonality personality = MyrmidPersonality.NEUTRAL;
    public int seed;
    public final Map<String, Float> emotions = new HashMap<>();

    public void clear() {
        stateClip = prevStateClip = oneShotClip = null;
        stateWeight = prevStateWeight = oneShotWeight = 0F;
        emotions.clear();
    }
}
