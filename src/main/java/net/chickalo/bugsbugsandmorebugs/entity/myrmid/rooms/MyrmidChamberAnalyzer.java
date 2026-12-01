package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bounded chamber segmentation around a functional block. Server-side, synchronous, one analysis per call.
 * Reference implementation and tests: scripts/myrmid/recognize.py and scripts/myrmid/test_recognition.py.
 *
 * <p>A <b>space cell</b> is a position an entity's feet could occupy: collision-free above, not structural itself
 * (air, plants, carpets, or a furnishing such as a crate) and resting on something. Furniture is part of a chamber,
 * never its walls. An <b>open cell</b> is a space cell with a free span of at least {@link #OPEN_SPAN} along x and z
 * and {@link #OPEN_SPAN_DIAG} along both diagonals. Doorways and tunnels up to three blocks wide are never open, so
 * chambers joined by tunnels stay separate even though they are connected — this is what replaces an unrestricted
 * air flood fill. A <b>chamber</b> is one connected component of open cells plus narrow fringe cells within
 * {@link #FRINGE} steps (alcoves, corners, tunnel mouths). More than {@link #OPEN_BUDGET} open cells means the
 * "room" is really an unbounded cave and recognition is refused without scanning further.
 *
 * <p>Irregular and multilevel chambers: a single free-standing column (a 1x1 pillar) does not cut a span; terraces,
 * mezzanines and galleries that share airspace with the floor across an edge (up to {@link #OVERLOOK} blocks of drop)
 * belong to the same chamber; and a tiny open pocket (fewer than {@link #POCKET} open cells, e.g. a nook between
 * furniture) is fringe of the surrounding chamber rather than a separate room. Space rests on support taller than half
 * a block (slabs count as floor only when they are top slabs or under a carpet) up to a wall (1.5), never on fluid.
 *
 * <p>Never loads chunks: touching an unloaded position aborts with {@link Status#DEFERRED}.
 */
public final class MyrmidChamberAnalyzer {
    public static final int OPEN_SPAN = 4, OPEN_SPAN_DIAG = 3, SPAN_PROBE = 3, FRINGE = 2, SEED_REACH = 3,
        OPEN_BUDGET = 1200, COMPACT_BUDGET = 64, CEILING_PROBE = 12, GATHER_RADIUS = 5, EXIT_PROBE = 6,
        POCKET = 6, OVERLOOK = 8;
    /** Collision height used for fluids: above every support range, so water is never floor. */
    public static final double FLUID = 3.0;

    public enum Status {
        /** A chamber bounded by narrow entrances. */
        OK,
        /** A tiny fully enclosed room with no open cell (e.g. a closet behind a door). */
        COMPACT,
        /** The fixture sits in a passage, not a chamber. */
        CORRIDOR,
        /** The space opens into an area larger than any room (a natural cave). */
        UNBOUNDED,
        /** No walkable cell from which a Myrmid could use the fixture. */
        INACCESSIBLE,
        /** Part of the space is in an unloaded chunk; keep previous results. */
        DEFERRED,
        NOT_A_FIXTURE;

        public boolean recognizable() { return this == OK || this == COMPACT; }
    }

    /** One recognised room inside a chamber (a chamber can host several functions). */
    public record Found(MyrmidRoomType type, BlockPos key, BlockPos center, List<BlockPos> fixtures,
                        List<BlockPos> interactions, List<BlockPos> entrances, List<BlockPos> auxiliary,
                        BlockPos min, BlockPos max, int floor, int capacity) {}

    /**
     * Result of one analysis. {@code seen} = every fixture covered, so a pass never analyses a chamber twice.
     * {@code boundary} (chamber edge cells) and {@code inaccessible} (fixtures inside the chamber with no standing
     * place) are debug data for {@code /myrmid show}.
     */
    public record Result(Status status, List<Found> rooms, Set<BlockPos> seen, int cells,
                         List<BlockPos> boundary, List<BlockPos> inaccessible) {
        Result(Status status, List<Found> rooms, Set<BlockPos> seen, int cells) {
            this(status, rooms, seen, cells, List.of(), List.of());
        }
    }

    private static final int[][] H_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] SPAN_DIRS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
    private static final int[] DY = {0, 1, -1};

    private static final class Unloaded extends RuntimeException {
        Unloaded() { super(null, null, false, false); }
    }

    private final Level level;
    private final Map<Long, Boolean> spaceCache = new HashMap<>(), walkCache = new HashMap<>(), openCache = new HashMap<>();
    private final Map<Long, Double> colCache = new HashMap<>();

    public MyrmidChamberAnalyzer(Level level) { this.level = level; }

    // ---------------------------------------------------------------------------------------------------------
    // Cell predicates
    // ---------------------------------------------------------------------------------------------------------
    private BlockState state(long p) {
        BlockPos pos = BlockPos.of(p);
        if (!level.isLoaded(pos)) throw new Unloaded();
        return level.getBlockState(pos);
    }

    private double col(long p) {
        Double cached = colCache.get(p);
        if (cached != null) return cached;
        BlockPos pos = BlockPos.of(p);
        BlockState s = state(p);
        double h;
        if (!level.getFluidState(pos).isEmpty()) h = FLUID; // fluids are never chamber floor
        else {
            VoxelShape shape = s.getCollisionShape(level, pos);
            h = shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
        }
        colCache.put(p, h);
        return h;
    }

    private static long off(long p, int dx, int dy, int dz) { return BlockPos.offset(p, dx, dy, dz); }

    private static boolean inRange(double v, double lowExclusive, double highInclusive) {
        return v > lowExclusive && v <= highInclusive;
    }

    boolean space(long p) {
        Boolean c = spaceCache.get(p);
        if (c != null) return c;
        double h = col(p);
        boolean r = col(off(p, 0, 1, 0)) == 0 && h <= 1.0
            && !(h >= 1.0 && !state(p).is(MyrmidRoomTypes.FURNISHING))
            && (h > 0 || inRange(col(off(p, 0, -1, 0)), 0.5, 1.5));
        spaceCache.put(p, r);
        return r;
    }

    boolean walkable(long p) {
        Boolean c = walkCache.get(p);
        if (c != null) return c;
        double h = col(p), below = col(off(p, 0, -1, 0));
        boolean r = h <= 0.5 && col(off(p, 0, 1, 0)) == 0 && (h > 0 || (below > 0.5 && below <= 1.0))
            && (h <= 0.45 || col(off(p, 0, 2, 0)) == 0);
        walkCache.put(p, r);
        return r;
    }

    private interface Pred { boolean test(long p); }

    private long step(long p, int dx, int dz, Pred pred) {
        for (int dy : DY) {
            long q = off(p, dx, dy, dz);
            if (pred.test(q)) return q;
        }
        return Long.MIN_VALUE;
    }

    /** q blocks a span but is a single free-standing column: space on both sides across the line. */
    private boolean thin(long q, int dx, int dz) {
        int px = -dz, pz = dx;
        return space(off(q, px, 0, pz)) && space(off(q, -px, 0, -pz));
    }

    /** Next cell along a span; a single-width pillar is stepped over and counts as two cells. Returns {cell, count}. */
    private long[] spanStep(long q, int sx, int sz) {
        long n = step(q, sx, sz, this::space);
        if (n != Long.MIN_VALUE) return new long[]{n, 1};
        long block = off(q, sx, 0, sz);
        if (!space(block) && thin(block, sx, sz)) {
            long beyond = step(block, sx, sz, this::space);
            if (beyond != Long.MIN_VALUE) return new long[]{beyond, 2};
        }
        return null;
    }

    boolean open(long p) {
        Boolean c = openCache.get(p);
        if (c != null) return c;
        boolean r = space(p);
        if (r) {
            for (int[] d : SPAN_DIRS) {
                int span = 1;
                for (int sign = -1; sign <= 1; sign += 2) {
                    long q = p;
                    int steps = 0;
                    while (steps < SPAN_PROBE) {
                        long[] st = spanStep(q, d[0] * sign, d[1] * sign);
                        if (st == null) break;
                        q = st[0];
                        span += (int) st[1];
                        steps += (int) st[1];
                    }
                }
                if (span < (d[0] == 0 || d[1] == 0 ? OPEN_SPAN : OPEN_SPAN_DIAG)) { r = false; break; }
            }
        }
        openCache.put(p, r);
        return r;
    }

    private List<Long> neighbours(long p, Pred pred) {
        List<Long> out = new ArrayList<>(4);
        for (int[] d : H_DIRS) {
            long q = step(p, d[0], d[1], pred);
            if (q != Long.MIN_VALUE) out.add(q);
        }
        return out;
    }

    /**
     * Cells matching pred that share airspace with p across a terrace or mezzanine edge, in both directions: down over
     * an edge next to p, and up the air column above p to a deck edge.
     */
    private List<Long> overlooks(long p, Pred pred) {
        List<Long> out = new ArrayList<>();
        for (int[] d : H_DIRS) {
            long n = off(p, d[0], 0, d[1]);
            if (col(n) != 0 || col(off(n, 0, -1, 0)) != 0) continue;
            for (int k = 1; k <= OVERLOOK; k++) {
                long c = off(n, 0, -k, 0);
                if (col(c) != 0) break;
                if (pred.test(c)) { out.add(c); break; }
            }
        }
        for (int k = 2; k <= OVERLOOK; k++) {
            if (col(off(p, 0, k, 0)) != 0) break;
            for (int[] d : H_DIRS) {
                long m = off(p, d[0], k, d[1]);
                if (pred.test(m)) out.add(m);
            }
        }
        return out;
    }

    private List<Long> linked(long p, Pred pred) {
        List<Long> out = neighbours(p, pred);
        out.addAll(overlooks(p, pred));
        return out;
    }

    /** An open cell whose open component is tiny (a nook between furniture) is fringe, not another room. */
    private boolean pocket(long p) {
        Set<Long> seen = new HashSet<>();
        seen.add(p);
        ArrayDeque<Long> q = new ArrayDeque<>();
        q.add(p);
        while (!q.isEmpty()) {
            for (long n : neighbours(q.poll(), this::open)) {
                if (seen.add(n)) {
                    if (seen.size() >= POCKET) return false;
                    q.add(n);
                }
            }
        }
        return true;
    }

    /** Walkable cells from which a Myrmid can use the fixture at p. */
    List<Long> access(long p, MyrmidRoomType.Access mode) {
        List<Long> out = new ArrayList<>();
        if (mode == MyrmidRoomType.Access.ON_OR_ADJACENT && walkable(p)) out.add(p);
        for (int[] d : H_DIRS) {
            for (int dy = 0; dy >= -1; dy--) {
                long q = off(p, d[0], dy, d[1]);
                if (walkable(q)) { out.add(q); break; }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Chamber
    // ---------------------------------------------------------------------------------------------------------
    private record Chamber(Status status, Set<Long> cells, Set<Long> open) {}

    private Chamber chamber(List<Long> starts) {
        List<Long> s = new ArrayList<>();
        for (long p : starts) if (space(p)) s.add(p);
        if (s.isEmpty()) return new Chamber(Status.INACCESSIBLE, Set.of(), Set.of());
        // 1. nearest open cell within SEED_REACH
        Set<Long> seen = new HashSet<>(s);
        ArrayDeque<long[]> q = new ArrayDeque<>();
        for (long p : s) q.add(new long[]{p, 0});
        long root = Long.MIN_VALUE;
        while (!q.isEmpty()) {
            long[] e = q.poll();
            if (open(e[0])) { root = e[0]; break; }
            if (e[1] >= SEED_REACH) continue;
            for (long n : linked(e[0], this::space)) if (seen.add(n)) q.add(new long[]{n, e[1] + 1});
        }
        if (root == Long.MIN_VALUE) return compact(s);
        // 2. open component (bounded)
        Set<Long> opened = new HashSet<>();
        opened.add(root);
        ArrayDeque<Long> oq = new ArrayDeque<>();
        oq.add(root);
        while (!oq.isEmpty()) {
            long p = oq.poll();
            for (long n : linked(p, this::open)) {
                if (opened.add(n)) {
                    if (opened.size() > OPEN_BUDGET) return new Chamber(Status.UNBOUNDED, opened, opened);
                    oq.add(n);
                }
            }
        }
        // 3. fringe: narrow cells within FRINGE steps
        Set<Long> cells = new HashSet<>(opened);
        ArrayDeque<long[]> fq = new ArrayDeque<>();
        for (long p : opened) fq.add(new long[]{p, 0});
        while (!fq.isEmpty()) {
            long[] e = fq.poll();
            if (e[1] >= FRINGE) continue;
            for (long n : linked(e[0], this::space))
                if (!cells.contains(n) && (!open(n) || pocket(n))) { cells.add(n); fq.add(new long[]{n, e[1] + 1}); }
        }
        return new Chamber(Status.OK, cells, opened);
    }

    private Chamber compact(List<Long> starts) {
        Set<Long> cells = new HashSet<>(starts);
        ArrayDeque<Long> q = new ArrayDeque<>(starts);
        while (!q.isEmpty()) {
            long p = q.poll();
            for (long n : neighbours(p, this::space)) {
                if (cells.add(n)) {
                    if (cells.size() > COMPACT_BUDGET) return new Chamber(Status.CORRIDOR, cells, Set.of());
                    q.add(n);
                }
            }
        }
        return new Chamber(Status.COMPACT, cells, Set.of());
    }

    private boolean leadsSomewhere(long start, Set<Long> chamber) {
        Set<Long> seen = new HashSet<>();
        seen.add(start);
        ArrayDeque<Long> q = new ArrayDeque<>();
        q.add(start);
        while (!q.isEmpty()) {
            long p = q.poll();
            for (long n : neighbours(p, this::space)) {
                if (!chamber.contains(n) && seen.add(n)) {
                    if (seen.size() >= EXIT_PROBE) return true;
                    q.add(n);
                }
            }
        }
        return false;
    }

    private List<BlockPos> entrances(Set<Long> cells) {
        List<BlockPos> boundary = new ArrayList<>();
        for (long p : cells) {
            for (long n : neighbours(p, this::space)) {
                if (!cells.contains(n) && leadsSomewhere(n, cells)) { boundary.add(BlockPos.of(p)); break; }
            }
        }
        List<BlockPos> out = new ArrayList<>();
        List<BlockPos> left = new ArrayList<>(boundary);
        while (!left.isEmpty()) { // one doorway = boundary cells within two blocks of each other
            List<BlockPos> comp = new ArrayList<>();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(left.removeLast());
            while (!q.isEmpty()) {
                BlockPos p = q.poll();
                comp.add(p);
                for (Iterator<BlockPos> it = left.iterator(); it.hasNext(); ) {
                    BlockPos n = it.next();
                    if (Math.abs(n.getX() - p.getX()) <= 2 && Math.abs(n.getZ() - p.getZ()) <= 2
                        && Math.abs(n.getY() - p.getY()) <= 1) { it.remove(); q.add(n); }
                }
            }
            out.add(nearestTo(comp));
        }
        out.sort(Comparator.comparingLong(BlockPos::asLong));
        return out;
    }

    private static BlockPos nearestTo(Collection<BlockPos> group) {
        double x = 0, y = 0, z = 0;
        for (BlockPos p : group) { x += p.getX(); y += p.getY(); z += p.getZ(); }
        double cx = x / group.size(), cy = y / group.size(), cz = z / group.size();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : group) {
            double d = (p.getX() - cx) * (p.getX() - cx) + (p.getY() - cy) * (p.getY() - cy) + (p.getZ() - cz) * (p.getZ() - cz);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    private boolean hasCeiling(long p) {
        for (int k = 2; k < CEILING_PROBE; k++) if (col(off(p, 0, k, 0)) > 0) return true;
        return false;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Recognition
    // ---------------------------------------------------------------------------------------------------------
    public Result analyze(BlockPos seedPos) {
        long seed = seedPos.asLong();
        Set<BlockPos> seenFixtures = new HashSet<>();
        seenFixtures.add(seedPos.immutable());
        try {
            MyrmidRoomType seedType = MyrmidRoomTypes.of(state(seed));
            if (seedType == null) return new Result(Status.NOT_A_FIXTURE, List.of(), seenFixtures, 0);
            List<Long> starts = new ArrayList<>();
            if (space(seed)) starts.add(seed);
            starts.addAll(access(seed, seedType.access()));
            Chamber ch = chamber(starts);
            // Fixtures in the chamber or set into its walls (alcove backs).
            Map<MyrmidRoomType, List<Long>> fixtures = new LinkedHashMap<>();
            Map<MyrmidRoomType, List<Long>> infrastructure = new HashMap<>();
            Set<Long> visited = new HashSet<>();
            for (long p : ch.cells()) {
                for (int i = -1; i < 4; i++) {
                    long f = i < 0 ? p : off(p, H_DIRS[i][0], 0, H_DIRS[i][1]);
                    if (!visited.add(f)) continue;
                    BlockState fs = state(f);
                    MyrmidRoomType t = MyrmidRoomTypes.of(fs);
                    if (t != null) fixtures.computeIfAbsent(t, k -> new ArrayList<>()).add(f);
                    for (MyrmidRoomType it : MyrmidRoomTypes.ALL)
                        if (it.infrastructure() != null && !fs.isAir() && fs.is(it.infrastructure()))
                            infrastructure.computeIfAbsent(it, k -> new ArrayList<>()).add(f);
                }
            }
            for (List<Long> l : fixtures.values()) for (long f : l) seenFixtures.add(BlockPos.of(f));
            if (!ch.status().recognizable()) return new Result(ch.status(), List.of(), seenFixtures, ch.cells().size());

            List<Long> floor = new ArrayList<>();
            for (long p : ch.cells()) if (walkable(p)) floor.add(p);
            record Valid(List<Long> fixtures, Set<Long> interactions) {}
            Map<MyrmidRoomType, Valid> valid = new LinkedHashMap<>();
            List<BlockPos> inaccessible = new ArrayList<>();
            for (var e : fixtures.entrySet()) {
                List<Long> ok = new ArrayList<>();
                Set<Long> inter = new LinkedHashSet<>();
                for (long f : e.getValue()) {
                    boolean any = false;
                    for (long a : access(f, e.getKey().access())) if (ch.cells().contains(a)) { inter.add(a); any = true; }
                    if (any) ok.add(f);
                    else if (e.getKey() != MyrmidRoomTypes.APHID_PASTURE) inaccessible.add(BlockPos.of(f));
                }
                if (!ok.isEmpty()) valid.put(e.getKey(), new Valid(ok, inter));
            }
            // Dominant function first: the Scent Chamber always, otherwise the most fixtures.
            List<MyrmidRoomType> order = new ArrayList<>(valid.keySet());
            order.sort(Comparator.<MyrmidRoomType>comparingInt(t -> t == MyrmidRoomTypes.SCENT_CHAMBER ? 0 : 1)
                .thenComparingInt(t -> -valid.get(t).fixtures().size()).thenComparing(MyrmidRoomType::id));

            long key = Long.MAX_VALUE;
            for (long p : ch.open().isEmpty() ? ch.cells() : ch.open()) key = Math.min(key, p);
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
            List<BlockPos> cellPositions = new ArrayList<>(ch.cells().size());
            for (long p : ch.cells()) {
                BlockPos b = BlockPos.of(p);
                cellPositions.add(b);
                minX = Math.min(minX, b.getX()); minY = Math.min(minY, b.getY()); minZ = Math.min(minZ, b.getZ());
                maxX = Math.max(maxX, b.getX()); maxY = Math.max(maxY, b.getY()); maxZ = Math.max(maxZ, b.getZ());
            }
            BlockPos min = new BlockPos(minX, minY, minZ), max = new BlockPos(maxX, maxY, maxZ);
            List<BlockPos> floorPositions = new ArrayList<>();
            for (long p : floor) floorPositions.add(BlockPos.of(p));
            BlockPos center = floorPositions.isEmpty() ? nearestTo(cellPositions) : nearestTo(floorPositions);
            List<BlockPos> entrances = null;

            List<Found> rooms = new ArrayList<>();
            List<BlockPos> dominantAux = new ArrayList<>();
            for (MyrmidRoomType t : order) {
                Valid v = valid.get(t);
                int needed = rooms.isEmpty() && t == order.getFirst() ? t.minFixtures() : Math.max(t.minFixtures(), t.standalone());
                if (v.fixtures().size() < needed || floor.size() < t.minFloor()) {
                    if (!rooms.isEmpty()) for (long f : v.fixtures()) dominantAux.add(BlockPos.of(f));
                    continue;
                }
                List<BlockPos> infra = new ArrayList<>();
                if (t.infrastructure() != null) {
                    for (long f : infrastructure.getOrDefault(t, List.of())) {
                        for (long a : access(f, MyrmidRoomType.Access.ADJACENT))
                            if (ch.cells().contains(a)) { infra.add(BlockPos.of(f)); break; }
                    }
                    if (infra.size() < t.minInfrastructure()) continue;
                }
                if (t.needsCeiling()) {
                    int roofed = 0;
                    for (long p : floor) if (hasCeiling(p)) roofed++;
                    if (roofed < 0.8 * floor.size()) continue;
                }
                int capacity;
                if (t.capacity() == MyrmidRoomType.Capacity.GATHERING_SPACE) {
                    int near = 0;
                    for (long p : floor) {
                        BlockPos b = BlockPos.of(p);
                        for (long f : v.fixtures()) {
                            BlockPos fb = BlockPos.of(f);
                            if (Math.abs(b.getX() - fb.getX()) <= GATHER_RADIUS && Math.abs(b.getZ() - fb.getZ()) <= GATHER_RADIUS) { near++; break; }
                        }
                    }
                    capacity = near / 2;
                } else capacity = v.fixtures().size() * Math.max(1, t.slotsPerFixture());
                if (entrances == null) entrances = entrances(ch.cells());
                List<BlockPos> fx = new ArrayList<>(), inter = new ArrayList<>();
                for (long f : v.fixtures()) fx.add(BlockPos.of(f));
                for (long a : v.interactions()) inter.add(BlockPos.of(a));
                List<BlockPos> aux = rooms.isEmpty() ? dominantAux : new ArrayList<>();
                aux.addAll(infra); // infrastructure is recorded with the room so changes to it re-evaluate the room
                rooms.add(new Found(t, BlockPos.of(key), center, fx, inter, entrances, aux, min, max, floor.size(), capacity));
            }
            List<BlockPos> boundary = new ArrayList<>();
            for (long p : ch.cells()) {
                for (int[] d : H_DIRS) {
                    long n = off(p, d[0], 0, d[1]);
                    if (!ch.cells().contains(n) && !ch.cells().contains(off(n, 0, 1, 0)) && !ch.cells().contains(off(n, 0, -1, 0))) {
                        boundary.add(BlockPos.of(p));
                        break;
                    }
                }
            }
            return new Result(ch.status(), rooms, seenFixtures, ch.cells().size(), boundary, inaccessible);
        } catch (Unloaded e) {
            return new Result(Status.DEFERRED, List.of(), seenFixtures, 0);
        }
    }
}
