package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.EnumSet;
import java.util.List;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.LeaveMyrmidTerritoryGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.PredatorMeleeGoal;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.PredatorLairBlockEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.SilkTriplineBlock;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.SpiderBurrowBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Burrow Spider: trapdoor-spider ambush predator. Lives in a silk-lined burrow block and does not
 * pursue: it waits (WAIT), bursts out at anything that comes within ~2.75 blocks or tugs one of its
 * silk triplines (EMERGE is the 0.4 s telegraph), bites once, fights briefly inside a 7-block leash,
 * then retreats, re-lines the burrow (SILK) and digs back in (BURROW).
 *
 * Environmental tells of an occupied burrow: fresh white silk triplines radiating from it, a lid
 * texture with a dark gap, occasional soil particles and leg tips over the rim.
 */
public class BurrowSpiderEntity extends AbstractPredator {
    public static final int ROOTED = 0, DROWNED = 1;
    public static final ResourceKey<Biome> DROWNED_ROOTS = ResourceKey.create(Registries.BIOME, PredatorContent.id("drowned_roots"));
    private @Nullable LivingEntity ambushTarget;
    private int scanClock;

    public BurrowSpiderEntity(EntityType<? extends BurrowSpiderEntity> type, Level level) {
        super(type, level);
    }

    @Override public PredatorTuning.Profile profile() { return PredatorTuning.BURROW_SPIDER; }

    public boolean hasBurrow() {
        return home != null && level().getBlockState(home).getBlock() instanceof SpiderBurrowBlock;
    }

    public boolean inBurrow() {
        return hasBurrow() && home.above().distToCenterSqr(position()) < 0.6;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PredatorMeleeGoal(this, 1.2));
        goalSelector.addGoal(2, new LeaveMyrmidTerritoryGoal(this));
        goalSelector.addGoal(3, new GoHomeGoal());
        goalSelector.addGoal(4, new DigBurrowGoal());
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        boolean wet = level.getBiome(blockPosition()).is(DROWNED_ROOTS)
            || BlockPos.betweenClosedStream(blockPosition().offset(-3, -1, -3), blockPosition().offset(3, 1, 3)).anyMatch(p -> !level.getFluidState(p).isEmpty());
        setVariant(wet ? DROWNED : ROOTED);
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        setHome(null); // a spider's home is its burrow; free spiders dig one first
        BlockPos below = blockPosition().below();
        if (level.getBlockState(below).getBlock() instanceof SpiderBurrowBlock) claimBurrow(level.getLevel(), below);
        return data;
    }

    public static boolean canSpawn(EntityType<BurrowSpiderEntity> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        BlockState floor = level.getBlockState(pos.below());
        return floor.is(PredatorTags.BURROWABLE_SOIL) && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()
            && PredatorSpawnRules.commonNatural(level, reason, pos, random, true, 10, PredatorTags.SPIDER_HABITAT)
            && PredatorSpawnRules.speciesDensityOk(level, pos, type, 10, 1);
    }

    // ------------------------------------------------------------------ burrow ownership
    public void claimBurrow(ServerLevel level, BlockPos burrow) {
        setHome(burrow);
        setPersistenceRequired();
        BlockState state = level.getBlockState(burrow);
        if (state.getBlock() instanceof SpiderBurrowBlock) level.setBlock(burrow, state.setValue(SpiderBurrowBlock.OCCUPIED, true), 3);
        if (level.getBlockEntity(burrow) instanceof PredatorLairBlockEntity lair) lair.setOccupant(this);
        snapTo(burrow.getX() + 0.5, burrow.getY() + 1.0, burrow.getZ() + 0.5, getYRot(), 0.0F);
        setPredatorPose(PredatorPose.WAIT, 0);
    }

    /** Called by silk triplines when something walks over them: a trip extends the ambush to that spot. */
    public void onTripline(LivingEntity intruder, BlockPos line) {
        if (predatorPose() != PredatorPose.WAIT || !validAmbushTarget(intruder)) return;
        if (home != null && home.distSqr(line) <= 16) emergeAt(intruder);
    }

    /** Harvesting silk from an occupied burrow disturbs the owner. */
    public void onBurrowDisturbed(Player player) {
        if (predatorPose() == PredatorPose.WAIT && !player.isCreative()) emergeAt(player);
    }

    private boolean validAmbushTarget(LivingEntity e) {
        if (!e.isAlive() || e == this) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        return e.getType().builtInRegistryHolder().is(PredatorTags.SPIDER_PREY) && level() instanceof ServerLevel server && PredatorEcology.mayHunt(this, e, server);
    }

    private void emergeAt(LivingEntity target) {
        ambushTarget = target;
        setTarget(target);
        setPredatorPose(PredatorPose.EMERGE, 8);
        playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.6F);
        if (level() instanceof ServerLevel server && home != null) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(home)),
                getX(), getY() + 0.1, getZ(), 18, 0.35, 0.05, 0.35, 0.08);
        }
    }

    @Override
    protected void onPoseFinished(ServerLevel level, PredatorPose finished) {
        switch (finished) {
            case EMERGE -> {
                // The emerge burst is the telegraph; the bite lands only if the target is still in reach.
                strikeTarget = ambushTarget;
                if (strikeTarget != null && strikeTarget.isAlive()) setPredatorPose(PredatorPose.ATTACK, profile().attackTicks());
                else setPredatorPose(PredatorPose.IDLE, 0);
            }
            case SILK -> {
                if (hasBurrow()) {
                    BlockState s = level.getBlockState(home);
                    level.setBlock(home, s.setValue(SpiderBurrowBlock.SILK, Math.min(3, s.getValue(SpiderBurrowBlock.SILK) + 1)), 3);
                    SilkTriplineBlock.spinAround(level, home, getRandom());
                }
                setPredatorPose(PredatorPose.BURROW, 40);
            }
            case BURROW -> {
                if (hasBurrow()) claimBurrow(level, home);
                else setPredatorPose(PredatorPose.IDLE, 0);
            }
            default -> super.onPoseFinished(level, finished);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (predatorPose() == PredatorPose.WAIT) {
            setDeltaMovement(Vec3.ZERO);
            if (!hasBurrow()) { setPredatorPose(PredatorPose.IDLE, 0); return; }
            if (++scanClock >= 4) {
                scanClock = 0;
                double r = PredatorTuning.SPIDER_AMBUSH_RANGE;
                List<LivingEntity> near = server.getEntitiesOfClass(LivingEntity.class, new AABB(home.above()).inflate(r, 1.5, r), this::validAmbushTarget);
                near.stream().min(java.util.Comparator.comparingDouble(e -> distanceToSqr(e))).ifPresent(this::emergeAt);
            }
            if (random.nextInt(400) == 0) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(home)), getX(), getY() + 0.05, getZ(), 3, 0.2, 0.02, 0.2, 0.02);
            }
        }
        LivingEntity target = getTarget();
        if (target != null && !withinLeash(target.position())) setTarget(null);
        // Out of reach but still inside its leash: rear up and show the fangs instead of chasing.
        if (target != null && !isBusy() && attackCooldown > 0 && distanceToSqr(target) > sq(profile().reach() + 1.5) && random.nextInt(30) == 0) {
            getNavigation().stop();
            setPredatorPose(PredatorPose.THREAT, 24);
            playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.5F);
        }
    }

    @Override
    protected void updateGait(ServerLevel level) {
        setGait(getTarget() == null && hasBurrow() && !inBurrow() ? PredatorGait.RETREAT : PredatorGait.GROUND);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (predatorPose() == PredatorPose.WAIT) amount *= 0.5F; // shielded by the burrow, still hittable
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && predatorPose() == PredatorPose.WAIT && source.getEntity() instanceof LivingEntity attacker) emergeAt(attacker);
        return hit;
    }

    @Override public boolean isPushable() { return predatorPose() != PredatorPose.WAIT && super.isPushable(); }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server && hasBurrow()) SpiderBurrowBlock.abandon(server, home);
    }

    @Override protected PredatorPose restingPose() { return PredatorPose.WAIT; }

    @Override protected SoundEvent getAmbientSound() { return predatorPose() == PredatorPose.WAIT ? null : SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }

    /** After a fight: walk back, re-line the burrow, dig in. */
    private final class GoHomeGoal extends Goal {
        GoHomeGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return getTarget() == null && !isBusy() && hasBurrow() && !inBurrow(); }
        @Override public boolean canContinueToUse() { return getTarget() == null && !isBusy() && hasBurrow() && !inBurrow(); }
        @Override public void start() { getNavigation().moveTo(home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5, 1.15); }
        @Override public void tick() {
            if (home.above().distToCenterSqr(position()) < 1.2) {
                getNavigation().stop();
                snapTo(home.getX() + 0.5, home.getY() + 1.0, home.getZ() + 0.5, getYRot(), 0.0F);
                setPredatorPose(PredatorPose.SILK, 60);
            } else if (getNavigation().isDone()) start();
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
    }

    /** A spider without a burrow claims an abandoned one nearby, or digs a new one in soft soil. */
    private final class DigBurrowGoal extends Goal {
        private @Nullable BlockPos spot;
        DigBurrowGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (hasBurrow() || isBusy() || getTarget() != null || random.nextInt(40) != 0) return false;
            spot = null;
            BlockPos origin = blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-10, -3, -10), origin.offset(10, 3, 10))) {
                BlockState s = level().getBlockState(p);
                if (s.getBlock() instanceof SpiderBurrowBlock && !s.getValue(SpiderBurrowBlock.OCCUPIED) && level().getBlockState(p.above()).isAir()) {
                    spot = p.immutable(); break;
                }
            }
            if (spot == null) {
                for (int i = 0; i < 24 && spot == null; i++) {
                    BlockPos p = origin.offset(random.nextInt(13) - 6, random.nextInt(5) - 3, random.nextInt(13) - 6);
                    if (level().getBlockState(p).is(PredatorTags.BURROWABLE_SOIL) && level().getBlockState(p.above()).isAir()
                        && level().getBlockState(p.above(2)).isAir() && level() instanceof ServerLevel server
                        && PredatorSpawnRules.outsideMyrmidTerritory(server, p, 4)) spot = p.immutable();
                }
            }
            return spot != null;
        }

        @Override public void start() { if (spot == null) return; getNavigation().moveTo(spot.getX() + 0.5, spot.getY() + 1, spot.getZ() + 0.5, 1.0); }
        @Override public boolean canContinueToUse() { return spot != null && !hasBurrow() && getTarget() == null && !isBusy(); }

        @Override
        public void tick() {
            if (spot != null && spot.above().distToCenterSqr(position()) < 1.5 && level() instanceof ServerLevel server) {
                getNavigation().stop();
                BlockState s = server.getBlockState(spot);
                if (!(s.getBlock() instanceof SpiderBurrowBlock)) {
                    if (!s.is(PredatorTags.BURROWABLE_SOIL)) { spot = null; return; }
                    server.setBlock(spot, PredatorBlocks.SPIDER_BURROW.defaultBlockState(), 3);
                }
                setHome(spot);
                snapTo(spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, getYRot(), 0.0F);
                setPredatorPose(PredatorPose.BURROW, 40);
                spot = null;
            } else if (getNavigation().isDone()) start();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }
    }
}
