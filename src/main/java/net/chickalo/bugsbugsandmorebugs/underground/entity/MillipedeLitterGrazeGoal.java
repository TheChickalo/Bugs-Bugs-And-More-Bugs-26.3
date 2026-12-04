package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedeEntity;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundBlocks;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.EnumSet;

/**
 * Giant Millipede's primary food source: fallen-leaf-litter BLOCKS on the ground (tagged
 * {@link UndergroundTags#MILLIPEDE_LITTER}), not just loose dropped items -- matches the manifest's own
 * {@code MILLIPEDE_BLOCK_EAT_COOLDOWN} and {@code MILLIPEDE_ENRICH_CHANCE} tuning, which only make
 * sense for a block-grazing behavior. Credits a swallowed food unit to the shared decomposer economy
 * ({@link AbstractDecomposerEntity#swallowOneFoodItem()}) exactly like eating a dropped item would,
 * and on a lucky graze enriches the soil underneath into {@code Enriched Loam} if that block is tagged
 * {@link UndergroundTags#MILLIPEDE_ENRICHABLE} -- a small, deliberate ecosystem touch: decomposers feed
 * the soil they stand on. Modelled closely on {@link CaveMossGrazeGoal}'s structure.
 */
public class MillipedeLitterGrazeGoal extends Goal {
    private final GiantMillipedeEntity millipede;
    private int eatAnimationTick;
    private int cooldown;

    public MillipedeLitterGrazeGoal(GiantMillipedeEntity millipede) {
        this.millipede = millipede;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        if (!millipede.canEatMore() || millipede.getRandom().nextInt(100) != 0) return false;
        return litterPos() != null;
    }

    @Override
    public boolean canContinueToUse() { return eatAnimationTick > 0; }

    @Override
    public void start() {
        eatAnimationTick = 20;
        millipede.getNavigation().stop();
        millipede.onGrazeStart();
    }

    @Override
    public void stop() {
        eatAnimationTick = 0;
        cooldown = UndergroundTuning.MILLIPEDE_BLOCK_EAT_COOLDOWN;
    }

    @Override
    public void tick() {
        eatAnimationTick = Math.max(0, eatAnimationTick - 1);
        if (eatAnimationTick != 4) return;
        BlockPos pos = litterPos();
        if (pos == null) return;
        if (!(millipede.level() instanceof ServerLevel server)) return;
        if (server.getGameRules().get(GameRules.MOB_GRIEFING)) {
            server.destroyBlock(pos, false);
        }
        millipede.swallowOneFoodItem();
        if (millipede.getRandom().nextFloat() < UndergroundTuning.MILLIPEDE_ENRICH_CHANCE) {
            BlockPos below = pos.below();
            if (server.getBlockState(below).is(UndergroundTags.MILLIPEDE_ENRICHABLE)) {
                server.setBlock(below, UndergroundBlocks.ENRICHED_LOAM.defaultBlockState(), 3);
            }
        }
    }

    private BlockPos litterPos() {
        BlockPos pos = millipede.blockPosition();
        if (millipede.level().getBlockState(pos).is(UndergroundTags.MILLIPEDE_LITTER)) return pos;
        BlockPos below = pos.below();
        if (millipede.level().getBlockState(below).is(UndergroundTags.MILLIPEDE_LITTER)) return below;
        return null;
    }
}
