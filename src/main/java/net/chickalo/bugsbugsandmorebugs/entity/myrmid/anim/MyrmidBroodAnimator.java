package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import java.util.Objects;
import net.minecraft.util.Mth;

/**
 * Client-side animation state for one brood individual (on bedding or carried): one looping/holding
 * state clip plus an optional one-shot, cross-faded exactly like MyrmidAnimator. Tick at 20 Hz.
 */
public final class MyrmidBroodAnimator {
    private static final float STATE_FADE_TICKS = 6.0F, FADE_IN = 0.12F, FADE_OUT = 0.2F;
    private int ticks;
    private String state, prevState, oneShot;
    private int stateStart, prevStateStart, oneShotStart;
    private float stateW, prevStateW, stateWOld, prevStateWOld;

    /** e.g. "myrmid.larva.idle", "myrmid.larva.carried", "myrmid.pupa.rest". */
    public void setState(String clip) {
        if (Objects.equals(clip, state)) return;
        prevState = state; prevStateStart = stateStart; prevStateW = stateW;
        state = clip; stateStart = ticks; stateW = 0.0F;
    }

    /** e.g. "myrmid.larva.picked_up", "myrmid.larva.settle", "myrmid.pupa.placed". */
    public void play(String clip) {
        oneShot = clip;
        oneShotStart = ticks;
    }

    public void tick() {
        stateWOld = stateW; prevStateWOld = prevStateW; ticks++;
        float step = 1.0F / STATE_FADE_TICKS;
        stateW = state != null ? Math.min(1.0F, stateW + step) : 0.0F;
        prevStateW = Math.max(0.0F, prevStateW - step);
        if (prevStateW <= 0.0F) prevState = null;
        if (oneShot != null && MyrmidBroodAnimLibrary.has(oneShot)) {
            MyrmidAnimClip c = MyrmidBroodAnimLibrary.get(oneShot);
            if (c.loop == MyrmidAnimClip.Loop.ONCE && (ticks - oneShotStart) / 20.0F > c.length) oneShot = null;
        }
    }

    /** Copies the blended state into the render state (state clip wins over the fading previous one). */
    public void extract(MyrmidBroodAnimFrame s, float partialTick) {
        s.clear();
        float now = ticks + partialTick;
        boolean fadingPrev = prevState != null && stateW < 1.0F;
        s.stateClip = fadingPrev && Mth.lerp(partialTick, stateWOld, stateW) < 0.5F ? prevState : state;
        s.stateTime = (now - (s.stateClip == prevState ? prevStateStart : stateStart)) / 20.0F;
        s.stateWeight = s.stateClip == null ? 0.0F : 1.0F;
        if (oneShot != null && MyrmidBroodAnimLibrary.has(oneShot)) {
            MyrmidAnimClip c = MyrmidBroodAnimLibrary.get(oneShot);
            float t = (now - oneShotStart) / 20.0F;
            s.oneShotClip = oneShot;
            s.oneShotTime = t;
            s.oneShotWeight = c.loop == MyrmidAnimClip.Loop.ONCE
                    ? MyrmidAnimator.smoothstep(0.0F, FADE_IN, t) * (1.0F - MyrmidAnimator.smoothstep(c.length - FADE_OUT, c.length, t))
                    : MyrmidAnimator.smoothstep(0.0F, FADE_IN, t);
        }
    }
}
