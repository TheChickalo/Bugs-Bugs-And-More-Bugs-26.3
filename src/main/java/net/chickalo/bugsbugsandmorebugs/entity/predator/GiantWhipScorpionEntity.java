package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.HuntPreyGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.LeaveMyrmidTerritoryGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.PredatorMeleeGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.ReturnHomeGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.FilamentSeismographBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Giant Whip Scorpion: territorial Schist predator that lives on walls and ceilings.
 *
 * Surface attachment (FLOOR / WALL / CEILING) is synchronized and drives both physics (no gravity while
 * attached, support re-checked every half second) and rendering (the renderer turns the body onto the
 * surface). While perched it shuffles sideways along walls or across the ceiling.
 *
 * Sensing is shown, not hidden: moving players within 12 blocks (4 if sneaking - stillness or sneaking
 * avoids it) make it PROBE, sweeping its whip legs toward them with small sparks at the tips.
 * Within 8 blocks it gives a TERRITORIAL WARNING (raised body, palps pumping, 2 s). Approach to 4.5 blocks
 * after a warning, or hit it, and it cocks its palps (0.7 s telegraph), drops off its perch and strikes.
 */
public class GiantWhipScorpionEntity extends AbstractPredator {
    public static final int FLOOR = 0, WALL = 1, CEILING = 2;
    public static final int SCHIST = 0, GLOWWORM = 1;
    private static final EntityDataAccessor<Integer> ATTACH = SynchedEntityData.defineId(GiantWhipScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACH_FACE = SynchedEntityData.defineId(GiantWhipScorpionEntity.class, EntityDataSerializers.INT);

    private int senseClock, calmTicks, warnings;
    private @Nullable Vec3 shuffleTarget;

    public GiantWhipScorpionEntity(EntityType<? extends GiantWhipScorpionEntity> type, Level level) {
        super(type, level);
    }

    @Override public PredatorTuning.Profile profile() { return PredatorTuning.WHIP_SCORPION; }
    @Override protected boolean usesSchistTierBonus() { return false; } // already a Schist-tier species

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACH, FLOOR);
        builder.define(ATTACH_FACE, Direction.UP.ordinal());
    }

    public int attachment() { return entityData.get(ATTACH); }
    /** Outward normal of the surface it clings to. */
    public Direction attachFace() { return Direction.from3DDataValue(entityData.get(ATTACH_FACE)); }

    private void attach(int mode, Direction face) {
        entityData.set(ATTACH, mode);
        entityData.set(ATTACH_FACE, face.get3DDataValue());
        setNoGravity(mode != FLOOR);
        setDeltaMovement(Vec3.ZERO);
        if (mode != FLOOR) setHome(blockPosition());
    }

    public void detach() {
        if (attachment() == FLOOR) return;
        entityData.set(ATTACH, FLOOR);
        entityData.set(ATTACH_FACE, Direction.UP.get3DDataValue());
        setNoGravity(false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }

    @Override
    public boolean onClimbable() { return attachment() == FLOOR && horizontalCollision && !isBusy(); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PredatorMeleeGoal(this, 1.25) {
            @Override public boolean canUse() { return super.canUse() && (attachment() == FLOOR || canStartAttack(mob.getTarget())); }
        });
        goalSelector.addGoal(2, new LeaveMyrmidTerritoryGoal(this));
        goalSelector.addGoal(3, new SurfaceShuffleGoal());
        goalSelector.addGoal(4, new SeekPerchGoal());
        goalSelector.addGoal(5, new ReturnHomeGoal(this, 0.9));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override public boolean canUse() { return attachment() == FLOOR && super.canUse(); }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new HuntPreyGoal(this, PredatorTags.WHIP_SCORPION_PREY));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        setVariant(level.getBiome(blockPosition()).is(PredatorTags.WHIP_SCORPION_RARE_HABITAT) ? GLOWWORM : SCHIST);
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos wall = blockPosition().relative(d);
            if (level.getBlockState(wall).isFaceSturdy(level, wall, d.getOpposite())) { attach(WALL, d.getOpposite()); break; }
        }
        return data;
    }

    /** Spawns where there is a wall to cling to, in Schist only, one per 24 blocks. */
    public static boolean canSpawn(EntityType<GiantWhipScorpionEntity> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        if (!PredatorSpawnRules.isSchist(pos) || !PredatorSpawnRules.sturdyFloor(level, pos)) return false;
        boolean wall = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos w = pos.relative(d);
            if (level.getBlockState(w).isFaceSturdy(level, w, d.getOpposite())) { wall = true; break; }
        }
        return wall && PredatorSpawnRules.commonNatural(level, reason, pos, random, true, 14,
                PredatorTags.WHIP_SCORPION_HABITAT, PredatorTags.WHIP_SCORPION_RARE_HABITAT)
            && PredatorSpawnRules.speciesDensityOk(level, pos, type, 24, 1);
    }

    // ------------------------------------------------------------------ ticking
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (attachment() != FLOOR) {
            if (shuffleTarget == null) setDeltaMovement(Vec3.ZERO);
            if (tickCount % 10 == 0 && !supported()) detach();
        }
        if (++senseClock >= 10) { senseClock = 0; sense(server); }
    }

    private boolean supported() {
        Direction face = attachFace();
        if (attachment() == CEILING) {
            BlockPos above = BlockPos.containing(getX(), getY() + getBbHeight() + 0.15, getZ());
            return level().getBlockState(above).isFaceSturdy(level(), above, Direction.DOWN);
        }
        Vec3 probe = position().add(0, getBbHeight() * 0.5, 0).relative(face.getOpposite(), getBbWidth() * 0.5 + 0.2);
        BlockPos wall = BlockPos.containing(probe);
        return level().getBlockState(wall).isFaceSturdy(level(), wall, face);
    }

    /** Vibration sensing - deliberately visible (PROBE clip + sparks at the whip tips). */
    private void sense(ServerLevel level) {
        if (getTarget() != null || isBusy()) return;
        Player best = null;
        double bestD = Double.MAX_VALUE;
        for (Player p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !FilamentSeismographBlock.moving(p)) continue;
            double range = p.isShiftKeyDown() ? PredatorTuning.WHIP_SENSE_RANGE_SNEAKING : PredatorTuning.WHIP_SENSE_RANGE;
            double d = distanceToSqr(p);
            if (d <= range * range && d < bestD) { best = p; bestD = d; }
        }
        if (best == null) {
            if (++calmTicks > 6) { warnings = 0; if (predatorPose() == PredatorPose.PROBE) setPredatorPose(PredatorPose.IDLE, 0); }
            return;
        }
        calmTicks = 0;
        getLookControl().setLookAt(best, 20.0F, 20.0F);
        Vec3 tip = position().add(getLookAngle().scale(1.6)).add(0, 0.2, 0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, 1, 0.2, 0.05, 0.2, 0.0);
        double d = Math.sqrt(bestD);
        if (warnings > 0 && d <= PredatorTuning.WHIP_ENGAGE_RANGE) {
            setTarget(best);
            setPredatorPose(PredatorPose.IDLE, 0);
        } else if (d <= PredatorTuning.WHIP_WARNING_RANGE) {
            warnings++;
            setPredatorPose(PredatorPose.WARNING, PredatorTuning.WHIP_WARNING_TICKS);
            playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.45F);
        } else if (predatorPose() != PredatorPose.PROBE) {
            setPredatorPose(PredatorPose.PROBE, 48);
        }
    }

    @Override
    protected void onPoseFinished(ServerLevel level, PredatorPose finished) {
        if (finished == PredatorPose.ATTACK_PREP && attachment() != FLOOR && strikeTarget != null) {
            // Drop from the perch toward the target: the strike follows the fall.
            boolean fromCeiling = attachment() == CEILING;
            detach();
            Vec3 toward = strikeTarget.position().subtract(position()).normalize();
            setDeltaMovement(toward.x * 0.4, fromCeiling ? -0.1 : 0.15, toward.z * 0.4);
        }
        if (finished == PredatorPose.PROBE) { setPredatorPose(PredatorPose.IDLE, 0); return; }
        super.onPoseFinished(level, finished);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        double reach = attachment() == FLOOR ? profile().reach() + 1.5 : 3.5;
        return attackCooldown <= 0 && !isBusy() && target.isAlive() && hasLineOfSight(target) && distanceToSqr(target) <= sq(reach);
    }

    @Override
    protected void onTelegraph(LivingEntity target) { playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.4F); }

    @Override
    protected void updateGait(ServerLevel level) {
        int a = attachment();
        boolean moving = getDeltaMovement().lengthSqr() > 1.0E-4;
        if (a == CEILING) setGait(PredatorGait.CEILING);
        else if (a == WALL) setGait(moving ? PredatorGait.SIDEWAYS : PredatorGait.CLIMB);
        else if (onClimbable()) setGait(PredatorGait.CLIMB);
        else setGait(PredatorGait.GROUND);
    }

    @Override
    protected void onProvoked(ServerLevel level, LivingEntity attacker) {
        super.onProvoked(level, attacker);
        warnings = Math.max(warnings, 1);
        if (attachment() != FLOOR && !isBusy()) detach();
    }

    // ------------------------------------------------------------------ persistence
    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Attach", attachment());
        out.putInt("AttachFace", entityData.get(ATTACH_FACE));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        int mode = Math.clamp(in.getIntOr("Attach", FLOOR), FLOOR, CEILING);
        Direction face = Direction.from3DDataValue(in.getIntOr("AttachFace", Direction.UP.get3DDataValue()));
        if (mode == FLOOR) detach(); else { entityData.set(ATTACH, mode); entityData.set(ATTACH_FACE, face.get3DDataValue()); setNoGravity(true); }
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }

    // ------------------------------------------------------------------ goals
    /** On the floor next to a wall: climb 2-4 blocks and perch; from a wall under a ceiling, sometimes move onto it. */
    private final class SeekPerchGoal extends Goal {
        private double startY;
        private int timeout;
        SeekPerchGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null || isBusy()) return false;
            if (attachment() == WALL) {
                BlockPos above = BlockPos.containing(getX(), getY() + getBbHeight() + 0.6, getZ());
                if (random.nextInt(200) == 0 && level().getBlockState(above).isFaceSturdy(level(), above, Direction.DOWN)) {
                    attach(CEILING, Direction.DOWN);
                }
                return false;
            }
            return attachment() == FLOOR && random.nextInt(120) == 0;
        }

        @Override public void start() {
            startY = getY(); timeout = 160;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            getNavigation().moveTo(getX() + d.getStepX() * 4, getY() + 3, getZ() + d.getStepZ() * 4, 0.9);
        }

        @Override public boolean canContinueToUse() { return attachment() == FLOOR && --timeout > 0 && getTarget() == null; }

        @Override public void tick() {
            if (horizontalCollision && getY() - startY >= 1.5) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos w = BlockPos.containing(position().add(0, getBbHeight() * 0.5, 0).relative(d, getBbWidth() * 0.5 + 0.2));
                    if (level().getBlockState(w).isFaceSturdy(level(), w, d.getOpposite())) {
                        getNavigation().stop();
                        attach(WALL, d.getOpposite());
                        timeout = 0;
                        return;
                    }
                }
            }
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }
    }

    /** Short sideways scuttles along the wall plane or across the ceiling, staying supported. */
    private final class SurfaceShuffleGoal extends Goal {
        SurfaceShuffleGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (attachment() == FLOOR || isBusy() || getTarget() != null || random.nextInt(80) != 0) return false;
            Direction face = attachFace();
            Vec3 step;
            if (attachment() == CEILING) {
                step = new Vec3(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            } else {
                Direction side = random.nextBoolean() ? face.getClockWise() : face.getCounterClockWise();
                step = Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(1 + random.nextInt(3)).add(0, random.nextInt(3) - 1, 0);
            }
            Vec3 target = position().add(step);
            if (!withinLeash(target)) return false;
            shuffleTarget = target;
            return true;
        }

        @Override public boolean canContinueToUse() { return shuffleTarget != null && attachment() != FLOOR && !isBusy() && getTarget() == null; }

        @Override
        public void tick() {
            if (shuffleTarget == null) return;
            Vec3 delta = shuffleTarget.subtract(position());
            if (delta.lengthSqr() < 0.01 || !supported()) { stop(); return; }
            Vec3 v = delta.normalize().scale(0.06);
            setDeltaMovement(v);
            move(net.minecraft.world.entity.MoverType.SELF, v);
            if (!supported()) { move(net.minecraft.world.entity.MoverType.SELF, v.reverse()); stop(); }
        }

        @Override public void stop() { shuffleTarget = null; setDeltaMovement(Vec3.ZERO); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
    }
}
