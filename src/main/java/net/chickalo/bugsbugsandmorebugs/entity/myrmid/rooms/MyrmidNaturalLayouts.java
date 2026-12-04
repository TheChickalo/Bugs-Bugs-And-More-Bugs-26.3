package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Separate loader for natural placement; does not change the manual placement path. */
public final class MyrmidNaturalLayouts {
    private MyrmidNaturalLayouts() {}
    private static final String ROOT = "/data/bugsbugsandmorebugs/myrmid_settlement/";
    private static final Map<String, MyrmidNaturalLayout> CACHE = new ConcurrentHashMap<>();

    /** Immutable plans can safely be shared by generation threads. At most 16 plans are cached. */
    public static MyrmidNaturalLayout get(String culture, String size) {
        if (!MyrmidNaturalLayout.CULTURES.contains(culture) || !MyrmidNaturalLayout.SIZES.contains(size))
            throw new IllegalArgumentException("Unknown settlement variant");
        return CACHE.computeIfAbsent(culture + "_" + size, MyrmidNaturalLayouts::load);
    }

    private static MyrmidNaturalLayout load(String name) {
        try (InputStream in = MyrmidNaturalLayouts.class.getResourceAsStream(ROOT + name + ".json")) {
            if (in == null) throw new IllegalStateException("Missing baked layout " + name);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!name.equals(root.get("culture").getAsString() + "_" + root.get("size").getAsString()))
                throw new IllegalStateException("Mismatched baked layout identity " + name);
            var entrance = root.getAsJsonArray("entrance");
            if (entrance.size() != 3 || entrance.get(0).getAsInt() != 0
                    || entrance.get(1).getAsInt() != 0 || entrance.get(2).getAsInt() != 0)
                throw new IllegalStateException("Baked layout must be entrance-relative: " + name);
            List<String> palette = new ArrayList<>();
            for (JsonElement state : root.getAsJsonArray("palette")) palette.add(state.getAsString());
            List<MyrmidNaturalLayout.Run> runs = new ArrayList<>();
            for (JsonElement row : root.getAsJsonArray("runs")) {
                var r = row.getAsJsonArray();
                if (r.size() != 5) throw new IllegalStateException("Invalid baked row " + name);
                runs.add(new MyrmidNaturalLayout.Run(r.get(0).getAsInt(), r.get(1).getAsInt(),
                        r.get(2).getAsInt(), r.get(3).getAsInt(), r.get(4).getAsInt()));
            }
            return new MyrmidNaturalLayout(palette, runs);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load natural Myrmid layout " + name, e);
        }
    }
}
