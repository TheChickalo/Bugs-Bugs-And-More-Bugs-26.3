package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.AntlionPitBlock;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.PredatorLairBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Antlion larva: buried at the bottom of a 3x3 sediment pit. It never chases: anything that slides to
 * the pit centre is warned by a sand flick, gets an 0.4 s EMERGE telegraph and one mandible snap.
 * Jumping or sneaking out of the slope avoids it entirely. Hit from range it rears (THREAT) and digs
 * back in. Well-fed larvae (4 meals or long-lived) pupate into a cocoon block that later hatches a
 * harmless flying adult; adults lay new dormant pits, closing the lifecycle under the population caps.
 */
public class AntlionLarvaEntity extends AbstractPredator {
    private int growth;
    private int ageClock;
    private @Nullable LivingEntity pitPrey;

    public AntlionLarvaEntity(EntityType<? extends AntlionLarvaEntity> type, Level level) {
        super(type, level);
    }

    @Override public PredatorTuning.Profile profile() { return PredatorTuning.ANTLION_LARVA; }

    public boolean hasPit() {
        if (home == null) return false;
        BlockState s = level().getBlockState(home);
        return s.getBlock() instanceof AntlionPitBlock && s.getValue(AntlionPitBlock.PART) == AntlionPitBlock.Part.CENTER;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FindPitSiteGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        setHome(null);
        BlockPos below = blockPosition().below();
        ServerLevel server = level.getLevel();
        BlockState s = level.getBlockState(below);
        if (s.getBlock() instanceof AntlionPitBlock && s.getValue(AntlionPitBlock.PART) == AntlionPitBlock.Part.CENTER) settleInPit(server, below);
        else if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) {
            if (AntlionPitBlock.dig(server, below, true)) settleInPit(server, below);
        }
        return data;
    }

    /** Needs a full 3x3 sediment patch ("sediment pocket") with headroom; max four within 16 blocks. */
    public static boolean canSpawn(EntityType<AntlionLarvaEntity> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = pos.offset(dx, -1, dz);
            if (!level.getBlockState(p).is(PredatorTags.ANTLION_SEDIMENT) || !level.getBlockState(p.above()).isAir()) return false;
        }
        return PredatorSpawnRules.commonNatural(level, reason, pos, random, false, 10, PredatorTags.ANTLION_HABITAT)
            && PredatorSpawnRules.speciesDensityOk(level, pos, type, 16, 4)
            && PredatorSpawnRules.speciesDensityOk(level, pos, type, 5, 1);
    }

    public void settleInPit(ServerLevel level, BlockPos center) {
        setHome(center);
        setPersistenceRequired();
        BlockState s = level.getBlockState(center);
        if (s.getBlock() instanceof AntlionPitBlock) level.setBlock(center, s.setValue(AntlionPitBlock.OCCUPIED, true), 3);
        if (level.getBlockEntity(center) instanceof PredatorLairBlockEntity lair) lair.setOccupant(this);
        snapTo(center.getX() + 0.5, center.getY() + 0.25, center.getZ() + 0.5, getYRot(), 0.0F);
        setPredatorPose(PredatorPose.WAIT, 0);
    }

    /** Called by the pit centre for anything standing at the bottom. */
    public void onPreyInPit(LivingEntity victim) {
        if (predatorPose() != PredatorPose.WAIT || victim == this || !victim.isAlive()) return;
        if (victim instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        if (!(victim instanceof Player) && !(victim.getType().builtInRegistryHolder().is(PredatorTags.ANTLION_PREY)
            && level() instanceof ServerLevel s && PredatorEcology.mayHunt(this, victim, s))) return;
        pitPrey = victim;
        flickSand();
        setPredatorPose(PredatorPose.EMERGE, 8);
        playSound(SoundEvents.SAND_BREAK, 1.0F, 0.6F);
    }

    private void flickSand() {
        if (level() instanceof ServerLevel server && home != null) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(home)),
                getX(), getY() + 0.3, getZ(), 14, 0.4, 0.3, 0.4, 0.15);
        }
    }

    @Override
    protected void onPoseFinished(ServerLevel level, PredatorPose finished) {
        switch (finished) {
            case EMERGE -> {
                strikeTarget = pitPrey;
                setPredatorPose(strikeTarget != null && strikeTarget.isAlive() ? PredatorPose.ATTACK : PredatorPose.BURROW,
                    strikeTarget != null ? profile().attackTicks() : 32);
            }
            case ATTACK -> { attackCooldown = profile().cooldownTicks(); setPredatorPose(PredatorPose.BURROW, 32); }
            case THREAT -> setPredatorPose(PredatorPose.BURROW, 32);
            case BURROW -> {
                if (hasPit()) settleInPit(level, home);
                else if (home != null && AntlionPitBlock.dig(level, home, true)) settleInPit(level, home);
                else setPredatorPose(PredatorPose.IDLE, 0);
            }
            case PUPATE -> pupate(level);
            default -> super.onPoseFinished(level, finished);
        }
    }

    @Override
    protected void onPreyKilled(ServerLevel level, LivingEntity prey) { growth++; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        PredatorPose pose = predatorPose();
        if (pose == PredatorPose.WAIT) {
            setDeltaMovement(Vec3.ZERO);
            if (!hasPit()) { setPredatorPose(PredatorPose.IDLE, 0); return; }
            if (++ageClock >= 24000) { ageClock = 0; growth++; }
            if (growth >= PredatorTuning.ANTLION_GROWTH_TO_PUPATE && random.nextInt(1200) == 0) setPredatorPose(PredatorPose.PUPATE, 80);
            if (random.nextInt(300) == 0) flickSand(); // occasional tell even with nothing in the pit
        }
        if (getTarget() != null && !withinLeash(getTarget().position())) setTarget(null);
    }

    private void pupate(ServerLevel level) {
        if (home != null) {
            BlockPos cocoon = home.above();
            BlockState s = level.getBlockState(home);
            if (s.getBlock() instanceof AntlionPitBlock pit) pit.release(level, home);
            if (level.getBlockState(cocoon).isAir()) level.setBlock(cocoon, PredatorBlocks.ANTLION_COCOON.defaultBlockState(), 3);
        }
        discard();
    }

    @Override
    protected void onProvoked(ServerLevel level, LivingEntity attacker) {
        // Out of reach: rear up and dig back in; in reach: snap.
        if (distanceToSqr(attacker) <= sq(profile().reach() + 0.8) && attackCooldown <= 0) {
            pitPrey = attacker;
            setPredatorPose(PredatorPose.EMERGE, 6);
        } else if (!isBusy() || predatorPose() == PredatorPose.WAIT) {
            setPredatorPose(PredatorPose.THREAT, 30);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (predatorPose() == PredatorPose.WAIT || predatorPose() == PredatorPose.BURROW) amount *= 0.5F;
        return super.hurtServer(level, source, amount);
    }

    @Override public boolean isPushable() { return predatorPose() != PredatorPose.WAIT && super.isPushable(); }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server && hasPit() && server.getBlockState(home).getBlock() instanceof AntlionPitBlock pit) pit.release(server, home);
    }

    @Override
    protected void updateGait(ServerLevel level) {
        setGait(getTarget() == null && !hasPit() ? PredatorGait.RETREAT : PredatorGait.GROUND);
    }

    @Override protected PredatorPose restingPose() { return PredatorPose.WAIT; }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override public float getVoicePitch() { return 1.3F; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Growth", growth);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        growth = Math.clamp(in.getIntOr("Growth", 0), 0, 16);
    }

    /** Pit destroyed or never had one: crawl (backwards, like real larvae) to a sediment patch and dig in. */
    private final class FindPitSiteGoal extends Goal {
        private @Nullable BlockPos site;
        FindPitSiteGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (hasPit() || isBusy() || random.nextInt(30) != 0) return false;
            BlockPos origin = blockPosition();
            for (int i = 0; i < 30; i++) {
                BlockPos c = origin.offset(random.nextInt(17) - 8, random.nextInt(5) - 3, random.nextInt(17) - 8);
                boolean ok = true;
                for (int dx = -1; dx <= 1 && ok; dx++) for (int dz = -1; dz <= 1 && ok; dz++) {
                    BlockPos p = c.offset(dx, 0, dz);
                    ok = level().getBlockState(p).is(PredatorTags.ANTLION_SEDIMENT) && level().getBlockState(p.above()).isAir();
                }
                if (ok) { site = c.immutable(); return true; }
            }
            return false;
        }

        @Override public void start() { if (site == null) return; getNavigation().moveTo(site.getX() + 0.5, site.getY() + 1, site.getZ() + 0.5, 1.0); }
        @Override public boolean canContinueToUse() { return site != null && !hasPit() && !isBusy(); }

        @Override
        public void tick() {
            if (site != null && site.above().distToCenterSqr(position()) < 1.2) {
                getNavigation().stop();
                setHome(site);
                setPredatorPose(PredatorPose.BURROW, 32);
                site = null;
            } else if (getNavigation().isDone()) start();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }
    }
}
