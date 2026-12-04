package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Dimension-local persistent registry. Colony identity never depends on palette. */
public final class MyrmidColonyData extends SavedData {
    public static final int JOIN_RADIUS = 16, HOME_RADIUS = 32;
    private static final int REPUTATION_LIMIT = 128;
    public record Colony(String id, BlockPos anchor, String foundingBiome, int palette,
                         Map<String, Integer> reputation) {
        static final Codec<Colony> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(Colony::id),
            BlockPos.CODEC.fieldOf("anchor").forGetter(Colony::anchor),
            Codec.STRING.fieldOf("founding_biome").forGetter(Colony::foundingBiome),
            Codec.INT.fieldOf("palette").forGetter(Colony::palette),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("reputation", Map.of()).forGetter(Colony::reputation)
        ).apply(i, Colony::new));
        public Colony {
            anchor = anchor.immutable();
            palette = Math.clamp(palette, 0, 3);
            reputation = new LinkedHashMap<>(reputation);
        }
        public int reputationOf(UUID player) {
            return Math.clamp(reputation.getOrDefault(player.toString(), 0), -100, 100);
        }
    }
    private final Map<String, Colony> colonies = new HashMap<>();
    private final MyrmidRooms rooms = new MyrmidRooms();
    public MyrmidRooms rooms() { return rooms; }
    public java.util.Collection<Colony> all() { return colonies.values(); }
    /**
     * Whether this position lies in this colony's territory and no nearer colony also covers it. Territory is now
     * the physical network (Scentstone plus every connected Scentnode), not one fixed HOME_RADIUS around the anchor;
     * see {@link MyrmidNetwork}. A level is required to look the network up, so callers without one (older, purely
     * data-driven call sites) fall back to the legacy fixed-radius check as a safe default.
     */
    public boolean ownsFixture(ServerLevel level, Colony colony, BlockPos pos) {
        MyrmidNetwork net = MyrmidNetwork.get(level);
        if (!net.inTerritory(colony, pos)) return false;
        Colony nearest = net.owner(this, pos);
        return nearest != null && nearest.id().equals(colony.id());
    }
    /** Legacy fixed-radius fallback (used only when no level is available to query the network). */
    public boolean ownsFixture(Colony colony, BlockPos pos) {
        double distance = colony.anchor().distSqr(pos);
        if (distance > HOME_RADIUS * HOME_RADIUS) return false;
        for (Colony other : colonies.values()) {
            if (other == colony) continue;
            double otherDistance = other.anchor().distSqr(pos);
            if (otherDistance < distance || (otherDistance == distance && other.id().compareTo(colony.id()) < 0)) return false;
        }
        return true;
    }
    /** The colony whose territory owns this position (network-aware), or null. */
    public Colony owner(ServerLevel level, BlockPos pos) {
        return MyrmidNetwork.get(level).owner(this, pos);
    }
    /** The colony whose home range owns this position (legacy fixed-radius anchor distance), or null. */
    public Colony owner(BlockPos pos) {
        for (Colony c : colonies.values()) if (ownsFixture(c, pos)) return c;
        return null;
    }
    private final Map<BlockPos, String> anchors = new HashMap<>();
    private static final Codec<MyrmidColonyData> CODEC = Colony.CODEC.listOf().xmap(MyrmidColonyData::new,
        data -> new ArrayList<>(data.colonies.values()));
    private static final SavedDataType<MyrmidColonyData> TYPE = new SavedDataType<>(
        MyrmidContent.id("myrmid_colonies"), MyrmidColonyData::new, CODEC, null);
    public MyrmidColonyData() {}
    private MyrmidColonyData(List<Colony> saved) {
        for (Colony colony : saved) {
            if (colonies.containsKey(colony.id()) || anchors.containsKey(colony.anchor())) continue;
            colonies.put(colony.id(), colony);
            anchors.put(colony.anchor(), colony.id());
        }
    }
    public static MyrmidColonyData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }
    public Colony byId(String id) { return colonies.get(id); }
    public Colony at(BlockPos pos) { return colonies.get(anchors.get(pos)); }
    public Colony establish(ServerLevel level, BlockPos pos) {
        return establish(level,pos,-1);
    }
    /** Explicit palette is used by natural generation; manual founding keeps the biome default. */
    public Colony establish(ServerLevel level, BlockPos pos,int palette) {
        Colony existing = at(pos);
        if (existing != null) return existing;
        String biome = level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
        Colony colony = new Colony(UUID.randomUUID().toString(), pos, biome, palette<0?paletteFor(biome):palette, Map.of());
        colonies.put(colony.id(), colony);
        anchors.put(colony.anchor(), colony.id());
        setDirty();
        return colony;
    }
    static int paletteFor(String biome) { return paletteForBiome(biome); }
    /**
     * Coloration palette (and architectural culture) for a founding biome. The architecture profiles' habitat lists
     * are authoritative; the switch is the fallback if the data could not be read.
     */
    public static int paletteForBiome(String biome) {
        java.util.OptionalInt fromData = net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidArchitecture.paletteForBiome(biome);
        if (fromData.isPresent()) return fromData.getAsInt();
        return switch (biome) {
            case "bugsbugsandmorebugs:limestone_terraces", "bugsbugsandmorebugs:limestone_scrubland",
                 "bugsbugsandmorebugs:highland_karst", "bugsbugsandmorebugs:stone_forest" -> 2;
            case "bugsbugsandmorebugs:volcanic_peak", "bugsbugsandmorebugs:ashen_foothills",
                 "bugsbugsandmorebugs:rhyolite_caverns" -> 1;
            case "bugsbugsandmorebugs:mineral_galleries", "bugsbugsandmorebugs:stillwater_caverns",
                 "bugsbugsandmorebugs:schist_chasms", "bugsbugsandmorebugs:glowworm_caverns" -> 3;
            default -> 0;
        };
    }
    public void remove(BlockPos pos) {
        String id = anchors.remove(pos);
        if (id != null) { colonies.remove(id); rooms.remove(id); setDirty(); }
    }
    /** Removes a colony and its persisted rooms. Its Scentnodes are never silently handed to another colony: they
     * become ABANDONED and stay that way, keeping their old colony id for reference. */
    public void remove(ServerLevel level, BlockPos pos) {
        String id = anchors.get(pos);
        remove(pos);
        if (id != null) {
            rooms.remove(level, id);
            MyrmidNetwork.get(level).abandon(id);
        }
    }
    /** An unloaded anchor is not evidence of destruction. Never force-load chunks. */
    public Colony validate(ServerLevel level, String id) {
        Colony colony = byId(id);
        if (colony != null && level.isLoaded(colony.anchor())
                && !(level.getBlockState(colony.anchor()).getBlock() instanceof MyrmidColonyBlocks.Scentstone)) {
            remove(level, colony.anchor());
            return null;
        }
        return colony;
    }
    /** Recruiting colony at pos (network-aware: the union of every connected element's recruitment radius, not one
     * fixed JOIN_RADIUS around a single anchor). Prefer this over {@link #nearest} wherever a level is on hand. */
    public Colony recruiterAt(ServerLevel level, BlockPos pos) {
        return MyrmidNetwork.get(level).recruiter(this, pos);
    }
    public Colony nearest(ServerLevel level, BlockPos pos) {
        Colony best = null;
        double bestDistance = JOIN_RADIUS * JOIN_RADIUS;
        // Snapshot because validation can remove stale anchors.
        for (Colony c : new ArrayList<>(colonies.values())) {
            double distance = c.anchor().distSqr(pos);
            if (distance > bestDistance || !level.isLoaded(c.anchor())) continue;
            if (validate(level, c.id()) == null) continue;
            if (best == null || distance < bestDistance || c.id().compareTo(best.id()) < 0) {
                best = c; bestDistance = distance;
            }
        }
        return best;
    }
    public void changeReputation(Colony colony, UUID player, int delta) {
        if (colony == null || colonies.get(colony.id()) != colony) return;
        String key = player.toString();
        int value = Math.clamp(colony.reputationOf(player) + delta, -100, 100);
        colony.reputation().remove(key);
        if (value != 0) colony.reputation().put(key, value);
        while (colony.reputation().size() > REPUTATION_LIMIT)
            colony.reputation().remove(colony.reputation().keySet().iterator().next());
        setDirty();
    }
}
