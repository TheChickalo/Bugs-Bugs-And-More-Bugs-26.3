package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Per-entity animation state (client side). Uses only common classes, so it is safe to
 * reference from the entity class on a dedicated server (just never tick it there).
 *
 * Layers: locomotion (idle/walk/run, distance-driven phase) -> looping state clip
 * (cross-faded) -> one-shot action (fade in/out) -> additive emotions -> procedural.
 */
public final class MyrmidAnimator {
    public static final String IDLE = "myrmid.idle", WALK = "myrmid.walk", RUN = "myrmid.run";
    private static final float STATE_FADE_TICKS = 5.0F;
    private static final float FADE_IN = 0.12F, FADE_OUT = 0.18F;
    private static final float EMOTION_RATE = 0.1F;

    public MyrmidPersonality personality;
    public final int seed;

    private int ticks;
    private float phase, prevPhase;
    private float runBlend, prevRunBlend;
    private float lastWalkPos = Float.NaN;

    private String state, prevState;
    private int stateStart, prevStateStart;
    private float stateW, prevStateW, stateWOld, prevStateWOld;

    private String oneShot;
    private int oneShotStart;

    private final Map<String, float[]> emotions = new HashMap<>(); // clip -> {current, target, previous}
    private final List<MyrmidAnimClip.Event> pending = new ArrayList<>();

    public MyrmidAnimator(int seed, MyrmidPersonality personality) {
        this.seed = seed;
        this.personality = personality;
    }

    // ---- control -------------------------------------------------------------------
    /** Looping state clip (e.g. "myrmid.trade.inspect"), or null to return to locomotion. */
    public void setState(String clip) {
        if (Objects.equals(clip, state)) return;
        prevState = state;
        prevStateStart = stateStart;
        prevStateW = stateW;
        state = clip;
        stateStart = ticks;
        stateW = 0.0F;
    }

    /** One-shot action (e.g. "myrmid.greet"). Starts after the personality's hesitation. */
    public void play(String clip) {
        oneShot = clip;
        oneShotStart = ticks + Math.round(personality.hesitation() * 20.0F);
    }

    public boolean isPlaying(String clip) {
        return Objects.equals(oneShot, clip);
    }

    /** Additive emotion layer (Stage 5 clips), weight 0..1, eased over a few ticks. */
    public void setEmotion(String clip, float weight) {
        emotions.computeIfAbsent(clip, k -> new float[3])[1] = weight;
    }

    /** Sound / particle markers crossed since the last call. */
    public List<MyrmidAnimClip.Event> drainEvents() {
        List<MyrmidAnimClip.Event> out = new ArrayList<>(pending);
        pending.clear();
        return out;
    }

    // ---- tick (client, 20/s) -----------------------------------------------------------
    public void tick(LivingEntity entity) {
        prevPhase = phase;
        prevRunBlend = runBlend;
        stateWOld = stateW;
        prevStateWOld = prevStateW;
        ticks++;

        float pos = entity.walkAnimation.position();
        float speed = entity.walkAnimation.speed();
        float dPos = Float.isNaN(lastWalkPos) ? 0.0F : pos - lastWalkPos;
        lastWalkPos = pos;
        float target = smoothstep(0.55F, 0.75F, speed);
        runBlend += (target - runBlend) * 0.25F;
        MyrmidAnimClip walk = MyrmidAnimLibrary.get(WALK), run = MyrmidAnimLibrary.get(RUN);
        float cycle = Mth.lerp(runBlend, walk.cycleDistanceBlocks, run.cycleDistanceBlocks);
        phase += (dPos / 4.0F) / cycle; // walkAnimation.position advances 4 units per block

        float step = 1.0F / STATE_FADE_TICKS;
        stateW = state != null ? Math.min(1.0F, stateW + step) : 0.0F;
        prevStateW = Math.max(0.0F, prevStateW - step);
        if (prevStateW <= 0.0F) prevState = null;

        float sp = personality.gestureSpeed();
        if (state != null) collectEvents(state, (ticks - 1 - stateStart) / 20.0F * sp, (ticks - stateStart) / 20.0F * sp);
        if (oneShot != null) {
            MyrmidAnimClip clip = MyrmidAnimLibrary.get(oneShot);
            float t1 = (ticks - oneShotStart) / 20.0F * sp;
            collectEvents(oneShot, t1 - sp / 20.0F, t1);
            if (clip.loop == MyrmidAnimClip.Loop.ONCE && t1 > clip.length) oneShot = null;
        }
        for (float[] e : emotions.values()) {
            e[2] = e[0];
            e[0] += (e[1] - e[0]) * EMOTION_RATE;
        }
    }

    private void collectEvents(String name, float t0, float t1) {
        MyrmidAnimClip clip = MyrmidAnimLibrary.get(name);
        if (t1 < 0) return;
        for (MyrmidAnimClip.Event e : clip.events) {
            if (clip.loop == MyrmidAnimClip.Loop.LOOP) {
                float a = clip.wrap(t0), b = clip.wrap(t1);
                boolean hit = a <= b ? (e.time() > a && e.time() <= b) : (e.time() > a || e.time() <= b);
                if (hit) pending.add(e);
            } else if (e.time() > t0 && e.time() <= t1) {
                pending.add(e);
            }
        }
    }

    // ---- render snapshot ------------------------------------------------------------------
    public void extract(MyrmidAnimFrame f, float partialTick) {
        f.clear();
        float now = ticks + partialTick;
        float sp = personality.gestureSpeed();
        f.animSeconds = now / 20.0F;
        f.locoPhase = Mth.lerp(partialTick, prevPhase, phase);
        f.runBlend = Mth.lerp(partialTick, prevRunBlend, runBlend);
        f.personality = personality;
        f.seed = seed;
        if (state != null) {
            f.stateClip = state;
            f.stateTime = (now - 1 - stateStart) / 20.0F * sp;
            f.stateWeight = smoothstep(0.0F, 1.0F, Mth.lerp(partialTick, stateWOld, stateW));
        }
        if (prevState != null) {
            f.prevStateClip = prevState;
            f.prevStateTime = (now - 1 - prevStateStart) / 20.0F * sp;
            f.prevStateWeight = smoothstep(0.0F, 1.0F, Mth.lerp(partialTick, prevStateWOld, prevStateW));
        }
        if (oneShot != null) {
            float t = (now - 1 - oneShotStart) / 20.0F * sp;
            if (t >= 0.0F) {
                MyrmidAnimClip clip = MyrmidAnimLibrary.get(oneShot);
                f.oneShotClip = oneShot;
                f.oneShotTime = t;
                f.oneShotWeight = clip.loop == MyrmidAnimClip.Loop.ONCE
                        ? smoothstep(0.0F, FADE_IN, t) * (1.0F - smoothstep(clip.length - FADE_OUT, clip.length, t))
                        : smoothstep(0.0F, FADE_IN, t);
            }
        }
        for (Map.Entry<String, float[]> e : emotions.entrySet()) {
            float w = Mth.lerp(partialTick, e.getValue()[2], e.getValue()[0]);
            if (w > 0.001F) f.emotions.put(e.getKey(), w);
        }
    }

    public static float smoothstep(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
