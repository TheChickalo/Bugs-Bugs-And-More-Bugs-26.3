package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the baked clips from the mod jar (assets/bugsbugsandmorebugs/animations/myrmid_worker.animations.json).
 * Read straight from the classpath, so it is independent of resource-manager API changes.
 */
public final class MyrmidAnimLibrary {
    public static final String RESOURCE = "/assets/bugsbugsandmorebugs/animations/myrmid_worker.animations.json";
    private static volatile Map<String, MyrmidAnimClip> clips;

    private MyrmidAnimLibrary() {}

    public static MyrmidAnimClip get(String name) {
        Map<String, MyrmidAnimClip> c = clips;
        if (c == null) c = reload();
        MyrmidAnimClip clip = c.get(name);
        if (clip == null) throw new IllegalArgumentException("Unknown Myrmid animation: " + name);
        return clip;
    }

    public static boolean has(String name) {
        Map<String, MyrmidAnimClip> c = clips;
        if (c == null) c = reload();
        return c.containsKey(name);
    }

    public static synchronized Map<String, MyrmidAnimClip> reload() {
        try (InputStream in = MyrmidAnimLibrary.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("Missing " + RESOURCE);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, MyrmidAnimClip> out = new HashMap<>();
            for (Map.Entry<String, JsonElement> ce : root.getAsJsonObject("clips").entrySet()) {
                out.put(ce.getKey(), parse(ce.getKey(), ce.getValue().getAsJsonObject()));
            }
            clips = out;
            return out;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load Myrmid animations", e);
        }
    }

    private static MyrmidAnimClip parse(String name, JsonObject o) {
        float length = o.get("length").getAsFloat();
        MyrmidAnimClip.Loop loop = switch (o.get("loop").getAsString()) {
            case "loop" -> MyrmidAnimClip.Loop.LOOP;
            case "hold" -> MyrmidAnimClip.Loop.HOLD;
            default -> MyrmidAnimClip.Loop.ONCE;
        };
        String layer = o.has("layer") ? o.get("layer").getAsString() : "action";
        boolean distance = o.has("drive") && "distance".equals(o.get("drive").getAsString());
        float cycle = o.has("cycle_distance_blocks") ? o.get("cycle_distance_blocks").getAsFloat() : 1.0F;
        boolean legsYield = !o.has("legs_yield_to_locomotion") || o.get("legs_yield_to_locomotion").getAsBoolean();
        List<MyrmidAnimClip.Event> events = new ArrayList<>();
        if (o.has("events")) {
            for (JsonElement ee : o.getAsJsonArray("events")) {
                JsonObject e = ee.getAsJsonObject();
                events.add(new MyrmidAnimClip.Event(e.get("t").getAsFloat(), e.get("type").getAsString(),
                        e.get("id").getAsString(), e.has("bone") ? e.get("bone").getAsString() : null));
            }
        }
        Map<String, MyrmidAnimClip.Track> rot = MyrmidAnimClip.newTrackMap();
        Map<String, MyrmidAnimClip.Track> pos = MyrmidAnimClip.newTrackMap();
        for (Map.Entry<String, JsonElement> be : o.getAsJsonObject("tracks").entrySet()) {
            JsonObject chans = be.getValue().getAsJsonObject();
            if (chans.has("rotation")) rot.put(be.getKey(), track(chans.getAsJsonArray("rotation")));
            if (chans.has("position")) pos.put(be.getKey(), track(chans.getAsJsonArray("position")));
        }
        return new MyrmidAnimClip(name, length, loop, layer, distance, cycle, legsYield, events, rot, pos);
    }

    private static MyrmidAnimClip.Track track(JsonArray keys) {
        float[] t = new float[keys.size()];
        float[] v = new float[keys.size() * 3];
        for (int i = 0; i < keys.size(); i++) {
            JsonArray k = keys.get(i).getAsJsonArray();
            t[i] = k.get(0).getAsFloat();
            JsonArray xyz = k.get(1).getAsJsonArray();
            v[i * 3] = xyz.get(0).getAsFloat();
            v[i * 3 + 1] = xyz.get(1).getAsFloat();
            v[i * 3 + 2] = xyz.get(2).getAsFloat();
        }
        return new MyrmidAnimClip.Track(t, v);
    }
}
