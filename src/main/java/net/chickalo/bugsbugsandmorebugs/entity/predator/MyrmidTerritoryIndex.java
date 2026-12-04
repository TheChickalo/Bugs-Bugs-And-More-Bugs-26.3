package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidWorkerEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodEntity;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Cheap, scoped lookup of OCCUPIED Myrmid settlements for spawn suppression and predator behaviour.
 *
 * Territory comes from the existing network API: a colony's territory is the union of {@link MyrmidNetwork#covers}
 * cylinders around its anchor and every ACTIVE connected Scentnode ({@link MyrmidNetwork#elements}). Abandoned
 * colonies are removed from {@link MyrmidColonyData} and their nodes become ABANDONED, so ruins never suppress anything.
 * A colony only counts as occupied while living Myrmid workers or brood are present near one of its elements
 * (re-checked at most every 30 s per colony), so an empty but un-destroyed settlement stops protecting itself.
 *
 * Cost: elements are bucketed into 64-block cells, rebuilt at most every 10 s per level. A query is one hash lookup
 * plus a handful of cylinder checks - never a scan of every colony per spawn attempt. Only the Elsewhere is indexed.
 */
public final class MyrmidTerritoryIndex {
    private MyrmidTerritoryIndex() {}

    private static final int CELL = 64, REBUILD_TICKS = 200, OCCUPANCY_TICKS = 600, OCCUPANT_SEARCH = 48;

    private record Element(BlockPos pos, String colonyId) {}
    private static final class Snapshot {
        long builtAt = Long.MIN_VALUE;
        final Map<Long, List<Element>> cells = new HashMap<>();
        final Map<String, List<BlockPos>> colonyElements = new HashMap<>();
        final Map<String, long[]> occupancy = new HashMap<>(); // colonyId -> {checkedAt, occupied ? 1 : 0}
    }
    private static final Map<ServerLevel, Snapshot> SNAPSHOTS = new WeakHashMap<>();

    private static long cell(int x, int z) { return ((long) Math.floorDiv(x, CELL) << 32) ^ (Math.floorDiv(z, CELL) & 0xffffffffL); }

    public static boolean indexed(ServerLevel level) { return level.dimension().equals(ModDimensions.ELSEWHEREDIM_LEVEL_KEY); }

    private static Snapshot snapshot(ServerLevel level) {
        Snapshot s = SNAPSHOTS.computeIfAbsent(level, l -> new Snapshot());
        long now = level.getGameTime();
        if (s.builtAt != Long.MIN_VALUE && now - s.builtAt < REBUILD_TICKS) return s;
        s.builtAt = now;
        s.cells.clear();
        s.colonyElements.clear();
        MyrmidColonyData data = MyrmidColonyData.get(level);
        MyrmidNetwork network = MyrmidNetwork.get(level);
        int reach = MyrmidNetwork.R + PredatorTuning.MYRMID_BUFFER;
        for (MyrmidColonyData.Colony colony : data.all()) {
            List<BlockPos> elements = network.elements(colony);
            s.colonyElements.put(colony.id(), elements);
            for (BlockPos e : elements) {
                for (int cx = Math.floorDiv(e.getX() - reach, CELL); cx <= Math.floorDiv(e.getX() + reach, CELL); cx++)
                    for (int cz = Math.floorDiv(e.getZ() - reach, CELL); cz <= Math.floorDiv(e.getZ() + reach, CELL); cz++)
                        s.cells.computeIfAbsent(((long) cx << 32) ^ (cz & 0xffffffffL), k -> new ArrayList<>()).add(new Element(e, colony.id()));
            }
        }
        s.occupancy.keySet().retainAll(s.colonyElements.keySet());
        return s;
    }

    private static boolean occupied(ServerLevel level, Snapshot s, String colonyId) {
        long now = level.getGameTime();
        long[] entry = s.occupancy.get(colonyId);
        if (entry != null && now - entry[0] < OCCUPANCY_TICKS) return entry[1] == 1;
        boolean found = false;
        for (BlockPos e : s.colonyElements.getOrDefault(colonyId, List.of())) {
            AABB box = new AABB(e).inflate(OCCUPANT_SEARCH, MyrmidNetwork.V * 0.5, OCCUPANT_SEARCH);
            if (!level.getEntitiesOfClass(Entity.class, box, x -> x.isAlive() && (x instanceof MyrmidWorkerEntity worker && worker.colonyId().equals(colonyId) || x instanceof MyrmidBroodEntity)).isEmpty()) {
                found = true;
                break;
            }
        }
        s.occupancy.put(colonyId, new long[]{now, found ? 1 : 0});
        return found;
    }

    /**
     * Id of an occupied colony whose territory (plus {@code buffer} blocks) covers {@code pos}, or null.
     * Always null outside the Elsewhere.
     */
    public static @Nullable String occupiedColonyAt(ServerLevel level, BlockPos pos, int buffer) {
        if (!indexed(level)) return null;
        Snapshot s = snapshot(level);
        List<Element> candidates = s.cells.get(cell(pos.getX(), pos.getZ()));
        if (candidates == null) return null;
        for (Element e : candidates) {
            if (MyrmidNetwork.covers(e.pos(), pos, MyrmidNetwork.R + buffer, MyrmidNetwork.V + buffer) && occupied(level, s, e.colonyId())) {
                return e.colonyId();
            }
        }
        return null;
    }

    /** Nearest element of the given colony (to walk away from). */
    public static @Nullable BlockPos nearestElement(ServerLevel level, String colonyId, BlockPos pos) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos e : snapshot(level).colonyElements.getOrDefault(colonyId, List.of())) {
            double d = e.distSqr(pos);
            if (d < bestD) { bestD = d; best = e; }
        }
        return best;
    }
}
