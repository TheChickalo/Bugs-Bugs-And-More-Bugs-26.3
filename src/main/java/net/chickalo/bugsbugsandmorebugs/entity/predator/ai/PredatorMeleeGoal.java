package net.chickalo.bugsbugsandmorebugs.entity.predator.ai;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Approach the target, then hand over to the telegraphed attack cycle in {@link AbstractPredator}. Never leaves the leash. */
public class PredatorMeleeGoal extends Goal {
    protected final AbstractPredator mob;
    private final double speed;
    private int repath;

    public PredatorMeleeGoal(AbstractPredator mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    protected boolean valid(LivingEntity target) {
        if (target == null || !target.isAlive()) return false;
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        return mob.withinLeash(target.position());
    }

    @Override public boolean canUse() { return valid(mob.getTarget()) && !mob.isBusy(); }
    @Override public boolean canContinueToUse() { return valid(mob.getTarget()); }
    @Override public void start() { repath = 0; }
    @Override public void stop() { mob.getNavigation().stop(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || mob.isBusy()) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (mob.canStartAttack(target)) {
            mob.beginAttack(target);
            return;
        }
        if (--repath <= 0) {
            repath = 6 + mob.getRandom().nextInt(5);
            mob.getNavigation().moveTo(target, speed);
        }
    }
}
