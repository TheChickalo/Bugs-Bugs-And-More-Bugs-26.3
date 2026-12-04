package net.chickalo.bugsbugsandmorebugs.entity.predator.ai;

import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorEcology;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** Picks prey from a species tag, only while hungry and only when the ecology guard allows it. */
public class HuntPreyGoal extends NearestAttackableTargetGoal<LivingEntity> {
    private final AbstractPredator predator;

    public HuntPreyGoal(AbstractPredator predator, TagKey<EntityType<?>> prey) {
        super(predator, LivingEntity.class, 20, true, false,
            (target, level) -> target.getType().builtInRegistryHolder().is(prey) && predator.withinLeash(target.position())
                && PredatorEcology.mayHunt(predator, target, level));
        this.predator = predator;
    }

    @Override
    public boolean canUse() {
        return predator.isHungry() && !predator.isBusy() && predator.getTarget() == null && super.canUse();
    }
}
