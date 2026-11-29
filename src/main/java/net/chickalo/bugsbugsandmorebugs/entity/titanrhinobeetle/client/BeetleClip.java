package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.ModelPart;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A keyframe clip loaded from the Bedrock-format animation JSON exported by the Blockbench project
 * (assets/&lt;modid&gt;/animations/titan_rhino_beetle.animation.json). Self-contained: it does not
 * depend on vanilla's AnimationDefinition API, so it supports weighted (cross-faded) playback.
 *
 * <p>Value conventions are Bedrock's, which equal vanilla Java's KeyframeAnimations conventions:
 * rotation degrees are added to ModelPart x/y/zRot as-is, position (x, y, z) is added as (x, -y, z).
 * Interpolation mirrors vanilla (LINEAR / CATMULLROM with clamped neighbours).
 */
public final class BeetleClip {
    public enum Loop { LOOP, ONCE, HOLD }

    public record Playback(BeetleClip clip, float timeSeconds, float weight) {}

    private record Channel(float[] times, float[][] values, boolean catmull) {}

    private record Track(String bone, Channel rotation, Channel position) {}

    public final String name;
    public final float length;
    public final Loop loop;
    private final List<Track> tracks;
    /** Sound / particle markers: time (s) -> effect id. */
    public final List<Marker> markers;

    public record Marker(float time, String type, String effect) {}

    private BeetleClip(String name, float length, Loop loop, List<Track> tracks, List<Marker> markers) {
        this.name = name;
        this.length = length;
        this.loop = loop;
        this.tracks = tracks;
        this.markers = markers;
    }

    /** Adds weight * clip(t) onto the given parts. */
    public void apply(Map<String, ModelPart> parts, float t, float weight) {
        if (weight <= 0F) return;
        float time = loop == Loop.LOOP && length > 0F ? (float) (t - Math.floor(t / length) * length) : Math.min(t, length);
        float[] v = new float[3];
        for (Track tr : tracks) {
            ModelPart p = parts.get(tr.bone);
            if (p == null) continue;
            if (tr.rotation != null) {
                sample(tr.rotation, time, v);
                float k = weight * (float) (Math.PI / 180.0);
                p.xRot += v[0] * k;
                p.yRot += v[1] * k;
                p.zRot += v[2] * k;
            }
            if (tr.position != null) {
                sample(tr.position, time, v);
                p.x += v[0] * weight;
                p.y -= v[1] * weight;
                p.z += v[2] * weight;
            }
        }
    }

    public boolean isFinished(float t) {
        return loop == Loop.ONCE && t >= length;
    }

    private static void sample(Channel c, float t, float[] out) {
        int n = c.times.length;
        if (n == 1 || t <= c.times[0]) { copy(c.values[0], out); return; }
        if (t >= c.times[n - 1]) { copy(c.values[n - 1], out); return; }
        int i = 0;
        while (i < n - 1 && c.times[i + 1] <= t) i++;
        int j = Math.min(n - 1, i + 1);
        float a = j == i ? 0F : (t - c.times[i]) / (c.times[j] - c.times[i]);
        for (int k = 0; k < 3; k++) {
            float p1 = c.values[i][k], p2 = c.values[j][k];
            if (!c.catmull) {
                out[k] = p1 + (p2 - p1) * a;
            } else {
                float p0 = c.values[Math.max(0, i - 1)][k], p3 = c.values[Math.min(n - 1, j + 1)][k];
                out[k] = 0.5F * (2F * p1 + (p2 - p0) * a + (2F * p0 - 5F * p1 + 4F * p2 - p3) * a * a
                        + (3F * p1 - p0 - 3F * p2 + p3) * a * a * a);
            }
        }
    }

    private static void copy(float[] s, float[] d) { d[0] = s[0]; d[1] = s[1]; d[2] = s[2]; }

    // ------------------------------------------------------------------ loading

    /** Loads every clip in the file; keys are the rig ids, e.g. "rhino_beetle.walk". */
    public static Map<String, BeetleClip> load(InputStream in) {
        JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject anims = root.getAsJsonObject("animations");
        Map<String, BeetleClip> out = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : anims.entrySet()) {
            String id = e.getKey().startsWith("animation.") ? e.getKey().substring("animation.".length()) : e.getKey();
            JsonObject a = e.getValue().getAsJsonObject();
            float length = a.has("animation_length") ? a.get("animation_length").getAsFloat() : 0F;
            Loop loop = Loop.ONCE;
            if (a.has("loop")) {
                JsonElement l = a.get("loop");
                if (l.getAsJsonPrimitive().isBoolean()) loop = l.getAsBoolean() ? Loop.LOOP : Loop.ONCE;
                else if ("hold_on_last_frame".equals(l.getAsString())) loop = Loop.HOLD;
            }
            List<Track> tracks = new ArrayList<>();
            if (a.has("bones")) {
                for (Map.Entry<String, JsonElement> b : a.getAsJsonObject("bones").entrySet()) {
                    JsonObject bo = b.getValue().getAsJsonObject();
                    tracks.add(new Track(b.getKey(), channel(bo, "rotation"), channel(bo, "position")));
                }
            }
            List<Marker> markers = new ArrayList<>();
            markers(a, "sound_effects", "sound", markers);
            markers(a, "particle_effects", "particle", markers);
            out.put(id, new BeetleClip(id, length, loop, tracks, markers));
        }
        return out;
    }

    private static Channel channel(JsonObject bone, String key) {
        if (!bone.has(key)) return null;
        JsonElement el = bone.get(key);
        if (el.isJsonArray()) {
            return new Channel(new float[]{0F}, new float[][]{vec(el.getAsJsonArray())}, false);
        }
        JsonObject o = el.getAsJsonObject();
        List<Map.Entry<String, JsonElement>> keys = new ArrayList<>(o.entrySet());
        keys.sort((x, y) -> Float.compare(Float.parseFloat(x.getKey()), Float.parseFloat(y.getKey())));
        float[] times = new float[keys.size()];
        float[][] vals = new float[keys.size()][];
        boolean catmull = false;
        for (int i = 0; i < keys.size(); i++) {
            times[i] = Float.parseFloat(keys.get(i).getKey());
            JsonElement v = keys.get(i).getValue();
            if (v.isJsonArray()) {
                vals[i] = vec(v.getAsJsonArray());
            } else {
                JsonObject kf = v.getAsJsonObject();
                vals[i] = vec(kf.getAsJsonArray(kf.has("post") ? "post" : "pre"));
                if (kf.has("lerp_mode") && "catmullrom".equals(kf.get("lerp_mode").getAsString())) catmull = true;
            }
        }
        return new Channel(times, vals, catmull);
    }

    private static float[] vec(JsonArray a) {
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static void markers(JsonObject a, String key, String type, List<Marker> out) {
        if (!a.has(key)) return;
        for (Map.Entry<String, JsonElement> e : a.getAsJsonObject(key).entrySet()) {
            float t = Float.parseFloat(e.getKey());
            JsonElement v = e.getValue();
            if (v.isJsonArray()) {
                for (JsonElement x : v.getAsJsonArray()) out.add(new Marker(t, type, x.getAsJsonObject().get("effect").getAsString()));
            } else {
                out.add(new Marker(t, type, v.getAsJsonObject().get("effect").getAsString()));
            }
        }
        out.sort((x, y) -> Float.compare(x.time(), y.time()));
    }
}
