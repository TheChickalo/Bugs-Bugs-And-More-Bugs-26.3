package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorEncounters;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorOrigin;
import org.jspecify.annotations.Nullable;

/**
 * Shared predator foundation:
 *  - synchronized pose / gait / variant with a pose stamp, so one-shot clips restart reliably on every client;
 *  - a telegraphed attack cycle (ATTACK_PREP -> ATTACK with a single damage frame -> RECOVER -> cooldown);
 *    damage only lands if the target is still in reach on the hit frame, so every attack can be dodged;
 *  - hunger-gated hunting (see {@link PredatorEcology});
 *  - a persistent home (territory centre, burrow, pit or perch) and den binding;
 *  - Myrmid territory avoidance.
 * Everything is server-authoritative; clients only read synchronized data.
 */
public abstract class AbstractPredator extends Monster implements PredatorAnimated {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(AbstractPredator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE_STAMP = SynchedEntityData.defineId(AbstractPredator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GAIT = SynchedEntityData.defineId(AbstractPredator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(AbstractPredator.class, EntityDataSerializers.INT);

    public final AnimationState[] poseStates = new AnimationState[PredatorPose.values().length];
    private int clientStamp = -1;

    protected int poseTicks;          // remaining ticks of the current timed pose (server)
    protected int poseAge;            // ticks spent in the current pose (server)
    protected int attackCooldown;
    protected @Nullable LivingEntity strikeTarget;
    protected @Nullable BlockPos home;
    protected boolean denBound;       // placed by a den/structure: persistent and tethered
    protected PredatorOrigin origin = PredatorOrigin.NATURAL;
    protected @Nullable String encounterId;
    private boolean enlistPending;    // template-placed with an Encounter id: enlist on first server tick
    protected int hunger = 40;
    private int hungerClock;

    protected AbstractPredator(EntityType<? extends AbstractPredator> type, Level level) {
        super(type, level);
        for (int i = 0; i < poseStates.length; i++) poseStates[i] = new AnimationState();
    }

    public static AttributeSupplier.Builder attributesFor(PredatorTuning.Profile p) {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, p.health())
            .add(Attributes.ATTACK_DAMAGE, p.damage())
            .add(Attributes.ARMOR, p.armor())
            .add(Attributes.MOVEMENT_SPEED, p.speed())
            .add(Attributes.FOLLOW_RANGE, p.follow())
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    /** Current combat profile (variant/depth aware). */
    public abstract PredatorTuning.Profile profile();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, PredatorPose.IDLE.ordinal());
        builder.define(POSE_STAMP, 0);
        builder.define(GAIT, PredatorGait.GROUND.ordinal());
        builder.define(VARIANT, 0);
    }

    // ------------------------------------------------------------------ synced state
    @Override public AnimationState[] poseStates() { return poseStates; }
    @Override public PredatorPose predatorPose() { return PredatorPose.byId(entityData.get(POSE)); }
    @Override public PredatorGait gait() { return PredatorGait.byId(entityData.get(GAIT)); }
    @Override public int variant() { return entityData.get(VARIANT); }
    protected void setVariant(int v) { entityData.set(VARIANT, v); }

    /** Start a pose; ticks <= 0 means "hold until changed". Re-entering the same pose restarts its clip. */
    public void setPredatorPose(PredatorPose pose, int ticks) {
        entityData.set(POSE, pose.ordinal());
        entityData.set(POSE_STAMP, entityData.get(POSE_STAMP) + 1);
        poseTicks = ticks;
        poseAge = 0;
    }

    protected void setGait(PredatorGait gait) {
        if (gait() != gait) entityData.set(GAIT, gait.ordinal());
    }

    public boolean isBusy() { return predatorPose().locksGait; }

    // ------------------------------------------------------------------ home / den
    public Optional<BlockPos> home() { return Optional.ofNullable(home); }
    public void setHome(@Nullable BlockPos pos) { home = pos == null ? null : pos.immutable(); }
    public boolean isDenBound() { return denBound; }
    public void bindToDen(BlockPos pos) { bindToDen(pos, PredatorOrigin.LAIR); }
    public void bindToDen(BlockPos pos, PredatorOrigin why) { setHome(pos); denBound = true; origin = why; setPersistenceRequired(); }
    public PredatorOrigin origin() { return origin; }
    public @Nullable String encounterId() { return encounterId; }
    public void setEncounter(@Nullable String id) { encounterId = id; }

    public boolean withinLeash(Vec3 pos) {
        return home == null || home.distToCenterSqr(pos) <= (double) profile().leash() * profile().leash();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !denBound && super.removeWhenFarAway(distSqr);
    }

    // ------------------------------------------------------------------ hunger
    public boolean isHungry() { return hunger >= PredatorTuning.HUNGER_HUNT_THRESHOLD; }
    public void eat(int value) { hunger = Math.max(0, hunger - value); }

    // ------------------------------------------------------------------ spawning
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        if (home == null) setHome(blockPosition());
        origin = PredatorOrigin.of(reason);
        if (reason == EntitySpawnReason.STRUCTURE) bindToDen(blockPosition(), PredatorOrigin.ENCOUNTER);
        applyDepthTier();
        setHealth(getMaxHealth());
        return data;
    }

    /** Re-applies base attributes from {@link #profile()}; idempotent, also runs after loading. */
    protected void applyDepthTier() {
        PredatorTuning.Profile p = profile();
        double health = p.health(), damage = p.damage();
        if (usesSchistTierBonus() && PredatorSpawnRules.isSchist(home != null ? home : blockPosition())) {
            health *= PredatorTuning.SCHIST_HEALTH_MULTIPLIER;
            damage += PredatorTuning.SCHIST_DAMAGE_BONUS;
        }
        setBase(Attributes.MAX_HEALTH, health);
        setBase(Attributes.ATTACK_DAMAGE, damage);
        setBase(Attributes.ARMOR, p.armor());
        setBase(Attributes.MOVEMENT_SPEED, p.speed());
    }

    /** Species that live in both layers get the generic Schist bonus; centipedes use a dedicated profile instead. */
    protected boolean usesSchistTierBonus() { return true; }

    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
        AttributeInstance inst = getAttribute(attr);
        if (inst != null && inst.getBaseValue() != value) inst.setBaseValue(value);
    }

    // ------------------------------------------------------------------ telegraphed attack cycle
    public boolean canStartAttack(LivingEntity target) {
        return attackCooldown <= 0 && !isBusy() && target.isAlive() && hasLineOfSight(target)
            && distanceToSqr(target) <= sq(profile().reach() + 1.5);
    }

    public void beginAttack(LivingEntity target) {
        strikeTarget = target;
        getNavigation().stop();
        setPredatorPose(PredatorPose.ATTACK_PREP, profile().prepTicks());
        onTelegraph(target);
    }

    /** Hook for species-specific warning sounds/particles at the start of the telegraph. */
    protected void onTelegraph(LivingEntity target) {}

    protected void onPoseFinished(ServerLevel level, PredatorPose finished) {
        switch (finished) {
            case ATTACK_PREP -> {
                if (strikeTarget != null && strikeTarget.isAlive()) setPredatorPose(PredatorPose.ATTACK, profile().attackTicks());
                else setPredatorPose(PredatorPose.IDLE, 0);
            }
            case ATTACK -> {
                setPredatorPose(PredatorPose.RECOVER, profile().recoverTicks());
                attackCooldown = profile().cooldownTicks();
            }
            case FEED, RECOVER, THREAT, WARNING, EMERGE -> setPredatorPose(PredatorPose.IDLE, 0);
            default -> setPredatorPose(PredatorPose.IDLE, 0);
        }
    }

    /** Damage frame: hits only if the target is still within reach - stepping away during the telegraph dodges it. */
    protected void resolveStrike(ServerLevel level) {
        LivingEntity target = strikeTarget;
        if (target == null || !target.isAlive()) return;
        double reach = profile().reach() + getBbWidth() * 0.5 + target.getBbWidth() * 0.5;
        if (distanceToSqr(target) > reach * reach) return;
        boolean wasAlive = target.isAlive();
        if (doHurtTarget(level, target)) {
            onStrikeLanded(level, target);
            if (wasAlive && !target.isAlive() && !(target instanceof Player)) {
                PredatorEcology.recordKill(level, target.getX(), target.getZ());
                eat(PredatorTuning.MEAL_VALUE);
                setTarget(null);
                onPreyKilled(level, target);
            }
        }
    }

    protected void onStrikeLanded(ServerLevel level, LivingEntity target) {}

    protected void onPreyKilled(ServerLevel level, LivingEntity prey) {}

    protected static double sq(double v) { return v * v; }

    // ------------------------------------------------------------------ ticking
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            int stamp = entityData.get(POSE_STAMP);
            PredatorPose pose = predatorPose();
            if (stamp != clientStamp) {
                clientStamp = stamp;
                for (int i = 0; i < poseStates.length; i++) poseStates[i].stop();
                if (pose != PredatorPose.IDLE) poseStates[pose.ordinal()].start(tickCount);
            }
            return;
        }
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (enlistPending && encounterId != null) {
            enlistPending = false;
            PredatorEncounters enc = PredatorEncounters.get(server);
            if (enc.get(encounterId).isEmpty()) enc.registerDefault(encounterId, blockPosition());
            enc.enlist(server, encounterId, this);
        }
        if (attackCooldown > 0) attackCooldown--;
        if (++hungerClock >= PredatorTuning.HUNGER_TICK_INTERVAL) {
            hungerClock = 0;
            hunger = Math.min(PredatorTuning.HUNGER_MAX, hunger + 1);
        }
        poseAge++;
        PredatorPose pose = predatorPose();
        if (pose == PredatorPose.ATTACK && poseAge == profile().hitFrame()) resolveStrike(server);
        if (pose.locksGait) {
            getNavigation().stop();
            if (strikeTarget != null && (pose == PredatorPose.ATTACK_PREP || pose == PredatorPose.ATTACK)) {
                getLookControl().setLookAt(strikeTarget, 30.0F, 30.0F);
            }
        }
        if (poseTicks > 0 && --poseTicks == 0) onPoseFinished(server, pose);
        updateGait(server);
    }

    /** Server: choose the synchronized gait each tick. */
    protected abstract void updateGait(ServerLevel level);

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && source.getEntity() instanceof LivingEntity attacker && attacker != this) onProvoked(level, attacker);
        return hit;
    }

    /** Being hit always ends warnings and makes the predator fight back (where the species does). */
    protected void onProvoked(ServerLevel level, LivingEntity attacker) {
        if (!(attacker instanceof Player player && (player.isCreative() || player.isSpectator()))) setTarget(attacker);
    }

    // ------------------------------------------------------------------ persistence
    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("PredatorVariant", variant());
        out.putInt("Hunger", hunger);
        out.putBoolean("DenBound", denBound);
        out.putString("Origin", origin.name());
        if (encounterId != null) out.putString("Encounter", encounterId);
        if (home != null) out.store("Home", BlockPos.CODEC, home);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setVariant(Math.max(0, in.getIntOr("PredatorVariant", 0)));
        hunger = Math.clamp(in.getIntOr("Hunger", 40), 0, PredatorTuning.HUNGER_MAX);
        denBound = in.getBooleanOr("DenBound", false);
        origin = PredatorOrigin.byName(in.getStringOr("Origin", denBound ? "LAIR" : "NATURAL"));
        String enc = in.getString("Encounter").orElse(null);
        // A structure template can carry {Encounter:"id"} with no membership yet: enlist once the entity is ticking.
        if (enc != null && !enc.equals(encounterId)) { encounterId = enc; enlistPending = true; denBound = true; origin = PredatorOrigin.ENCOUNTER; }
        home = in.read("Home", BlockPos.CODEC).orElse(null);
        // Timed poses are not resumed after a reload: the predator wakes in its resting pose (WAIT for burrowed species).
        setPredatorPose(restingPose(), 0);
        applyDepthTier();
    }

    /** Pose restored after chunk reload. */
    protected PredatorPose restingPose() { return PredatorPose.IDLE; }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (encounterId != null && level() instanceof ServerLevel server) PredatorEncounters.get(server).memberGone(server, encounterId, this, true);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && !isDeadOrDying() && encounterId != null && level() instanceof ServerLevel server) {
            PredatorEncounters.get(server).memberGone(server, encounterId, this, false);
        }
        super.remove(reason);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource source) {
        return false; // arthropods: light bodies, wall-dwellers drop on purpose
    }
}
