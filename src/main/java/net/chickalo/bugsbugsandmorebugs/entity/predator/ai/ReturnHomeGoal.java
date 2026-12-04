package net.chickalo.bugsbugsandmorebugs.entity.predator.ai;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

/** Walks back toward the territory centre when the predator has wandered (or chased) too far. */
public class ReturnHomeGoal extends Goal {
    private final AbstractPredator mob;
    private final double speed;

    public ReturnHomeGoal(AbstractPredator mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean far() {
        return mob.home().map(h -> h.distToCenterSqr(mob.position()) > (double) mob.profile().territory() * mob.profile().territory()).orElse(false);
    }

    @Override public boolean canUse() { return mob.getTarget() == null && !mob.isBusy() && far(); }
    @Override public boolean canContinueToUse() { return mob.getTarget() == null && !mob.isBusy() && !mob.getNavigation().isDone(); }

    @Override
    public void start() {
        mob.home().ifPresent(h -> mob.getNavigation().moveTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, speed));
    }
}
