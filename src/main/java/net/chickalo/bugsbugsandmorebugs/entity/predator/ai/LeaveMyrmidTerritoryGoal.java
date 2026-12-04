package net.chickalo.bugsbugsandmorebugs.entity.predator.ai;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.MyrmidTerritoryIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** Predators inside an occupied Myrmid settlement walk out of it (checked every 5 s; den-bound predators stay put). */
public class LeaveMyrmidTerritoryGoal extends Goal {
    private final AbstractPredator mob;
    private int clock;
    private Vec3 away;

    public LeaveMyrmidTerritoryGoal(AbstractPredator mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isBusy() || mob.isDenBound() || ++clock < 100) return false;
        clock = 0;
        if (!(mob.level() instanceof ServerLevel level)) return false;
        String colony = MyrmidTerritoryIndex.occupiedColonyAt(level, mob.blockPosition(), 0);
        if (colony == null) return false;
        BlockPos from = MyrmidTerritoryIndex.nearestElement(level, colony, mob.blockPosition());
        if (from == null) return false;
        away = DefaultRandomPos.getPosAway(mob, 16, 6, Vec3.atCenterOf(from));
        if (away != null) mob.setHome(BlockPos.containing(away));
        return away != null;
    }

    @Override public void start() { mob.setTarget(null); mob.getNavigation().moveTo(away.x, away.y, away.z, 1.1); }
    @Override public boolean canContinueToUse() { return !mob.getNavigation().isDone(); }
}
