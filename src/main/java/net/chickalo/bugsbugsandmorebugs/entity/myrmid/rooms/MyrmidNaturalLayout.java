package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable, world-independent placement plan for a baked Myrmid layout.
 * Pre-indexes rows into 16x16 relative tiles. A world chunk query reads at
 * most four tiles, even when the entrance is not chunk-aligned.
 * No level, chunk, entity, or registry access is performed here.
 */
public final class MyrmidNaturalLayout {
    public static final int MIN_SETTLEMENT_Y = -57;
    public static final List<String> CULTURES = List.of("umber", "red_clay", "ochre", "ash");
    public static final List<String> SIZES = List.of("small", "established", "large", "grand");

    public record Run(int y, int z, int x, int length, int paletteIndex) {
        public Run {
            if (length <= 0 || paletteIndex < 0) throw new IllegalArgumentException("Invalid row run");
            Math.addExact(x, length - 1);
        }
        public int lastX() { return x + length - 1; }
    }

    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}
    public enum MarkerKind { SCENTSTONE, SCENTNODE, SUPPLY_CRATE }
    public record Marker(int x, int y, int z, MarkerKind kind) {}
    private record Tile(int x, int z) {}

    private final List<String> palette;
    private final Map<Tile, List<Run>> tiles;
    private final List<Marker> markers;
    private final Bounds bounds;
    private final long blockCount;

    public MyrmidNaturalLayout(List<String> palette, List<Run> runs) {
        this.palette = List.copyOf(palette);
        if (this.palette.isEmpty() || runs.isEmpty()) throw new IllegalArgumentException("Empty layout");
        Map<Tile, List<Run>> index = new HashMap<>();
        List<Marker> found = new ArrayList<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        long count = 0;
        for (Run r : runs) {
            if (r.paletteIndex() >= this.palette.size()) throw new IllegalArgumentException("Unknown palette index");
            minX = Math.min(minX, r.x()); minY = Math.min(minY, r.y()); minZ = Math.min(minZ, r.z());
            maxX = Math.max(maxX, r.lastX()); maxY = Math.max(maxY, r.y()); maxZ = Math.max(maxZ, r.z());
            count = Math.addExact(count, r.length());
            int zTile = Math.floorDiv(r.z(), 16);
            long end = (long) r.lastX() + 1;
            for (long start = r.x(); start < end;) {
                int tileX = Math.floorDiv((int) start, 16);
                long stop = Math.min(end, ((long) tileX + 1) * 16);
                Run split = new Run(r.y(), r.z(), (int) start, (int) (stop - start), r.paletteIndex());
                index.computeIfAbsent(new Tile(tileX, zTile), ignored -> new ArrayList<>()).add(split);
                start = stop;
            }
            MarkerKind kind = markerKind(this.palette.get(r.paletteIndex()));
            if (kind != null) {
                for (long x = r.x(); x < end; x++)
                    found.add(new Marker((int) x, r.y(), r.z(), kind));
            }
        }
        if (found.stream().filter(m -> m.kind() == MarkerKind.SCENTSTONE).count() != 1)
            throw new IllegalArgumentException("Expected exactly one Scentstone");
        // Verify disjoint runs within each tile; sort once, never on placement.
        for (List<Run> tile : index.values()) {
            tile.sort(java.util.Comparator.comparingInt(Run::y).thenComparingInt(Run::z).thenComparingInt(Run::x));
            Run previous = null;
            for (Run current : tile) {
                if (previous != null && previous.y() == current.y() && previous.z() == current.z()
                        && previous.lastX() >= current.x())
                    throw new IllegalArgumentException("Overlapping layout rows");
                previous = current;
            }
        }
        index.replaceAll((ignored, value) -> List.copyOf(value));
        this.tiles = Map.copyOf(index);
        this.markers = List.copyOf(found);
        this.bounds = new Bounds(minX, minY, minZ, maxX, maxY, maxZ);
        this.blockCount = count;
    }

    public Bounds bounds() { return bounds; }
    public List<Marker> markers() { return markers; }
    public long blockCount() { return blockCount; }
    public List<String> palette() { return palette; }

    /** Never place a live Scentstone or registered Scentnode during world generation. */
    public String placementState(int paletteIndex) {
        String state = palette.get(paletteIndex);
        MarkerKind kind = markerKind(state);
        if (kind == MarkerKind.SCENTSTONE) return "bugsbugsandmorebugs:scentstone[state=inactive]";
        if (kind == MarkerKind.SCENTNODE) return "bugsbugsandmorebugs:scentnode[state=unregistered]";
        return state;
    }

    private static MarkerKind markerKind(String state) {
        String block = state.split("\\[", 2)[0];
        return switch (block) {
            case "bugsbugsandmorebugs:scentstone" -> MarkerKind.SCENTSTONE;
            case "bugsbugsandmorebugs:scentnode" -> MarkerKind.SCENTNODE;
            case "bugsbugsandmorebugs:supply_crate" -> MarkerKind.SUPPLY_CRATE;
            default -> null;
        };
    }

    /** Bounds apply to every size and use the existing settlement protection floor. */
    public boolean fitsHeight(int entranceY, int worldMinY, int worldMaxYExclusive) {
        return (long) entranceY + bounds.minY() >= Math.max(MIN_SETTLEMENT_Y, worldMinY)
                && (long) entranceY + bounds.maxY() < worldMaxYExclusive;
    }

    /**
     * Absolute world-space rows, clipped to the requested chunk; no calls to
     * neighboring chunks. Return value is immutable. The caller must place
     * only these rows and perform activation separately when safe.
     */
    public List<Run> runsForChunk(int chunkX, int chunkZ, int entranceX, int entranceY, int entranceZ) {
        int worldX = Math.multiplyExact(chunkX, 16), worldZ = Math.multiplyExact(chunkZ, 16);
        int x0 = Math.subtractExact(worldX, entranceX), z0 = Math.subtractExact(worldZ, entranceZ);
        int x1 = Math.addExact(x0, 15), z1 = Math.addExact(z0, 15);
        if (x1 < bounds.minX() || x0 > bounds.maxX() || z1 < bounds.minZ() || z0 > bounds.maxZ())
            return List.of();
        List<Run> result = new ArrayList<>();
        for (int tz = Math.floorDiv(z0, 16); tz <= Math.floorDiv(z1, 16); tz++) {
            for (int tx = Math.floorDiv(x0, 16); tx <= Math.floorDiv(x1, 16); tx++) {
                for (Run r : tiles.getOrDefault(new Tile(tx, tz), List.of())) {
                    if (r.z() < z0 || r.z() > z1) continue;
                    int start = Math.max(x0, r.x()), end = Math.min(x1, r.lastX());
                    if (start <= end) result.add(new Run(Math.addExact(entranceY, r.y()),
                            Math.addExact(entranceZ, r.z()), Math.addExact(entranceX, start),
                            end - start + 1, r.paletteIndex()));
                }
            }
        }
        return List.copyOf(result);
    }

    /** 65% small, 27% established, 7.5% large, 0.5% grand before terrain rejection. */
    public static String sizeForRoll(int roll) {
        if (roll < 0 || roll >= 1000) throw new IllegalArgumentException("Roll must be in [0,1000)");
        return roll < 650 ? "small" : roll < 920 ? "established" : roll < 995 ? "large" : "grand";
    }

    /**
     * A caller supplies the preferred culture from existing habitat/geology data.
     * Preferred culture receives 70%, every other culture 10%. Seeded rolls
     * must come from the structure start's random source, not a global RNG.
     */
    public static String cultureForRoll(String preferred, int roll) {
        Objects.requireNonNull(preferred);
        if (!CULTURES.contains(preferred) || roll < 0 || roll >= 10)
            throw new IllegalArgumentException("Invalid culture or roll");
        if (roll < 7) return preferred;
        int offset = roll - 7;
        for (String culture : CULTURES)
            if (!culture.equals(preferred) && offset-- == 0) return culture;
        throw new AssertionError("Missing culture");
    }
}
