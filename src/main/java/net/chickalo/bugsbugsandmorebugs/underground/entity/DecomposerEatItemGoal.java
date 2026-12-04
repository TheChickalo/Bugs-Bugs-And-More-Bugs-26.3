package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;

/**
 * Shared ground-foraging goal for {@link AbstractDecomposerEntity} subclasses: finds the nearest
 * dropped item matching the entity's own {@link AbstractDecomposerEntity#foodTag()}, walks to it, and
 * eats one unit from the stack. Written once here instead of duplicated per creature.
 */
public class DecomposerEatItemGoal extends Goal {
    private final AbstractDecomposerEntity decomposer;
    private ItemEntity target;

    public DecomposerEatItemGoal(AbstractDecomposerEntity decomposer) {
        this.decomposer = decomposer;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!decomposer.eatCooldownReady() || !decomposer.canEatMore()) return false;
        AABB area = decomposer.getBoundingBox().inflate(UndergroundTuning.SPRINGTAIL_EAT_SEARCH_RADIUS);
        List<ItemEntity> found = decomposer.level().getEntitiesOfClass(ItemEntity.class, area,
                item -> item.isAlive() && !item.getItem().isEmpty() && item.getItem().is(decomposer.foodTag()));
        if (found.isEmpty()) return false;
        found.sort((a, b) -> Double.compare(a.distanceToSqr(decomposer), b.distanceToSqr(decomposer)));
        target = found.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && target.isAlive() && decomposer.canEatMore();
    }

    @Override
    public void start() {
        if (target != null) decomposer.getNavigation().moveTo(target, 1.0);
    }

    @Override
    public void stop() {
        target = null;
        decomposer.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null) return;
        decomposer.getLookControl().setLookAt(target);
        if (decomposer.distanceToSqr(target) <= 2.25) {
            target.getItem().shrink(1);
            if (target.getItem().isEmpty()) target.discard();
            decomposer.swallowOneFoodItem();
            target = null;
        } else {
            decomposer.getNavigation().moveTo(target, 1.0);
        }
    }
}
