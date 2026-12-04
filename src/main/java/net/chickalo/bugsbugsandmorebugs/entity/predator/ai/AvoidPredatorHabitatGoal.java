package net.chickalo.bugsbugsandmorebugs.entity.predator.ai;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorLairIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * Installed on Myrmid workers by apply.py. Every 2 s a worker checks for an occupied burrow or pit within 7 blocks, or a
 * predator of this package within 9; if found it walks 10-14 blocks away from it. Together with the path-type
 * registration (occupied pits/burrows are DAMAGING, triplines and pit slopes are avoided) wandering workers recognise
 * and keep clear of predator habitats instead of stumbling into them.
 */
public class AvoidPredatorHabitatGoal extends Goal {
    private final PathfinderMob mob;
    private int clock;
    private Vec3 away;

    public AvoidPredatorHabitatGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (++clock < 40 || !(mob.level() instanceof ServerLevel level)) return false;
        clock = 0;
        Vec3 danger = null;
        BlockPos lair = PredatorLairIndex.nearestOccupied(level, mob.blockPosition(), 7);
        if (lair != null) danger = Vec3.atCenterOf(lair);
        else {
            var predators = level.getEntitiesOfClass(AbstractPredator.class, mob.getBoundingBox().inflate(9), p -> p.isAlive());
            if (!predators.isEmpty()) danger = predators.getFirst().position();
        }
        if (danger == null) return false;
        away = DefaultRandomPos.getPosAway(mob, 14, 7, danger);
        return away != null;
    }

    @Override public void start() { mob.getNavigation().moveTo(away.x, away.y, away.z, 1.15); }
    @Override public boolean canContinueToUse() { return !mob.getNavigation().isDone(); }
}
