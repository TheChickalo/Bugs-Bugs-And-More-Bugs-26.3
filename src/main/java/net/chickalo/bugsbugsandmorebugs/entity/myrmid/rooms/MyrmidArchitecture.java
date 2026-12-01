package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Regional architecture profiles (data/bugsbugsandmorebugs/myrmid_architecture/*.json). A profile is pure data:
 * materials, geometry, vegetation, lighting, tunnel and verticality rules and per-room arrangements, read by the
 * reference generator (scripts/myrmid/architecture.py) that bakes the room templates and settlements shipped with
 * the mod. The profile of a colony is fixed by its founding biome through the coloration mapping, so architecture
 * and Myrmid coloration always agree; nothing here affects recognition, which is culture-agnostic.
 */
public final class MyrmidArchitecture {
    private MyrmidArchitecture() {}

    private static final String ROOT = "/data/bugsbugsandmorebugs/myrmid_architecture/";
    /** Index = coloration palette index (0 Umber, 1 Red Clay, 2 Ochre, 3 Ash). */
    public static final List<String> IDS = List.of("umber", "red_clay", "ochre", "ash");

    public record Profile(String id, int paletteIndex, String name, Set<String> habitats) {}

    private static Map<String, Profile> profiles;

    public static synchronized Map<String, Profile> profiles() {
        if (profiles == null) {
            Map<String, Profile> out = new LinkedHashMap<>();
            for (String id : IDS) {
                try (InputStream in = MyrmidArchitecture.class.getResourceAsStream(ROOT + id + ".json")) {
                    if (in == null) continue;
                    JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    Set<String> habitats = new LinkedHashSet<>();
                    if (o.has("habitats")) for (JsonElement e : o.getAsJsonArray("habitats")) habitats.add(e.getAsString());
                    out.put(id, new Profile(id, o.get("palette_index").getAsInt(), o.get("name").getAsString(), habitats));
                } catch (Exception e) {
                    throw new IllegalStateException("Failed to load Myrmid architecture profile " + id, e);
                }
            }
            profiles = out;
        }
        return profiles;
    }

    public static String forPalette(int palette) {
        return palette >= 0 && palette < IDS.size() ? IDS.get(palette) : IDS.getFirst();
    }

    /** Palette (and therefore culture) for a founding biome: the profiles' habitat lists, else Umber. */
    public static OptionalInt paletteForBiome(String biome) {
        for (Profile p : profiles().values()) if (p.habitats().contains(biome)) return OptionalInt.of(p.paletteIndex());
        return OptionalInt.empty();
    }

    /** The culture a colony founded at {@code pos} would have. */
    public static String forPosition(ServerLevel level, BlockPos pos) {
        String biome = level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
        return forPalette(net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData.paletteForBiome(biome));
    }

    /** "auto" resolves from the biome at {@code pos}; otherwise the id must be one of {@link #IDS}. */
    public static Optional<String> resolve(String requested, ServerLevel level, BlockPos pos) {
        if (requested == null || requested.equals("auto")) return Optional.of(forPosition(level, pos));
        return IDS.contains(requested) ? Optional.of(requested) : Optional.empty();
    }
}
