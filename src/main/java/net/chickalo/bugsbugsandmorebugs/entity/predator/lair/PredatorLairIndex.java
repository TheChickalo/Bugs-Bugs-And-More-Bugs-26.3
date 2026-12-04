package net.chickalo.bugsbugsandmorebugs.entity.predator.lair;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.PredatorLairBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * In-memory index of LOADED lair blocks (burrows, pit centres), maintained by the lair block entity as it is added to
 * and removed from the world. Lets Myrmid workers, encounters and spawn rules find nearby lairs without block scans.
 * It only ever describes loaded chunks - persistence lives in the block entities themselves.
 */
public final class PredatorLairIndex {
    private PredatorLairIndex() {}

    private static final Map<Level, Set<PredatorLairBlockEntity>> LAIRS = new WeakHashMap<>();

    public static void add(PredatorLairBlockEntity lair) {
        if (lair.getLevel() instanceof ServerLevel level) LAIRS.computeIfAbsent(level, l -> new HashSet<>()).add(lair);
    }

    public static void remove(PredatorLairBlockEntity lair) {
        Set<PredatorLairBlockEntity> set = lair.getLevel() == null ? null : LAIRS.get(lair.getLevel());
        if (set != null) set.remove(lair);
    }

    /** Nearest OCCUPIED (active or dormant) lair within radius, or null. */
    public static BlockPos nearestOccupied(ServerLevel level, BlockPos pos, double radius) {
        Set<PredatorLairBlockEntity> set = LAIRS.get(level);
        if (set == null) return null;
        BlockPos best = null;
        double bestD = radius * radius;
        for (PredatorLairBlockEntity lair : set) {
            if (lair.isRemoved() || !lair.isOccupied()) continue;
            double d = lair.getBlockPos().distSqr(pos);
            if (d <= bestD) { bestD = d; best = lair.getBlockPos(); }
        }
        return best;
    }

    public static boolean hasDormantLair(ServerLevel level, String encounterId, BoundingBox bounds) {
        Set<PredatorLairBlockEntity> set = LAIRS.get(level);
        if (set == null) return false;
        for (PredatorLairBlockEntity lair : set) {
            if (!lair.isRemoved() && lair.isDormant() && encounterId.equals(lair.encounterId()) && bounds.isInside(lair.getBlockPos())) return true;
        }
        return false;
    }
}
