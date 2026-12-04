package net.chickalo.bugsbugsandmorebugs.entity.predator;

import net.chickalo.bugsbugsandmorebugs.entity.predator.block.AntlionPitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Adult antlion: delicate, slow-flying, never hostile (PathfinderMob, ambient category, no attack).
 * Alternates fluttering flight and resting with folded wings (occasional wing-resettling). After a few
 * minutes it seeks a sediment patch with no pit nearby, lays an egg (a dormant occupied pit that
 * produces a larva when a player is near) and dies, so adults never accumulate. Rare natural adults supplement the larva-to-adult lifecycle.
 */
public class AntlionEntity extends PathfinderMob implements PredatorAnimated {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(AntlionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE_STAMP = SynchedEntityData.defineId(AntlionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(AntlionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int LAY_AFTER = 4800, LIFESPAN = 24000;
    private final AnimationState[] states = new AnimationState[PredatorPose.values().length];
    private int clientStamp = -1, poseTicks, restTicks, age;

    public AntlionEntity(EntityType<? extends AntlionEntity> type, Level level) {
        super(type, level);
        for (int i = 0; i < states.length; i++) states[i] = new AnimationState();
        moveControl = new FlyingMoveControl<>(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.FLYING_SPEED, 0.45)
            .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, PredatorPose.IDLE.ordinal());
        builder.define(POSE_STAMP, 0);
        builder.define(FLYING, true);
    }

    @Override public AnimationState[] poseStates() { return states; }
    @Override public PredatorPose predatorPose() { return PredatorPose.byId(entityData.get(POSE)); }
    @Override public PredatorGait gait() { return isFlyingNow() ? PredatorGait.FLY : PredatorGait.GROUND; }
    @Override public int variant() { return 0; }
    public boolean isFlyingNow() { return entityData.get(FLYING); }

    private void pose(PredatorPose p, int ticks) {
        entityData.set(POSE, p.ordinal());
        entityData.set(POSE_STAMP, entityData.get(POSE_STAMP) + 1);
        poseTicks = ticks;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 5.0F, 1.0, 1.3));
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0) {
            @Override public boolean canUse() { return isFlyingNow() && predatorPose() == PredatorPose.IDLE && super.canUse(); }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            int stamp = entityData.get(POSE_STAMP);
            if (stamp != clientStamp) {
                clientStamp = stamp;
                for (AnimationState s : states) s.stop();
                PredatorPose p = predatorPose();
                if (p != PredatorPose.IDLE) states[p.ordinal()].start(tickCount);
            }
            return;
        }
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        age++;
        if (poseTicks > 0 && --poseTicks == 0) {
            PredatorPose finished = predatorPose();
            pose(PredatorPose.IDLE, 0);
            if (finished == PredatorPose.LAND) { entityData.set(FLYING, false); setNoGravity(false); restTicks = 200 + random.nextInt(400); }
            if (finished == PredatorPose.TAKEOFF) { entityData.set(FLYING, true); setNoGravity(true); }
        }
        setNoGravity(isFlyingNow());
        if (isFlyingNow()) {
            if (predatorPose() == PredatorPose.IDLE && random.nextInt(300) == 0 && landingSpotBelow()) pose(PredatorPose.LAND, 12);
        } else {
            getNavigation().stop();
            if (predatorPose() == PredatorPose.IDLE && random.nextInt(160) == 0) pose(PredatorPose.WING_ADJUST, 24);
            if (--restTicks <= 0 && predatorPose() == PredatorPose.IDLE) {
                if (age > LAY_AFTER && tryLayEgg(server)) return;
                pose(PredatorPose.TAKEOFF, 12);
                setDeltaMovement(getDeltaMovement().add(0, 0.25, 0));
            }
        }
        if (age > LIFESPAN) { server.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.2, getZ(), 6, 0.2, 0.1, 0.2, 0.0); discard(); }
    }

    private boolean landingSpotBelow() {
        for (int i = 1; i <= 4; i++) {
            BlockPos p = blockPosition().below(i);
            if (!level().getBlockState(p).isAir()) return level().getBlockState(p).isFaceSturdy(level(), p, net.minecraft.core.Direction.UP);
        }
        return false;
    }

    /** Lay an egg: a dormant occupied pit (spawns its larva when a player is near) if density allows. */
    private boolean tryLayEgg(ServerLevel level) {
        BlockPos center = blockPosition().below();
        if (!PredatorSpawnRules.speciesDensityOk(level, center, PredatorContent.ANTLION_LARVA, 16, 4)) return false;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 1, 5))) {
            if (level.getBlockState(p).getBlock() instanceof AntlionPitBlock) return false;
        }
        if (!AntlionPitBlock.dig(level, center, true)) return false;
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.2, getZ(), 10, 0.3, 0.1, 0.3, 0.0);
        discard();
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) { return true; }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, net.minecraft.world.damagesource.DamageSource source) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("AdultAge", age);
        out.putBoolean("Flying", isFlyingNow());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        age = in.getIntOr("AdultAge", 0);
        entityData.set(FLYING, in.getBooleanOr("Flying", true));
    }
}
