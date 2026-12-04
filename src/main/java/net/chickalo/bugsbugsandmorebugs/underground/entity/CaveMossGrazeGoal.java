package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.chickalo.bugsbugsandmorebugs.entity.cavesnail.CaveSnailEntity;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.EnumSet;

/**
 * Autonomous cave-moss grazing for the Cave Snail (Revision 2 #6): an environmental, non-player food
 * source that mirrors vanilla's EatBlockGoal pattern but targets {@code #bugsbugsandmorebugs:cave_snail_grazing}
 * instead of grass, so it doesn't piggyback on (or affect) sheep/horse grazing at all. Eating consumes the
 * moss block (respecting the mobGriefing game rule, same as vanilla grazing) and, on a cooldown, makes the
 * snail breeding-ready the way a player feeding it would -- a renewable path to breeding that doesn't
 * require a player to be present, distinct from SnailEntity's inherited direct-feeding TemptGoal.
 */
public class CaveMossGrazeGoal extends Goal {
    private final CaveSnailEntity snail;
    private int eatAnimationTick;
    private int cooldown;

    public CaveMossGrazeGoal(CaveSnailEntity snail) {
        this.snail = snail;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        if (snail.isBaby() || snail.isInLove() || snail.getRandom().nextInt(200) != 0) return false;
        BlockPos pos = snail.blockPosition();
        return snail.level().getBlockState(pos).is(UndergroundTags.CAVE_SNAIL_GRAZING)
                || snail.level().getBlockState(pos.below()).is(UndergroundTags.CAVE_SNAIL_GRAZING);
    }

    @Override
    public boolean canContinueToUse() { return eatAnimationTick > 0; }

    @Override
    public void start() {
        eatAnimationTick = 32;
        snail.getNavigation().stop();
        snail.level().broadcastEntityEvent(snail, (byte) 10);
    }

    @Override
    public void stop() { eatAnimationTick = 0; cooldown = UndergroundTuning.CAVE_SNAIL_GRAZE_COOLDOWN; }

    @Override
    public void tick() {
        eatAnimationTick = Math.max(0, eatAnimationTick - 1);
        if (eatAnimationTick != 4) return;
        BlockPos pos = snail.blockPosition();
        BlockPos mossPos = snail.level().getBlockState(pos).is(UndergroundTags.CAVE_SNAIL_GRAZING) ? pos : pos.below();
        if (!snail.level().getBlockState(mossPos).is(UndergroundTags.CAVE_SNAIL_GRAZING)) return;
        if (snail.level() instanceof ServerLevel server) {
            if (server.getGameRules().get(GameRules.MOB_GRIEFING)) {
                server.destroyBlock(mossPos, false);
            }
            snail.ate();
            snail.setInLove(null);
        }
    }
}
