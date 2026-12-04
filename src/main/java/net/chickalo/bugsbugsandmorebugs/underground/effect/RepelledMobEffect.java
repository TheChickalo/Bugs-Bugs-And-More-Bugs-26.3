package net.chickalo.bugsbugsandmorebugs.underground.effect;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Repellent Salve's effect. Honest about what it actually does: every few ticks it clears the
 * current target of any nearby mob in {@code #bugsbugsandmorebugs:repelled_by_salve} that is
 * currently targeting the affected player, so hostile arthropods repeatedly lose interest rather
 * than becoming truly unable to perceive the player. It is a best-effort deterrent (the mob can
 * still notice and re-target between checks), not a guaranteed invisibility effect -- this is a
 * deliberate, non-invasive implementation that needs no mixin into the predator package's own AI
 * goals. The tag is curated elsewhere (Revision 2 #7) to include only intended hostile arthropods
 * and to exclude the passive adult Antlion and both Myrmid castes.
 */
public class RepelledMobEffect extends MobEffect {
    public RepelledMobEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        AABB area = mob.getBoundingBox().inflate(UndergroundTuning.REPELLENT_RADIUS);
        List<Mob> nearby = level.getEntitiesOfClass(Mob.class, area, e -> e.getType().builtInRegistryHolder().is(UndergroundTags.REPELLED_BY_SALVE));
        for (Mob hostile : nearby) {
            if (hostile.getTarget() == mob) hostile.setTarget(null);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        // every 10 ticks (0.5s): frequent enough that a repelled mob never gets a meaningful
        // window to attack, cheap enough to run on every affected player.
        return tickCount % 10 == 0;
    }
}
