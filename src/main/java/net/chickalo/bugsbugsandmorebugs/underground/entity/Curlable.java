package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * Shared "curl into a defensive ball" behavior for Cave Isopod and Giant Millipede: both go rigid and
 * take an armor bonus plus knockback immunity when threatened or hurt, per Revision 2 #6/#8's stats
 * table ("curled: +8" / "curled: +10", "knockback resistance 1.0"). Implemented once as
 * {@link CurlUpGoal} against this small interface rather than duplicated per species.
 */
public interface Curlable {
    boolean isCurled();
    void setCurled(boolean curled);
    double curlArmorBonus();
    TagKey<EntityType<?>> curlThreatTag();
    double curlThreatRange();
    int curlMinTicks();
    int curlMaxTicks();

    /** Cast-and-call helper since Curlable is implemented by Mob subclasses but declares no Mob-typed methods itself. */
    default Mob self() {
        return (Mob) this;
    }
}
