package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.*;
import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.*;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidChamberAnalyzer.Status;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/**
 * Server-side room recognition scheduler for each colony. Recognition logic lives in
 * {@link MyrmidChamberAnalyzer}; results persist in {@link MyrmidRoomData}. Generated and player-built rooms go
 * through exactly the same path.
 *
 * <p>Work per colony is bounded and spread over ticks (one step per {@link #STEP_TICKS} ticks, only while the
 * colony has loaded workers or a player inspects it):
 * <ol>
 *   <li><b>Dirty fixtures</b> (placed/broken functional blocks, reported by the blocks themselves) are re-evaluated
 *       first, one chamber per step, so changes show up within a second.</li>
 *   <li><b>Sweep</b>: one x-plane of the colony's home sphere per step finds functional blocks (only loaded chunks).</li>
 *   <li><b>Analysis</b>: one chamber per step; every fixture a chamber covers is skipped for the rest of the pass.</li>
 *   <li><b>Commit</b>, then wait {@link #REFRESH_TICKS} before the next pass (catches wall changes and forage).</li>
 * </ol>
 * Rooms that could not be evaluated because of unloaded chunks keep their previous persisted state.
 */
public final class MyrmidRooms {
    public static final int STEP_TICKS = 5, REFRESH_TICKS = 600, MAX_FIXTURES_PER_KIND = 512;
    // Each element (anchor or connected Scentnode) gets its own bounded cylinder: horizontal radius R, vertical
    // range V - these match MyrmidNetwork's territory coverage exactly, so a surveyed colony never outgrows what
    // its network actually owns. Horizontal and vertical are separate so a tall, multilevel settlement doesn't
    // need an enormous spherical scan to reach every storey.
    private static final int R = MyrmidNetwork.R, V = MyrmidNetwork.V;

    private final Map<String, Pass> passes = new HashMap<>();
    /** Last analysis status per fixture position, for debugging and player feedback. */
    private final Map<Long, Status> diagnostics = new HashMap<>();

    private static final class Pass {
        List<BlockPos> elements = List.of();  // anchor + connected Scentnodes, snapshotted at restart()
        int elemIdx = 0, x = -R;
        long nextStep, nextRefresh;
        boolean sweeping = true, everCompleted, truncated;
        final Map<MyrmidRoomType, Integer> perKind = new HashMap<>();
        final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        final Set<Long> done = new HashSet<>();
        final List<MyrmidRoom> found = new ArrayList<>();
        final Set<Long> deferred = new HashSet<>();
        final LinkedHashSet<Long> dirty = new LinkedHashSet<>();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Public API for AI and other systems
    // ---------------------------------------------------------------------------------------------------------
    public List<MyrmidRoom> rooms(ServerLevel level, String colony) {
        return MyrmidRoomData.get(level).rooms(colony);
    }

    public List<MyrmidRoom> rooms(ServerLevel level, String colony, MyrmidRoomType type) {
        return rooms(level, colony).stream().filter(r -> r.type().equals(type.id())).toList();
    }

    public Optional<MyrmidRoom> nearest(ServerLevel level, String colony, MyrmidRoomType type, BlockPos from) {
        return rooms(level, colony, type).stream().min(Comparator.comparingDouble(r -> r.center().distSqr(from)));
    }

    public Optional<MyrmidRoom> roomOf(ServerLevel level, String colony, BlockPos fixture) {
        return MyrmidRoomData.get(level).byFixture(colony, fixture);
    }

    public Optional<MyrmidRoom> roomAt(ServerLevel level, String colony, BlockPos pos) {
        return rooms(level, colony).stream().filter(r -> r.contains(pos))
            .min(Comparator.comparingDouble(r -> r.center().distSqr(pos)));
    }

    public static Optional<BlockPos> nearestInteraction(MyrmidRoom room, BlockPos from) {
        return room.interactions().stream().min(Comparator.comparingDouble(p -> p.distSqr(from)));
    }

    /** Live occupancy: colony workers (or brood / aphids for nurseries / pastures) inside the chamber bounds. */
    public static int occupancy(ServerLevel level, MyrmidRoom room) {
        AABB box = new AABB(room.min().getX(), room.min().getY(), room.min().getZ(),
            room.max().getX() + 1, room.max().getY() + 2, room.max().getZ() + 1);
        if (room.type().equals(MyrmidRoomTypes.NURSERY.id()))
            return level.getEntitiesOfClass(MyrmidBroodEntity.class, box, e -> e.isAlive()).size();
        if (room.type().equals(MyrmidRoomTypes.APHID_PASTURE.id()))
            return level.getEntitiesOfClass(AphidEntity.class, box, e -> e.isAlive()).size();
        return level.getEntitiesOfClass(MyrmidWorkerEntity.class, box,
            e -> e.isAlive() && room.colony().equals(e.colonyId())).size();
    }

    public Status diagnostic(BlockPos fixture) { return diagnostics.get(fixture.asLong()); }

    public String summary(ServerLevel level, String colony) {
        Pass pass = passes.get(colony);
        List<MyrmidRoom> rooms = rooms(level, colony);
        if (rooms.isEmpty() && (pass == null || !pass.everCompleted)) return "Rooms: surveying";
        StringJoiner out = new StringJoiner(", ", "Rooms: ", pass != null && pass.truncated ? " (fixture limit reached)" : "");
        for (MyrmidRoomType t : MyrmidRoomTypes.ALL) {
            List<MyrmidRoom> of = rooms.stream().filter(r -> r.type().equals(t.id())).toList();
            if (!of.isEmpty()) out.add(t.displayName() + " " + of.size() + " (cap " + of.stream().mapToInt(MyrmidRoom::capacity).sum() + ")");
        }
        return rooms.isEmpty() ? "Rooms: none recognised" : out.toString();
    }

    public void remove(String colony) { passes.remove(colony); }

    public void remove(ServerLevel level, String colony) {
        passes.remove(colony);
        MyrmidRoomData.get(level).removeColony(colony);
    }

    /** Forces a fresh full pass for a colony. */
    public void rescan(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony) {
        Pass pass = passes.get(colony.id());
        if (pass != null) { restart(level, data, colony, pass); pass.nextStep = 0; }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Change notifications (called by Myrmid functional blocks)
    // ---------------------------------------------------------------------------------------------------------
    /** A functional block was placed or removed at {@code pos}. Cheap: only queues work for the owning colony. */
    public static void fixtureChanged(ServerLevel level, BlockPos pos) {
        MyrmidColonyData data = MyrmidColonyData.get(level);
        MyrmidColonyData.Colony owner = data.owner(level, pos);
        if (owner == null) return;
        Pass pass = data.rooms().passes.computeIfAbsent(owner.id(), k -> new Pass());
        if (pass.dirty.size() < 256) pass.dirty.add(pos.asLong());
    }

    // ---------------------------------------------------------------------------------------------------------
    // Scheduler
    // ---------------------------------------------------------------------------------------------------------
    public void tick(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony) {
        if (colony == null || !level.isLoaded(colony.anchor())) return;
        Pass pass = passes.computeIfAbsent(colony.id(), k -> new Pass());
        long now = level.getGameTime();
        if (now < pass.nextStep) return;
        pass.nextStep = now + STEP_TICKS;

        if (!pass.dirty.isEmpty()) {
            Iterator<Long> it = pass.dirty.iterator();
            long p = it.next();
            it.remove();
            reevaluate(level, data, colony, BlockPos.of(p), now);
            return;
        }
        if (pass.sweeping) {
            if (pass.elemIdx >= pass.elements.size()) {
                if (now < pass.nextRefresh) return;
                restart(level, data, colony, pass);
            }
            sweepPlane(level, data, colony, pass);
            if (pass.elemIdx >= pass.elements.size()) {
                pass.sweeping = false;
                List<BlockPos> seeds = new ArrayList<>(pass.queue);
                seeds.sort(Comparator.comparingLong(BlockPos::asLong));
                pass.queue.clear();
                pass.queue.addAll(seeds);
            }
            return;
        }
        // Analysis: one chamber per step.
        while (!pass.queue.isEmpty()) {
            BlockPos seed = pass.queue.poll();
            if (pass.done.contains(seed.asLong())) continue;
            analyzeInto(level, colony, seed, pass, now);
            return;
        }
        commit(level, colony, pass, now);
    }

    private static void restart(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony, Pass pass) {
        // Snapshot the network's connected elements for this pass: each gets its own bounded cylinder, so a
        // settlement with several Scentnodes is surveyed element-by-element rather than one huge scan.
        pass.elements = MyrmidNetwork.get(level).elements(colony);
        pass.elemIdx = 0;
        pass.x = -R;
        pass.sweeping = true;
        pass.truncated = false;
        pass.perKind.clear();
        pass.queue.clear();
        pass.done.clear();
        pass.found.clear();
        pass.deferred.clear();
    }

    private void sweepPlane(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony, Pass pass) {
        if (pass.elemIdx >= pass.elements.size()) return;
        BlockPos anchor = colony.anchor();
        BlockPos centre = pass.elements.get(pass.elemIdx);
        int dx = pass.x++;
        if (pass.x > R) { pass.x = -R; pass.elemIdx++; }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -R; dz <= R; dz++) {
            if (dx * dx + dz * dz > R * R) continue;
            // (Columns are not de-duplicated across elements: two elements at very different heights but the same
            // (x, z) footprint - stacked storeys - need their own independent vertical ranges swept.)
            p.set(centre.getX() + dx, centre.getY(), centre.getZ() + dz);
            if (!level.isLoaded(p)) continue;
            for (int dy = -V; dy <= V; dy++) {
                p.setY(centre.getY() + dy);
                MyrmidRoomType type = MyrmidRoomTypes.of(level.getBlockState(p));
                if (type == null) continue;
                if (type == MyrmidRoomTypes.SCENT_CHAMBER && !p.equals(anchor)) continue;
                if (!data.ownsFixture(level, colony, p)) continue;
                int n = pass.perKind.merge(type, 1, Integer::sum);
                if (n <= MAX_FIXTURES_PER_KIND) pass.queue.add(p.immutable());
                else pass.truncated = true;
            }
        }
    }

    private void analyzeInto(ServerLevel level, MyrmidColonyData.Colony colony, BlockPos seed, Pass pass, long now) {
        MyrmidChamberAnalyzer.Result result = new MyrmidChamberAnalyzer(level).analyze(seed);
        for (BlockPos f : result.seen()) { pass.done.add(f.asLong()); diagnostics.put(f.asLong(), result.status()); }
        if (result.status() == Status.DEFERRED) { pass.deferred.add(seed.asLong()); return; }
        List<MyrmidRoom> previous = MyrmidRoomData.get(level).rooms(colony.id());
        for (MyrmidChamberAnalyzer.Found f : result.rooms()) {
            if (pass.found.stream().anyMatch(r -> r.chamberKey() == f.key().asLong() && r.type().equals(f.type().id())))
                continue;
            pass.found.add(toRoom(colony.id(), f, previous, pass.found, now));
        }
        if (diagnostics.size() > 8192) diagnostics.clear();
    }

    private void commit(ServerLevel level, MyrmidColonyData.Colony colony, Pass pass, long now) {
        MyrmidRoomData store = MyrmidRoomData.get(level);
        List<MyrmidRoom> next = new ArrayList<>(pass.found);
        // Keep previous rooms we could not see this pass (unloaded chunks), unless a fresh room took their fixtures.
        Set<Long> claimed = new HashSet<>();
        for (MyrmidRoom r : next) for (BlockPos f : r.fixtures()) claimed.add(f.asLong());
        for (MyrmidRoom old : store.rooms(colony.id())) {
            boolean anyLoaded = false, anyClaimed = false, wasDeferred = false;
            for (BlockPos f : old.fixtures()) {
                anyLoaded |= level.isLoaded(f);
                anyClaimed |= claimed.contains(f.asLong());
                wasDeferred |= pass.deferred.contains(f.asLong());
            }
            if ((!anyLoaded || wasDeferred) && !anyClaimed) next.add(old);
        }
        store.replaceColony(colony.id(), next);
        pass.everCompleted = true;
        pass.sweeping = true; // wait for refresh, then sweep again
        pass.nextRefresh = now + REFRESH_TICKS;
    }

    /** Incremental re-evaluation after a functional block changed at {@code pos}. */
    private void reevaluate(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony, BlockPos pos, long now) {
        MyrmidRoomData store = MyrmidRoomData.get(level);
        List<MyrmidRoom> stale = new ArrayList<>();
        LinkedHashSet<BlockPos> seeds = new LinkedHashSet<>();
        for (MyrmidRoom r : store.rooms(colony.id())) {
            if (r.fixtures().contains(pos) || r.auxiliary().contains(pos) || r.contains(pos)) {
                stale.add(r);
                seeds.addAll(r.fixtures());
                seeds.addAll(r.auxiliary());
            }
        }
        if (MyrmidRoomTypes.of(level.getBlockState(pos)) != null && data.ownsFixture(level, colony, pos)) seeds.add(pos);
        List<MyrmidRoom> fresh = new ArrayList<>();
        Set<Long> covered = new HashSet<>();
        boolean deferred = false;
        int budget = 4; // chambers per step; a change rarely touches more than one or two
        for (BlockPos seed : seeds) {
            if (covered.contains(seed.asLong()) || !level.isLoaded(seed)) continue;
            if (budget-- <= 0) { fixtureChanged(level, seed); continue; } // finish next step
            MyrmidChamberAnalyzer.Result result = new MyrmidChamberAnalyzer(level).analyze(seed);
            for (BlockPos f : result.seen()) { covered.add(f.asLong()); diagnostics.put(f.asLong(), result.status()); }
            if (result.status() == Status.DEFERRED) { deferred = true; continue; }
            for (MyrmidChamberAnalyzer.Found f : result.rooms()) {
                if (fresh.stream().anyMatch(r -> r.chamberKey() == f.key().asLong() && r.type().equals(f.type().id()))) continue;
                fresh.add(toRoom(colony.id(), f, stale, fresh, now));
            }
        }
        if (deferred) return; // keep the old rooms until the chunk is loaded again
        store.update(colony.id(), stale, fresh);
    }

    /**
     * Room identity across rescans (mirrors recognize.py assign_ids): an old room of the same type keeps its id when
     * the new room (1) shares fixtures with it (most shared wins), else (2) covers at least half of its footprint on
     * roughly the same level, so rebuilding or moving every bed inside a chamber keeps the room. Each old id is
     * reused at most once per pass ({@code taken}).
     */
    private static MyrmidRoom toRoom(String colony, MyrmidChamberAnalyzer.Found f, Collection<MyrmidRoom> previous,
                                     Collection<MyrmidRoom> taken, long now) {
        Set<String> used = new HashSet<>();
        for (MyrmidRoom r : taken) used.add(r.id());
        String id = null;
        int bestShared = 0;
        double bestOverlap = 0.5 - 1e-9;
        String byOverlap = null;
        for (MyrmidRoom old : previous) {
            if (!old.type().equals(f.type().id()) || used.contains(old.id())) continue;
            int shared = 0;
            for (BlockPos p : f.fixtures()) if (old.fixtures().contains(p)) shared++;
            if (shared > bestShared) { bestShared = shared; id = old.id(); }
            double ov = overlap(old.min(), old.max(), f.min(), f.max());
            if (ov > bestOverlap) { bestOverlap = ov; byOverlap = old.id(); }
        }
        if (id == null) id = byOverlap;
        if (id == null) id = colony.substring(0, Math.min(8, colony.length())) + "-" + f.type().id() + "-"
            + Long.toHexString(f.key().asLong());
        return new MyrmidRoom(id, colony, f.type().id(), f.center(), f.fixtures(), f.interactions(), f.entrances(),
            f.auxiliary(), f.min(), f.max(), f.floor(), f.capacity(), f.key().asLong(), now);
    }

    /** Horizontal footprint overlap relative to the smaller footprint; 0 when the floors are more than 3 apart. */
    static double overlap(BlockPos aMin, BlockPos aMax, BlockPos bMin, BlockPos bMax) {
        if (Math.abs(aMin.getY() - bMin.getY()) > 3) return 0;
        int ix = Math.max(0, Math.min(aMax.getX(), bMax.getX()) - Math.max(aMin.getX(), bMin.getX()) + 1);
        int iz = Math.max(0, Math.min(aMax.getZ(), bMax.getZ()) - Math.max(aMin.getZ(), bMin.getZ()) + 1);
        int area = Math.min((aMax.getX() - aMin.getX() + 1) * (aMax.getZ() - aMin.getZ() + 1),
            (bMax.getX() - bMin.getX() + 1) * (bMax.getZ() - bMin.getZ() + 1));
        return (double) (ix * iz) / Math.max(1, area);
    }
}
