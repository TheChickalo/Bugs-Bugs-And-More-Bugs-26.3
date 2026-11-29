package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Bounded recent individual memories; colony-wide reputation is intentionally separate. */
final class MyrmidMemory {
    private static final int LIMIT = 12;
    private final LinkedHashMap<UUID, Integer> entries = new LinkedHashMap<>();
    int get(UUID id) { return entries.getOrDefault(id, 0); }
    void change(UUID id, int delta) {
        set(id, get(id) + delta);
    }
    void set(UUID id, int score) {
        entries.remove(id);
        entries.put(id, Math.clamp(score, -100, 100));
        if (entries.size() > LIMIT) entries.remove(entries.keySet().iterator().next());
    }
    void save(ValueOutput out, String prefix) {
        int i = 0;
        for (Map.Entry<UUID, Integer> e : entries.entrySet()) {
            out.putString(prefix + "Id" + i, e.getKey().toString());
            out.putInt(prefix + "Score" + i, e.getValue());
            i++;
        }
    }
    void load(ValueInput in, String prefix) {
        entries.clear();
        for (int i = 0; i < LIMIT; i++) {
            String id = in.read(prefix + "Id" + i, Codec.STRING).orElse("");
            try {
                entries.put(UUID.fromString(id), Math.clamp(in.getIntOr(prefix + "Score" + i, 0), -100, 100));
            } catch (IllegalArgumentException ignored) { }
        }
    }
}
