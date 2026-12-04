package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidWorkerEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.HuntPreyGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.LeaveMyrmidTerritoryGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.PredatorMeleeGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.ReturnHomeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Cave Centipede: common roaming hunter. Rhyolite (variant 0) is small and quick; Schist (variant 1) is
 * longer, armoured, and may (rarely) inject a short venom. Climbs walls like a spider.
 *
 * Player encounter: notices players within 7 blocks -> THREAT display (1.6 s, rears up, forcipules spread).
 * Back off and it calms down; keep approaching (within 4.5) or hit it and it attacks with a 0.5-0.6 s telegraph.
 */
public class CaveCentipedeEntity extends AbstractPredator {
    public static final int RHYOLITE = 0, SCHIST = 1;
    private int threatenedFor;
    private @Nullable UUID threatened;
    private final Map<LivingEntity, Long> venomCooldown = new WeakHashMap<>();

    public CaveCentipedeEntity(EntityType<? extends CaveCentipedeEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public PredatorTuning.Profile profile() {
        return variant() == SCHIST ? PredatorTuning.CENTIPEDE_SCHIST : PredatorTuning.CENTIPEDE_RHYOLITE;
    }

    @Override protected boolean usesSchistTierBonus() { return false; }

    @Override
    protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }

    @Override
    public boolean onClimbable() { return horizontalCollision && !isBusy(); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, MyrmidWorkerEntity.class, 8.0F, 1.0, 1.25,
            e -> getTarget() != e && level().getEntitiesOfClass(MyrmidWorkerEntity.class, e.getBoundingBox().inflate(6)).size() >= 3));
        goalSelector.addGoal(2, new PredatorMeleeGoal(this, 1.35));
        goalSelector.addGoal(3, new LeaveMyrmidTerritoryGoal(this));
        goalSelector.addGoal(4, new ThreatDisplayGoal());
        goalSelector.addGoal(5, new ReturnHomeGoal(this, 0.9));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new HuntPreyGoal(this, PredatorTags.CENTIPEDE_PREY));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        setVariant(PredatorSpawnRules.isSchist(blockPosition()) ? SCHIST : RHYOLITE);
        refreshDimensions();
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        refreshDimensions();
    }

    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        // Rhyolite 0.9 x 0.35, Schist 1.3 x 0.45 (the body is longer than the box; legs/antennae overhang like the cave beetle)
        return variant() == SCHIST ? net.minecraft.world.entity.EntityDimensions.scalable(1.3F, 0.45F)
                                   : net.minecraft.world.entity.EntityDimensions.scalable(0.9F, 0.35F);
    }

    public static boolean canSpawn(EntityType<CaveCentipedeEntity> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        return PredatorSpawnRules.sturdyFloor(level, pos)
            && PredatorSpawnRules.commonNatural(level, reason, pos, random, true, 12, PredatorTags.CENTIPEDE_HABITAT)
            && (reason != EntitySpawnReason.NATURAL || PredatorSpawnRules.speciesDensityOk(level, pos, type, 32, 3));
    }

    @Override
    protected void updateGait(ServerLevel level) {
        if (onClimbable() && getDeltaMovement().y > 0.01) setGait(PredatorGait.CLIMB);
        else if (getTarget() != null && getDeltaMovement().horizontalDistanceSqr() > 0.012) setGait(PredatorGait.RUN);
        else setGait(PredatorGait.GROUND);
    }

    @Override
    protected void onTelegraph(LivingEntity target) {
        playSound(SoundEvents.SILVERFISH_AMBIENT, 0.9F, 0.55F + random.nextFloat() * 0.1F);
    }

    @Override
    protected void onStrikeLanded(ServerLevel level, LivingEntity target) {
        // Schist venom: 25% chance, Normal 3 s / Hard 5 s of Poison I, never on Easy/Peaceful,
        // never refreshed while already poisoned and at most once per 10 s per target.
        if (variant() != SCHIST || level.getDifficulty().getId() < Difficulty.NORMAL.getId()) return;
        if (target.hasEffect(MobEffects.POISON) || random.nextFloat() >= PredatorTuning.SCHIST_VENOM_CHANCE) return;
        long now = level.getGameTime();
        Long last = venomCooldown.get(target);
        if (last != null && now - last < PredatorTuning.VENOM_TARGET_COOLDOWN) return;
        venomCooldown.put(target, now);
        int ticks = level.getDifficulty() == Difficulty.HARD ? PredatorTuning.VENOM_TICKS_HARD : PredatorTuning.VENOM_TICKS_NORMAL;
        target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 0), this);
    }

    @Override
    protected void onPreyKilled(ServerLevel level, LivingEntity prey) {
        setPredatorPose(PredatorPose.FEED, PredatorTuning.FEED_TICKS);
    }

    @Override
    protected void onProvoked(ServerLevel level, LivingEntity attacker) {
        super.onProvoked(level, attacker);
        threatenedFor = 0;
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        refreshDimensions();
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override public float getVoicePitch() { return variant() == SCHIST ? 0.6F : 0.8F; }

    /**
     * Readable warning: rear up facing the player instead of attacking on sight. Escalates only if the
     * player keeps closing in during the display; walking away resets it.
     */
    private final class ThreatDisplayGoal extends Goal {
        private @Nullable Player player;

        ThreatDisplayGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null || isBusy() || !(level() instanceof ServerLevel)) return false;
            double range = PredatorTuning.CENTIPEDE_THREAT_RANGE;
            player = level().getNearestPlayer(CaveCentipedeEntity.this, range);
            if (player == null || player.isCreative() || player.isSpectator()) return false;
            if (player.isShiftKeyDown() && distanceToSqr(player) > sq(range * 0.5)) return false;
            return withinLeash(player.position());
        }

        @Override
        public void start() {
            getNavigation().stop();
            setPredatorPose(PredatorPose.THREAT, PredatorTuning.CENTIPEDE_THREAT_TICKS);
            playSound(SoundEvents.SILVERFISH_AMBIENT, 1.0F, 0.5F);
            if (player != null && player.getUUID().equals(threatened)) threatenedFor++;
            else { threatened = player == null ? null : player.getUUID(); threatenedFor = 1; }
        }

        @Override
        public boolean canContinueToUse() { return player != null && player.isAlive() && predatorPose() == PredatorPose.THREAT; }

        @Override
        public void tick() {
            if (player == null) return;
            getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (level() instanceof ServerLevel server && tickCount % 8 == 0) {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), 1, 0.15, 0.05, 0.15, 0.0);
            }
            // escalate: player closed to engage range during the display, or ignored two displays in a row
            if (distanceToSqr(player) <= sq(PredatorTuning.CENTIPEDE_ENGAGE_RANGE) || threatenedFor >= 3) {
                setTarget(player);
                setPredatorPose(PredatorPose.IDLE, 0);
            }
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }
    }
}
