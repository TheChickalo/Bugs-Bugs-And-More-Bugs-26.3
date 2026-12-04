package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Keeps hunting from emptying the passive ecosystem:
 *  1. predators only hunt while hungry (one meal every few minutes, not continuous killing);
 *  2. a prey type is never hunted when fewer than {@link PredatorTuning#PREY_MIN_LOCAL_POPULATION} remain nearby;
 *  3. each 64x64 region allows at most a few predator kills per five minutes;
 *  4. named, leashed, persistent or Myrmid-territory animals are never prey.
 * The regional budget is kept in memory (it resets on server restart, which only ever makes predators
 * more restrained for a moment, never less).
 */
public final class PredatorEcology {
    private PredatorEcology() {}

    private static final Map<ServerLevel, Map<Long, ArrayDeque<Long>>> KILLS = new WeakHashMap<>();

    private static long region(double x, double z) {
        return (((long) Math.floor(x) >> 6) << 32) ^ (((long) Math.floor(z) >> 6) & 0xffffffffL);
    }

    private static ArrayDeque<Long> window(ServerLevel level, double x, double z) {
        ArrayDeque<Long> deque = KILLS.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(region(x, z), r -> new ArrayDeque<>());
        long now = level.getGameTime();
        while (!deque.isEmpty() && now - deque.peekFirst() > PredatorTuning.GLOBAL_KILL_WINDOW) deque.pollFirst();
        return deque;
    }

    public static boolean regionBudgetAvailable(ServerLevel level, double x, double z) {
        return window(level, x, z).size() < PredatorTuning.MAX_KILLS_PER_WINDOW_PER_REGION;
    }

    public static void recordKill(ServerLevel level, double x, double z) {
        window(level, x, z).addLast(level.getGameTime());
    }

    /** Server-side prey filter shared by every predator's hunting target goal. */
    public static boolean mayHunt(AbstractPredator predator, LivingEntity prey, ServerLevel level) {
        if (prey instanceof Player || !prey.isAlive() || prey == predator) return false;
        if (prey.getType().builtInRegistryHolder().is(PredatorTags.PREDATOR_SAFE) || prey.getType().builtInRegistryHolder().is(PredatorTags.PREDATORS)) return false;
        if (prey.hasCustomName()) return false;
        if (prey instanceof Mob mob && (mob.isPersistenceRequired() || mob.isLeashed())) return false;
        if (!predator.isHungry()) return false;
        if (!PredatorSpawnRules.outsideMyrmidTerritory(level, prey.blockPosition(), 0)) return false;
        if (!regionBudgetAvailable(level, prey.getX(), prey.getZ())) return false;
        int r = PredatorTuning.PREY_PROTECTION_RADIUS;
        int sameType = level.getEntitiesOfClass(LivingEntity.class, new AABB(prey.blockPosition()).inflate(r),
                e -> e.getType() == prey.getType() && e.isAlive()).size();
        return sameType >= PredatorTuning.PREY_MIN_LOCAL_POPULATION;
    }
}
