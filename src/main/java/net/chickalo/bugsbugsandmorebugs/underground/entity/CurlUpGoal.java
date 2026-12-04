package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;

/**
 * See {@link Curlable}. Generic over any Mob implementing it, so Cave Isopod and Giant Millipede
 * share one real implementation instead of two copies with slightly different bugs.
 */
public class CurlUpGoal extends Goal {
    private static final Identifier ARMOR_MODIFIER_ID = Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "curl_up_armor");
    private static final Identifier KNOCKBACK_MODIFIER_ID = Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "curl_up_knockback_resistance");

    private final Curlable curlable;
    private int curlTicks;

    public CurlUpGoal(Curlable curlable) {
        this.curlable = curlable;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Mob mob = curlable.self();
        if (mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 20) return true;
        AABB area = mob.getBoundingBox().inflate(curlable.curlThreatRange());
        return !mob.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e.getType().builtInRegistryHolder().is(curlable.curlThreatTag())).isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return curlTicks > 0;
    }

    @Override
    public void start() {
        Mob mob = curlable.self();
        curlTicks = curlable.curlMinTicks() + mob.getRandom().nextInt(curlable.curlMaxTicks() - curlable.curlMinTicks() + 1);
        curlable.setCurled(true);
        var armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null && !armor.hasModifier(ARMOR_MODIFIER_ID)) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_MODIFIER_ID, curlable.curlArmorBonus(), AttributeModifier.Operation.ADD_VALUE));
        }
        var knockback = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null && !knockback.hasModifier(KNOCKBACK_MODIFIER_ID)) {
            knockback.addTransientModifier(new AttributeModifier(KNOCKBACK_MODIFIER_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void tick() {
        curlTicks--;
    }

    @Override
    public void stop() {
        Mob mob = curlable.self();
        curlable.setCurled(false);
        var armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_MODIFIER_ID);
        var knockback = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) knockback.removeModifier(KNOCKBACK_MODIFIER_ID);
    }
}
