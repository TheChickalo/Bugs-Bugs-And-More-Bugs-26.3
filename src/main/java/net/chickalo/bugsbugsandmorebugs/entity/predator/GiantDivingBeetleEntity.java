package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.HuntPreyGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.PredatorMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TryFindLiquidGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Giant Diving Beetle: pool predator. Carries an air store under its wing covers that runs out after
 * ~2 minutes underwater; it then swims up, hangs tail-first at the surface (SURFACE, 2 s, bubble pulse),
 * refills and dives (DIVE). That surfacing is the observation window: watch a pool for a minute
 * before swimming in. While hunting it leaves rising bubble trails.
 *
 * It only targets players who are in its water, never leaves the water to chase, and crawls back to
 * water if stranded. Prey: small fish and tadpoles (tag), with the shared ecology limits.
 */
public class GiantDivingBeetleEntity extends AbstractPredator {
    private int air = PredatorTuning.BEETLE_AIR_MAX;

    public GiantDivingBeetleEntity(EntityType<? extends GiantDivingBeetleEntity> type, Level level) {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, 0.14F, 0.35F, false);
        lookControl = new SmoothSwimmingLookControl(this, 20);
        setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override public PredatorTuning.Profile profile() { return PredatorTuning.DIVING_BEETLE; }

    @Override protected PathNavigation createNavigation(Level level) { return new AmphibiousPathNavigation(this, level); }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return false; }

    public float airFraction() { return air / (float) PredatorTuning.BEETLE_AIR_MAX; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceForAirGoal());
        goalSelector.addGoal(1, new PredatorMeleeGoal(this, 1.6) {
            @Override public boolean canUse() { return isInWater() && super.canUse(); }
            @Override public boolean canContinueToUse() { return isInWater() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(2, new TryFindLiquidGoal(this, FluidTags.WATER));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 40) {
            @Override public boolean canUse() { return isInWater() && super.canUse(); }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
            (target, level) -> target.isInWater() && isInWater() && withinLeash(target.position())));
        targetSelector.addGoal(3, new HuntPreyGoal(this, PredatorTags.DIVING_BEETLE_PREY) {
            @Override public boolean canUse() { return isInWater() && super.canUse(); }
        });
    }

    /** Large still pools only: water column at least 3 deep and roughly 60+ water blocks around. */
    public static boolean canSpawn(EntityType<GiantDivingBeetleEntity> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getFluidState(pos.below()).is(FluidTags.WATER)
            /* two-block depth is sufficient */) return false;
        int water = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) water++;
        }
        return water >= 30 && PredatorSpawnRules.commonNatural(level, reason, pos, random, false, 10, PredatorTags.DIVING_BEETLE_HABITAT)
            && PredatorSpawnRules.speciesDensityOk(level, pos, type, 20, 1);
    }

    @Override
    protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
        moveRelative(getSpeed(), input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (isEyeInFluid(FluidTags.WATER)) air = Math.max(0, air - 1);
        else air = Math.min(PredatorTuning.BEETLE_AIR_MAX, air + 40);
        if (getTarget() != null && isInWater() && tickCount % 6 == 0) {
            server.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + 0.2, getZ(), 2, 0.15, 0.05, 0.15, 0.02);
        }
        LivingEntity t = getTarget();
        if (t != null && (!t.isInWater() || !withinLeash(t.position()))) setTarget(null);
    }

    @Override
    protected void onPoseFinished(ServerLevel level, PredatorPose finished) {
        if (finished == PredatorPose.ATTACK_PREP && strikeTarget != null) {
            Vec3 lunge = strikeTarget.position().subtract(position()).normalize().scale(0.45);
            setDeltaMovement(getDeltaMovement().add(lunge));
        }
        if (finished == PredatorPose.SURFACE) { setPredatorPose(PredatorPose.DIVE, 20); return; }
        if (finished == PredatorPose.DIVE) { setDeltaMovement(getDeltaMovement().add(0, -0.2, 0)); setPredatorPose(PredatorPose.IDLE, 0); return; }
        super.onPoseFinished(level, finished);
    }

    @Override
    protected void updateGait(ServerLevel level) {
        if (!isInWater()) setGait(PredatorGait.CRAWL);
        else if (getTarget() != null) setGait(PredatorGait.ACCELERATE);
        else setGait(PredatorGait.SWIM);
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override protected SoundEvent getSwimSound() { return SoundEvents.FISH_SWIM; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Air", air);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        air = Math.clamp(in.getIntOr("Air", PredatorTuning.BEETLE_AIR_MAX), 0, PredatorTuning.BEETLE_AIR_MAX);
    }

    /** Rise to the surface film when the air store runs low (abandons the hunt). */
    private final class SurfaceForAirGoal extends Goal {
        private @Nullable BlockPos surface;
        SurfaceForAirGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (air > PredatorTuning.BEETLE_SURFACE_AT || !isInWater() || isBusy()) return false;
            surface = null;
            BlockPos p = blockPosition();
            for (int i = 0; i < 24 && level().getFluidState(p).is(FluidTags.WATER); i++) p = p.above();
            if (!level().getBlockState(p).isAir()) return false;
            surface = p.below();
            return true;
        }

        @Override public void start() { setTarget(null); }
        @Override public boolean canContinueToUse() { return surface != null && predatorPose() != PredatorPose.SURFACE && air < PredatorTuning.BEETLE_AIR_MAX; }

        @Override
        public void tick() {
            if (surface == null) return;
            Vec3 goal = Vec3.atCenterOf(surface).add(0, 0.25, 0);
            Vec3 d = goal.subtract(position());
            if (!isEyeInFluid(FluidTags.WATER) || d.lengthSqr() < 0.5) {
                setDeltaMovement(Vec3.ZERO);
                setPredatorPose(PredatorPose.SURFACE, 40);
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.5, getZ(), 8, 0.3, 0.05, 0.3, 0.02);
                }
                surface = null;
                return;
            }
            setDeltaMovement(d.normalize().scale(0.12));
        }

        @Override public void stop() { surface = null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
    }
}
