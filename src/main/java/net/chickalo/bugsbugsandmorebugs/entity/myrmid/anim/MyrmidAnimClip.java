package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;

/** One baked animation clip: per-bone rotation/position keys, linear interpolation. */
public final class MyrmidAnimClip {
    public enum Loop { LOOP, ONCE, HOLD }

    public record Event(float time, String type, String id, String bone) {}

    static final class Track {
        final float[] times;
        final float[] values; // x,y,z interleaved

        Track(float[] times, float[] values) {
            this.times = times;
            this.values = values;
        }

        void sample(float t, float[] out) {
            int n = times.length;
            if (t <= times[0]) {
                out[0] = values[0]; out[1] = values[1]; out[2] = values[2];
                return;
            }
            if (t >= times[n - 1]) {
                int i = (n - 1) * 3;
                out[0] = values[i]; out[1] = values[i + 1]; out[2] = values[i + 2];
                return;
            }
            int lo = 0, hi = n - 1;
            while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (times[mid] <= t) lo = mid; else hi = mid;
            }
            float s = (t - times[lo]) / (times[hi] - times[lo]);
            int a = lo * 3, b = hi * 3;
            for (int k = 0; k < 3; k++) out[k] = values[a + k] + (values[b + k] - values[a + k]) * s;
        }
    }

    public final String name;
    public final float length;
    public final Loop loop;
    public final String layer;
    public final boolean distanceDriven;
    public final float cycleDistanceBlocks;
    public final boolean legsYieldToLocomotion;
    public final List<Event> events;
    final Map<String, Track> rotation;
    final Map<String, Track> position;

    MyrmidAnimClip(String name, float length, Loop loop, String layer, boolean distanceDriven, float cycleDistanceBlocks,
                   boolean legsYieldToLocomotion, List<Event> events, Map<String, Track> rotation, Map<String, Track> position) {
        this.name = name;
        this.length = length;
        this.loop = loop;
        this.layer = layer;
        this.distanceDriven = distanceDriven;
        this.cycleDistanceBlocks = cycleDistanceBlocks;
        this.legsYieldToLocomotion = legsYieldToLocomotion;
        this.events = Collections.unmodifiableList(events);
        this.rotation = rotation;
        this.position = position;
    }

    public float wrap(float t) {
        if (loop == Loop.LOOP) {
            float r = t % length;
            return r < 0 ? r + length : r;
        }
        return Mth.clamp(t, 0.0F, length);
    }

    static boolean isLeg(String bone) {
        return bone.contains("_leg_");
    }

    /** Gesture amplitude never scales the body or legs, so IK-planted feet stay planted. */
    static boolean amplitudeExempt(String bone) {
        return isLeg(bone) || bone.equals("body") || bone.equals("mesosoma");
    }

    /**
     * Blends this clip into the accumulator (bone -> [rx, ry, rz, px, py, pz]).
     * Override mode lerps toward the clip; additive mode adds weight * value.
     */
    public void blendInto(Map<String, float[]> acc, float time, float weight, boolean additive,
                          float legWeight, float amplitude, float headAmplitude) {
        if (weight <= 0.0F) return;
        float t = wrap(time);
        float[] v = new float[3];
        apply(acc, rotation, 0, t, v, weight, additive, legWeight, amplitude, headAmplitude);
        apply(acc, position, 3, t, v, weight, additive, legWeight, amplitude, headAmplitude);
    }

    private static void apply(Map<String, float[]> acc, Map<String, Track> tracks, int off, float t, float[] v,
                              float weight, boolean additive, float legWeight, float amplitude, float headAmplitude) {
        for (Map.Entry<String, Track> e : tracks.entrySet()) {
            String bone = e.getKey();
            float w = weight * (isLeg(bone) ? legWeight : 1.0F);
            if (w <= 0.0F) continue;
            e.getValue().sample(t, v);
            float scale = amplitudeExempt(bone) ? 1.0F : amplitude;
            if (off == 0 && bone.equals("head")) scale *= headAmplitude;
            float[] a = acc.computeIfAbsent(bone, k -> new float[6]);
            for (int k = 0; k < 3; k++) {
                float val = v[k] * scale;
                if (additive) a[off + k] += w * val;
                else a[off + k] += (val - a[off + k]) * w;
            }
        }
    }

    static Map<String, Track> newTrackMap() {
        return new HashMap<>();
    }
}
