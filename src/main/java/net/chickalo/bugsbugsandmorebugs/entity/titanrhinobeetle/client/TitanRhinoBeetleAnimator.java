package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Client-side animation controller. One instance per beetle entity; call {@link #tick} once per client
 * tick and {@link #extract} from the renderer. Owns: clip scheduling and cross-fades, state transitions
 * (rest, sleep, mount, death), idle variation, gait phase accumulation, terrain fitting and
 * sound/particle marker dispatch.
 */
public final class TitanRhinoBeetleAnimator {
    public enum State { STANDING, ALERT, RESTING, SLEEPING, MOUNT_READY, DEAD }

    public interface MarkerListener {
        void onMarker(String clipId, BeetleClip.Marker marker);
    }

    // ------------------------------------------------------------------ clip library
    private static Map<String, BeetleClip> library = Collections.emptyMap();

    /** Call once from the client initializer with the bundled animation JSON. */
    public static void loadLibrary(InputStream json) {
        library = BeetleClip.load(json);
    }

    public static BeetleClip clip(String id) {
        BeetleClip c = library.get(id);
        if (c == null) throw new IllegalArgumentException("Unknown beetle clip " + id);
        return c;
    }

    /** Clips that drive the head (suppress head tracking) and clips that move feet (suppress terrain IK). */
    private static final Set<String> OWNS_HEAD = Set.of("rhino_beetle.investigate", "rhino_beetle.eat", "rhino_beetle.horn_nudge",
            "rhino_beetle.stubborn", "rhino_beetle.obstacle_inspect", "rhino_beetle.startled", "rhino_beetle.content",
            "rhino_beetle.rest_down", "rhino_beetle.rest_up", "rhino_beetle.sleep_enter", "rhino_beetle.sleep", "rhino_beetle.sleep_exit",
            "rhino_beetle.rest_idle", "rhino_beetle.death", "rhino_beetle.mount_ready", "rhino_beetle.mount_rise");
    private static final Set<String> OWNS_FEET = Set.of("rhino_beetle.investigate", "rhino_beetle.obstacle_inspect", "rhino_beetle.stubborn",
            "rhino_beetle.idle.shift_weight", "rhino_beetle.rest_down", "rhino_beetle.rest_up", "rhino_beetle.rest_idle",
            "rhino_beetle.sleep_enter", "rhino_beetle.sleep", "rhino_beetle.sleep_exit", "rhino_beetle.mount_ready",
            "rhino_beetle.mount_rise", "rhino_beetle.death", "rhino_beetle.airborne", "rhino_beetle.alert");
    private static final String[] IDLES = {"rhino_beetle.idle", "rhino_beetle.idle", "rhino_beetle.idle.look_around", "rhino_beetle.idle.shift_weight"};

    private static final class Inst {
        final BeetleClip clip;
        final float start;       // ticks
        float weight, weightO, target;
        final float fadeTicks;
        final boolean base;
        float lastT = -1F;

        Inst(BeetleClip clip, float start, float fadeTicks, boolean base, float initialWeight) {
            this.clip = clip;
            this.start = start;
            this.fadeTicks = Math.max(1F, fadeTicks);
            this.base = base;
            this.weight = this.weightO = initialWeight;
            this.target = 1F;
        }

        float time(float age) {
            return Math.max(0F, (age - start) / 20F);
        }
    }

    private final List<Inst> active = new ArrayList<>();
    private final Map<String, Inst> expressions = new HashMap<>();
    private final Random random = new Random();
    private MarkerListener listener;
    private float age;

    private State shown = State.STANDING;
    private State transitionTarget;
    private Inst transition;
    private Inst base;
    private boolean ridden;

    private boolean first = true;
    private double lastX, lastZ;
    private float lastYaw;
    private float gaitPhase, gaitPhaseO, speed, turn, loco, locoO;
    private int airTicks;
    private float pitch, roll, drop;
    private final float[] footGround = new float[6];
    private boolean hasTerrain;

    public void setMarkerListener(MarkerListener l) {
        this.listener = l;
    }

    /** Plays a one-shot (or looping interaction such as eat; call {@link #stop} to end it). */
    public void play(String id) {
        play(id, 4F);
    }

    public void play(String id, float fadeTicks) {
        stop(id);
        active.add(new Inst(clip(id), age, fadeTicks, false, 0F));
    }

    public void stop(String id) {
        for (Inst i : active) if (!i.base && i.clip.name.equals(id)) i.target = 0F;
    }

    /** Additive expression pose, e.g. "curious" -> rhino_beetle.pose.curious, weight 0..1 (fades). */
    public void setExpression(String name, float weight) {
        String id = "rhino_beetle.pose." + name;
        Inst i = expressions.get(id);
        if (i == null && weight > 0F) {
            i = new Inst(clip(id), age, 15F, false, 0F);
            expressions.put(id, i);
        }
        if (i != null) i.target = weight;
    }

    /**
     * @param x,z         entity position
     * @param bodyYaw     entity body yaw (Minecraft degrees)
     * @param onGround    entity on ground
     * @param ridden      has a rider
     * @param desired     gameplay state
     * @param footGroundPx optional per-foot ground heights (model px, rig leg order) or null
     */
    public void tick(double x, double z, float bodyYaw, boolean onGround, boolean ridden, State desired, float[] footGroundPx) {
        age += 1F;
        this.ridden = ridden;
        if (first) {
            lastX = x; lastZ = z; lastYaw = bodyYaw; first = false;
        }
        double dx = x - lastX, dz = z - lastZ;
        float dyaw = wrap(bodyYaw - lastYaw);
        lastX = x; lastZ = z; lastYaw = bodyYaw;
        double yr = Math.toRadians(bodyYaw);
        float distance = (float) Math.hypot(dx, dz);
        // Network interpolation can correct position sideways. Preserve reverse travel,
        // but do not discard the rest of the horizontal distance when body yaw lags.
        float forward = (float) (dx * -Math.sin(yr) + dz * Math.cos(yr));
        float signedDistance = forward < -0.5F * distance ? -distance : distance;
        // Ignore teleport-sized corrections rather than skipping dozens of gait cycles.
        if (distance > 1.0F) { distance = 0F; signedDistance = 0F; dyaw = 0F; }
        speed += (signedDistance * 20F - speed) * 0.35F;
        turn += (-dyaw * 20F - turn) * 0.35F;

        float bl = TitanRhinoBeetleGait.smoothstep(TitanRhinoBeetleRig.SLOW_SPEED_BPS, TitanRhinoBeetleRig.BRISK_SPEED_BPS, Math.abs(speed));
        float stride = TitanRhinoBeetleGait.lerp(TitanRhinoBeetleRig.SLOW_STRIDE_PX, TitanRhinoBeetleRig.BRISK_STRIDE_PX, bl);
        gaitPhaseO = gaitPhase;
        // Use actual travel for phase, not the (possibly near-zero) forward projection.
        gaitPhase += distance * 16F / stride + Math.abs(dyaw) / TitanRhinoBeetleRig.TURN_DEG_PER_CYCLE;

        boolean locomotionAllowed = (shown == State.STANDING || shown == State.ALERT) && transition == null && onGround;
        boolean moving = distance > 0.003F || Math.abs(speed) > 0.05F || Math.abs(turn) > 4F;
        locoO = loco;
        loco = approach(loco, moving && locomotionAllowed ? 1F : 0F, moving && locomotionAllowed ? 1F / 4F : 1F / 8F);

        // airborne / landing
        if (!onGround) {
            if (++airTicks == 5 && shown != State.DEAD) setBase("rhino_beetle.airborne", 4F);
        } else {
            if (airTicks > 4) play("rhino_beetle.land", 1F);
            airTicks = 0;
        }

        // terrain fit from per-foot ground heights
        hasTerrain = footGroundPx != null;
        if (hasTerrain) {
            float front = (footGroundPx[0] + footGroundPx[1]) * 0.5F, hind = (footGroundPx[4] + footGroundPx[5]) * 0.5F;
            float left = 0F, right = 0F;
            for (int i = 0; i < 6; i++) {
                footGround[i] += (footGroundPx[i] - footGround[i]) * 0.3F;
                if (TitanRhinoBeetleRig.LEG_SIDE[i] > 0) right += footGroundPx[i] / 3F; else left += footGroundPx[i] / 3F;
            }
            float zSpan = TitanRhinoBeetleRig.BIND_ANKLE[4][2] - TitanRhinoBeetleRig.BIND_ANKLE[0][2];
            float xSpan = 2F * Math.abs(TitanRhinoBeetleRig.BIND_ANKLE[2][0]);
            pitch += ((float) Math.toDegrees(Math.atan2(front - hind, zSpan)) * 0.8F - pitch) * 0.25F;
            roll += ((float) Math.toDegrees(Math.atan2(right - left, xSpan)) * 0.8F - roll) * 0.25F;
            float avg = 0F;
            for (float g : footGroundPx) avg += g / 6F;
            drop += (avg * 0.6F - drop) * 0.25F;
        } else {
            pitch *= 0.75F; roll *= 0.75F; drop *= 0.75F;
            for (int i = 0; i < 6; i++) footGround[i] *= 0.75F;
        }

        updateState(desired);
        updateClips();
    }

    private void updateState(State desired) {
        if (transition != null) {
            if (transition.time(age) < transition.clip.length) return;
            shown = transitionTarget;
            transition.target = 0F;
            transition.weight = 0F;          // final pose == first pose of the next base clip
            transition = null;
            setBase(baseFor(shown), 1F);
            base.weight = 1F;
        }
        if (desired == State.DEAD && shown != State.DEAD) {
            startTransition("rhino_beetle.death", State.DEAD);
            return;
        }
        if (desired == shown) {
            if (base == null || base.target == 0F) setBase(baseFor(shown), 6F);
            return;
        }
        switch (shown) {
            case STANDING, ALERT -> {
                switch (desired) {
                    case RESTING, SLEEPING -> startTransition("rhino_beetle.rest_down", State.RESTING);
                    case MOUNT_READY -> startTransition("rhino_beetle.mount_ready", State.MOUNT_READY);
                    default -> { shown = desired; setBase(baseFor(shown), 8F); }
                }
            }
            case RESTING -> startTransition(desired == State.SLEEPING ? "rhino_beetle.sleep_enter" : "rhino_beetle.rest_up",
                    desired == State.SLEEPING ? State.SLEEPING : State.STANDING);
            case SLEEPING -> startTransition("rhino_beetle.sleep_exit", State.RESTING);
            case MOUNT_READY -> startTransition("rhino_beetle.mount_rise", State.STANDING);
            case DEAD -> { }
        }
    }

    private void startTransition(String id, State target) {
        Inst t = new Inst(clip(id), age, 6F, true, 0F);
        active.add(t);
        if (base != null) base.target = 0F;
        base = null;
        transition = t;
        transitionTarget = target;
    }

    private String baseFor(State s) {
        return switch (s) {
            case STANDING -> ridden ? "rhino_beetle.mounted_idle" : "rhino_beetle.idle";
            case ALERT -> "rhino_beetle.alert";
            case RESTING -> "rhino_beetle.rest_idle";
            case SLEEPING -> "rhino_beetle.sleep";
            case MOUNT_READY -> "rhino_beetle.mount_ready";
            case DEAD -> "rhino_beetle.death";
        };
    }

    private void setBase(String id, float fade) {
        if (base != null && base.clip.name.equals(id) && base.target > 0F) return;
        if (base != null) base.target = 0F;
        base = new Inst(clip(id), age, fade, true, 0F);
        active.add(base);
    }

    private void updateClips() {
        // idle variation at loop boundaries; mounted idle swap
        if (base != null && transition == null && shown == State.STANDING) {
            String want = ridden ? "rhino_beetle.mounted_idle" : null;
            if (want != null && !base.clip.name.equals(want)) setBase(want, 10F);
            else if (!ridden && base.clip.name.startsWith("rhino_beetle.idle") && base.time(age) >= base.clip.length) {
                setBase(IDLES[random.nextInt(IDLES.length)], 10F);
            } else if (!ridden && base.clip.name.equals("rhino_beetle.mounted_idle")) {
                setBase("rhino_beetle.idle", 10F);
            }
            if (airTicks == 0 && base.clip.name.equals("rhino_beetle.airborne")) setBase(baseFor(shown), 2F);
        }
        Iterator<Inst> it = active.iterator();
        while (it.hasNext()) {
            Inst i = it.next();
            float t = i.time(age);
            if (!i.base && i.clip.isFinished(t)) i.target = 0F;
            i.weightO = i.weight;
            i.weight = approach(i.weight, i.target, 1F / i.fadeTicks);
            fireMarkers(i, t);
            if (i.target == 0F && i.weight <= 0F) it.remove();
        }
        for (Iterator<Inst> e = expressions.values().iterator(); e.hasNext(); ) {
            Inst i = e.next();
            i.weightO = i.weight;
            i.weight = approach(i.weight, i.target, 1F / i.fadeTicks);
            if (i.target == 0F && i.weight <= 0F) e.remove();
        }
    }

    private void fireMarkers(Inst i, float t) {
        if (listener == null || i.weight < 0.5F) {
            i.lastT = t;
            return;
        }
        float len = i.clip.length;
        float a = i.lastT, b = t;
        if (i.clip.loop == BeetleClip.Loop.LOOP && len > 0F) {
            float la = a < 0 ? -1e-4F : a % len, lb = b % len;
            for (BeetleClip.Marker m : i.clip.markers) {
                boolean hit = la <= lb ? (m.time() > la && m.time() <= lb) : (m.time() > la || m.time() <= lb);
                if (hit) listener.onMarker(i.clip.name, m);
            }
        } else {
            for (BeetleClip.Marker m : i.clip.markers) if (m.time() > a && m.time() <= b) listener.onMarker(i.clip.name, m);
        }
        i.lastT = t;
    }

    /** Copies the interpolated animation state into the render state. */
    public void extract(TitanRhinoBeetleRenderState s, float partialTick) {
        float a = age - 1F + partialTick;
        s.clips.clear();
        float baseScale = 1F - lerp(locoO, loco, partialTick);
        float headW = 1F, feetFree = 1F;
        for (Inst i : active) {
            float w = lerp(i.weightO, i.weight, partialTick);
            if (i.base && !i.clip.name.equals("rhino_beetle.airborne") && i != transition) w *= baseScale;
            if (w <= 1.0e-3F) continue;
            s.clips.add(new BeetleClip.Playback(i.clip, i.time(a), w));
            if (OWNS_HEAD.contains(i.clip.name)) headW = Math.min(headW, 1F - w);
            if (OWNS_FEET.contains(i.clip.name)) feetFree = Math.min(feetFree, 1F - w);
        }
        for (Inst i : expressions.values()) {
            float w = lerp(i.weightO, i.weight, partialTick);
            if (w > 1.0e-3F) s.clips.add(new BeetleClip.Playback(i.clip, 0F, w));
        }
        s.gaitPhase = lerp(gaitPhaseO, gaitPhase, partialTick);
        s.groundSpeed = speed;
        s.turnRate = turn;
        s.locomotionWeight = lerp(locoO, loco, partialTick);
        s.terrainWeight = hasTerrain ? feetFree : 0F;
        s.terrainPitch = pitch * feetFree;
        s.terrainRoll = roll * feetFree;
        s.terrainBodyDrop = drop * feetFree;
        for (int i = 0; i < 6; i++) s.footGround[i] = footGround[i] * feetFree;
        s.headTrackingWeight = shown == State.DEAD ? 0F : headW;
    }

    private static float approach(float v, float target, float step) {
        return v < target ? Math.min(target, v + step) : Math.max(target, v - step);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float wrap(float deg) {
        float d = deg % 360F;
        if (d >= 180F) d -= 360F;
        if (d < -180F) d += 360F;
        return d;
    }
}
