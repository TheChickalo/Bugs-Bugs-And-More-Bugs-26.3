package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.*;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Runtime, derived furniture zones. Never force-load chunks; no job or individual POI ownership.
 * Rebuilt incrementally after reload and changes. Geometry-aware enclosed rooms are a later layer.
 */
public final class MyrmidRooms {
    public enum Kind { SCENT_CHAMBER, NURSERY, SLEEPING_QUARTERS, STOREROOM, FUNGAL_GARDEN, BARTERING_HALL }
    public record Room(Kind kind, BlockPos center, List<BlockPos> fixtures) {
        public Room { fixtures = List.copyOf(fixtures); }
        public int capacity() { return fixtures.size(); }
    }
    private static final int R = MyrmidColonyData.HOME_RADIUS, V = 16, MAX_FIXTURES = 512;
    private final Map<String, Scan> scans = new HashMap<>();
    private static final class Scan {
        int x = -R;
        long nextStep, nextRefresh;
        boolean complete, truncated;
        final EnumMap<Kind, List<BlockPos>> found = new EnumMap<>(Kind.class);
        List<Room> rooms = List.of();
    }
    public void remove(String id) { scans.remove(id); }
    public List<Room> rooms(String id) {
        Scan scan = scans.get(id);
        return scan == null ? List.of() : scan.rooms;
    }
    public Optional<Room> nearest(String id, Kind kind, BlockPos pos) {
        return rooms(id).stream().filter(r -> r.kind() == kind)
            .min(Comparator.comparingDouble(r -> r.center().distSqr(pos)));
    }
    public String summary(String id) {
        Scan scan = scans.get(id);
        if (scan == null || !scan.complete) return "Rooms: surveying";
        StringJoiner out = new StringJoiner(", ", "Rooms: ", scan.truncated ? " (fixture limit reached)" : "");
        for (Kind kind : Kind.values()) {
            long count = scan.rooms.stream().filter(r -> r.kind() == kind).count();
            if (count > 0) out.add(kind.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " " + count);
        }
        return out.toString();
    }
    public void tick(ServerLevel level, MyrmidColonyData data, MyrmidColonyData.Colony colony) {
        if (colony == null || !level.isLoaded(colony.anchor())) return;
        Scan scan = scans.computeIfAbsent(colony.id(), k -> new Scan());
        long now = level.getGameTime();
        if (now < scan.nextStep) return;
        scan.nextStep = now + 5;
        if (scan.x > R) {
            if (now < scan.nextRefresh) return;
            scan.x = -R;
            scan.found.clear();
            scan.truncated = false;
        }
        // One x-plane per five ticks per colony, independent of number of workers.
        BlockPos anchor = colony.anchor();
        int dx = scan.x++;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -R; dz <= R; dz++) {
            if (dx*dx + dz*dz > R*R) continue;
            p.set(anchor.getX() + dx, anchor.getY(), anchor.getZ() + dz);
            if (!level.isLoaded(p)) continue;
            for (int dy = -V; dy <= V; dy++) {
                if (dx*dx + dy*dy + dz*dz > R*R) continue;
                p.setY(anchor.getY() + dy);
                Kind kind = kind(level.getBlockState(p));
                if (kind == null || (kind == Kind.SCENT_CHAMBER && !p.equals(anchor))) continue;
                if (!data.ownsFixture(colony, p)) continue;
                List<BlockPos> list = scan.found.computeIfAbsent(kind, k -> new ArrayList<>());
                if (list.size() < MAX_FIXTURES) list.add(p.immutable());
                else scan.truncated = true;
            }
        }
        if (scan.x > R) {
            scan.rooms = build(level, scan.found);
            scan.complete = true;
            scan.nextRefresh = now + 600;
        }
    }
    private static Kind kind(BlockState state) {
        if (state.is(ModBlocks.SCENTSTONE)) return Kind.SCENT_CHAMBER;
        if (state.is(ModBlocks.BROOD_BEDDING)) return Kind.NURSERY;
        if (state.is(ModBlocks.NEST_BEDDING)) return Kind.SLEEPING_QUARTERS;
        if (state.is(ModBlocks.SUPPLY_CRATE)) return Kind.STOREROOM;
        if (state.is(ModBlocks.FUNGAL_BED)) return Kind.FUNGAL_GARDEN;
        if (state.is(ModBlocks.BARTERING_MAT)) return Kind.BARTERING_HALL;
        return null;
    }
    private static List<Room> build(ServerLevel level, EnumMap<Kind, List<BlockPos>> found) {
        List<Room> result = new ArrayList<>();
        for (var entry : found.entrySet()) {
            List<BlockPos> points = entry.getValue();
            boolean[] used = new boolean[points.size()];
            for (int n = 0; n < points.size(); n++) {
                if (used[n]) continue;
                List<BlockPos> group = new ArrayList<>();
                ArrayDeque<Integer> queue = new ArrayDeque<>();
                used[n] = true; queue.add(n);
                while (!queue.isEmpty()) {
                    BlockPos a = points.get(queue.remove());
                    group.add(a);
                    for (int j = 0; j < points.size(); j++) {
                        BlockPos b = points.get(j);
                        if (!used[j] && Math.abs(a.getY()-b.getY()) <= 1 && a.distSqr(b) <= 16
                            && clearBetween(level, a, b)) { used[j] = true; queue.add(j); }
                    }
                }
                // Center is an actual fixture, never a potentially inaccessible arithmetic centroid.
                double x = group.stream().mapToInt(BlockPos::getX).average().orElse(0);
                double y = group.stream().mapToInt(BlockPos::getY).average().orElse(0);
                double z = group.stream().mapToInt(BlockPos::getZ).average().orElse(0);
                BlockPos center = group.stream().min(Comparator.comparingDouble(p ->
                    Math.pow(p.getX()-x,2)+Math.pow(p.getY()-y,2)+Math.pow(p.getZ()-z,2))).orElse(group.getFirst());
                result.add(new Room(entry.getKey(), center, group));
            }
        }
        return List.copyOf(result);
    }
    private static boolean clearBetween(ServerLevel level, BlockPos a, BlockPos b) {
        int steps = Math.max(Math.abs(a.getX()-b.getX()), Math.abs(a.getZ()-b.getZ())) * 2;
        for (int i = 1; i < steps; i++) {
            double t = (double)i/steps;
            BlockPos p = BlockPos.containing(a.getX()+0.5+(b.getX()-a.getX())*t,
                a.getY()+1.1+(b.getY()-a.getY())*t, a.getZ()+0.5+(b.getZ()-a.getZ())*t);
            if (!level.isLoaded(p) || !level.getBlockState(p).isAir()) return false;
        }
        return true;
    }
}
