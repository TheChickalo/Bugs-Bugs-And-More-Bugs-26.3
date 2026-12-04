package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.ElsewherePortalBlock;
import net.chickalo.bugsbugsandmorebugs.portal.ElsewherePortalShape;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client-side cache of lit portal openings.
 *
 * <p>Discovery is free: the rift renderer asks for the portal of each block it draws, and the first
 * request for a portal reconstructs its bounds once (a bounded walk, at most a few hundred block
 * reads) and caches the answer for every block of that opening. Proximity effects then only look at
 * portals the renderer touched recently, so nothing scans the world per frame. The cache is dropped
 * on a timer and on level changes, so a portal broken and rebuilt differently is picked up again.
 */
@Environment(EnvType.CLIENT)
public final class ClientPortalIndex {
    /** One lit opening. {@code min} is its lowest interior block; the surface plane is the block centre. */
    public record PortalView(BlockPos min, Direction.Axis axis, int size, float seed) {
        public Vec3 centre() {
            double half = size / 2.0;
            return axis == Direction.Axis.X
                    ? new Vec3(min.getX() + half, min.getY() + half, min.getZ() + 0.5)
                    : new Vec3(min.getX() + 0.5, min.getY() + half, min.getZ() + half);
        }

        /** Closest point of the opening's surface rectangle to {@code p}. */
        public Vec3 closestPoint(Vec3 p) {
            double y = clamp(p.y, min.getY(), min.getY() + size);
            if (axis == Direction.Axis.X) {
                return new Vec3(clamp(p.x, min.getX(), min.getX() + size), y, min.getZ() + 0.5);
            }
            return new Vec3(min.getX() + 0.5, y, clamp(p.z, min.getZ(), min.getZ() + size));
        }

        public Vec3 normal() {
            return axis == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        }

        /** Local (along, up) block coordinates of {@code pos} inside this opening. */
        public int localAlong(BlockPos pos) {
            return axis == Direction.Axis.X ? pos.getX() - min.getX() : pos.getZ() - min.getZ();
        }

        public int localUp(BlockPos pos) {
            return pos.getY() - min.getY();
        }

        private static double clamp(double v, double lo, double hi) {
            return v < lo ? lo : (v > hi ? hi : v);
        }
    }

    /** Portals the renderer drew within this many ticks still count as "nearby". */
    private static final int SEEN_TICKS = 40;
    private static final int CACHE_TICKS = 200;

    private static final Map<BlockPos, PortalView> BY_BLOCK = new HashMap<>();
    private static final Map<BlockPos, Long> LAST_SEEN = new HashMap<>();
    private static final Map<BlockPos, PortalView> BY_MIN = new HashMap<>();
    private static long now;
    private static long lastClear;

    private ClientPortalIndex() {}

    /** The opening {@code pos} belongs to. Never null for a portal block. */
    public static PortalView lookup(BlockGetter level, BlockPos pos, BlockState state) {
        PortalView cached = BY_BLOCK.get(pos);
        if (cached != null) return cached;

        Optional<ElsewherePortalShape> shape = ElsewherePortalShape.fromPortalBlock(level, pos);
        PortalView view;
        if (shape.isPresent()) {
            ElsewherePortalShape s = shape.get();
            BlockPos min = s.interiorCorner();
            view = new PortalView(min, s.axis(), s.size(), seedOf(min));
            for (BlockPos p : s.interior()) BY_BLOCK.put(p.immutable(), view);
        } else {
            // A lone or malformed surface (e.g. placed by command): render it as a 1x1 opening.
            Direction.Axis axis = state.is(ModBlocks.ELSEWHERE_PORTAL) ? state.getValue(ElsewherePortalBlock.AXIS) : Direction.Axis.X;
            view = new PortalView(pos.immutable(), axis, 1, seedOf(pos));
            BY_BLOCK.put(pos.immutable(), view);
        }
        BY_MIN.put(view.min(), view);
        return view;
    }

    public static void markSeen(PortalView view) {
        LAST_SEEN.put(view.min(), now);
        BY_MIN.put(view.min(), view);
    }

    /** Portals drawn recently, i.e. on screen or just off it. */
    public static List<PortalView> recent() {
        List<PortalView> out = new ArrayList<>();
        for (Map.Entry<BlockPos, Long> e : LAST_SEEN.entrySet()) {
            if (now - e.getValue() <= SEEN_TICKS) {
                PortalView v = BY_MIN.get(e.getKey());
                if (v != null) out.add(v);
            }
        }
        return out;
    }

    /** Called once per client tick. */
    public static void tick(long gameTime) {
        now = gameTime;
        if (now - lastClear > CACHE_TICKS || now < lastClear) {
            BY_BLOCK.clear();
            lastClear = now;
        }
        LAST_SEEN.values().removeIf(t -> now - t > SEEN_TICKS);
        BY_MIN.keySet().retainAll(LAST_SEEN.keySet());
    }

    public static void clear() {
        BY_BLOCK.clear();
        LAST_SEEN.clear();
        BY_MIN.clear();
        lastClear = now;
    }

    /** Stable per-portal value in [0, 1): offsets the rift pattern so portals don't look identical. */
    static float seedOf(BlockPos min) {
        long h = min.asLong() * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 31);
        return (float) ((h >>> 40) & 0xFFFF) / 65536.0F;
    }
}
