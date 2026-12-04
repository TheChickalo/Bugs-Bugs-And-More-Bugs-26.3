package net.chickalo.bugsbugsandmorebugs.entity.glowworm;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveHangingBlock;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.chickalo.bugsbugsandmorebugs.underground.item.BottledGlowwormItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * REAL IMPLEMENTATION (Revision 2 #6, #8), replacing the "SCAFFOLD ONLY" version. Movement is a
 * Bat-like hover (this version's real API has no {@code AmbientCreature}-with-flight equivalent that
 * fits a PathfinderMob registration cleanly, so the hover math is implemented directly here) that
 * rests under a dark ceiling and flees {@link UndergroundTags#GLOWWORM_THREATS}. The
 * {@link GlowwormPose} state machine drives the model's non-looping flourish animations
 * (RETREAT/HIDDEN/EMERGE/FEED/PRODUCE_THREAD) on top of that physical movement; see
 * {@link #setPose} for how a transient pose reverts to the right base pose automatically.
 */
public class GlowwormEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(GlowwormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(GlowwormEntity.class, EntityDataSerializers.BOOLEAN);
    public final AnimationState poseAnimation = new AnimationState();
    public final AnimationState hurtAnimation = new AnimationState();
    private GlowwormPose lastClientPose = null;
    private int lastHurtTime;

    private int poseHoldTicks;
    private BlockPos targetPosition;
    private BlockPos threatPosition;
    private int fedTicks;
    private int secretionCooldown;
    private int hideTicks;
    private int growthTicks;

    public GlowwormEntity(EntityType<? extends GlowwormEntity> type, Level level) {
        super(type, level);
        this.growthTicks = UndergroundTuning.GLOWWORM_SILK_MIN
                + random.nextInt(UndergroundTuning.GLOWWORM_SILK_MAX - UndergroundTuning.GLOWWORM_SILK_MIN + 1);
        this.setNoGravity(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.MOVEMENT_SPEED, 0.04)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, GlowwormPose.HANGING_IDLE.ordinal());
        builder.define(RESTING, true);
    }

    public GlowwormPose animPose() { return GlowwormPose.byId(entityData.get(POSE)); }
    protected void pose(GlowwormPose p) { if (animPose() != p) entityData.set(POSE, p.ordinal()); }

    /** Sets a pose and, if it's a timed flourish, schedules the automatic return to the resting/flying base pose. */
    private void setPose(GlowwormPose p) {
        pose(p);
        poseHoldTicks = p.ticks;
    }

    private GlowwormPose basePose() {
        return isResting() ? GlowwormPose.HANGING_IDLE : GlowwormPose.CRAWL;
    }

    public boolean isResting() { return entityData.get(RESTING); }
    public void setResting(boolean resting) {
        if (isResting() != resting) targetPosition = null;
        entityData.set(RESTING, resting);
        setNoGravity(resting);
        if (poseHoldTicks == 0 && (animPose() == GlowwormPose.CRAWL || animPose() == GlowwormPose.HANGING_IDLE)) pose(basePose());
    }

    private boolean hasCeiling(BlockPos pos) {
        BlockState above = level().getBlockState(pos.above());
        return above.is(UndergroundTags.GLOWWORM_CEILINGS) || above.is(ModBlocks.GLOWWORM_THREADS);
    }

    /** Renderer contract: whether the glowworm is hanging/attached to its ceiling (vs. crawling/flying free). */
    public boolean isAttached() { return isResting(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    public net.minecraft.sounds.SoundEvent getAmbientSound() { return null; }

    @Override
    public void tick() {
        if (!level().isClientSide() && isResting() && !hasCeiling(blockPosition())) {
            setResting(false);
            if (animPose() == GlowwormPose.HANGING_IDLE) pose(GlowwormPose.CRAWL);
        }
        setNoGravity(isResting());
        super.tick();
        if (level().isClientSide()) {
            GlowwormPose p = animPose();
            if (p != lastClientPose) { poseAnimation.start(tickCount); lastClientPose = p; }
            if (hurtTime > 0 && lastHurtTime == 0) hurtAnimation.start(tickCount);
            lastHurtTime = hurtTime;
            return;
        }
        if (fedTicks > 0) fedTicks--;
        if (secretionCooldown > 0) secretionCooldown--;
        if (poseHoldTicks > 0) {
            poseHoldTicks--;
            if (poseHoldTicks == 0 && animPose() == GlowwormPose.RETREAT) {
                setPose(GlowwormPose.HIDDEN); // HIDDEN has ticks=0: held manually via hideTicks below
            } else if (poseHoldTicks == 0 && animPose() != GlowwormPose.HIDDEN) {
                pose(basePose());
            }
        }
        if (isResting()) {
            setDeltaMovement(Vec3.ZERO);
            double y = Mth.floor(getY()) + 1.0 - getBbHeight();
            if (Math.abs(getY() - y) > 0.001) setPos(getX(), y, getZ());
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        BlockPos pos = blockPosition();

        LivingEntity threat = findNearbyThreat(level);
        if (threat != null && animPose() != GlowwormPose.RETREAT && animPose() != GlowwormPose.HIDDEN) {
            threatPosition = threat.blockPosition();
            setPose(GlowwormPose.RETREAT);
            hideTicks = UndergroundTuning.GLOWWORM_HIDE_MIN
                    + random.nextInt(UndergroundTuning.GLOWWORM_HIDE_MAX - UndergroundTuning.GLOWWORM_HIDE_MIN + 1);
        }

        if (animPose() == GlowwormPose.HIDDEN) {
            hideTicks--;
            fleeTowardRefuge(level, pos);
            if (hideTicks <= 0) setPose(GlowwormPose.EMERGE);
            return;
        }
        if (animPose() == GlowwormPose.RETREAT) {
            fleeTowardRefuge(level, pos);
            return;
        }

        if (isResting()) {
            tickResting(level, pos);
        } else {
            tickGroundCrawl(level, pos);
        }
    }

    private LivingEntity findNearbyThreat(ServerLevel level) {
        AABB area = new AABB(blockPosition()).inflate(UndergroundTuning.GLOWWORM_THREAT_RANGE);
        var found = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e.getType().builtInRegistryHolder().is(UndergroundTags.GLOWWORM_THREATS));
        return found.isEmpty() ? null : found.get(0);
    }

    private void fleeTowardRefuge(ServerLevel level, BlockPos pos) {
        if (isResting() || threatPosition == null || !onGround()) return;
        double dx = pos.getX() - threatPosition.getX();
        double dz = pos.getZ() - threatPosition.getZ();
        double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
        Vec3 movement = new Vec3(dx / len * 0.055, getDeltaMovement().y, dz / len * 0.055);
        setDeltaMovement(movement);
        steerTowardMovement(movement);
    }

    private void tickResting(ServerLevel level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        boolean validCeiling = above.is(UndergroundTags.GLOWWORM_CEILINGS) || above.is(ModBlocks.GLOWWORM_THREADS);
        if (!validCeiling || level.getMaxLocalRawBrightness(pos) > UndergroundTuning.GLOWWORM_MAX_BLOCK_LIGHT) {
            setResting(false);
            return;
        }
        if (fedTicks <= 0 && animPose() == GlowwormPose.HANGING_IDLE) {
            crawlUnderCeiling(level, pos);
        }
        if (fedTicks <= 0) return; // growth is gated on being fed (Revision 2 #9): no free duplication loop
        if (growthTicks > 0) { growthTicks--; return; }
        if (growThreadsChain(level, pos)) {
            fedTicks = 0;
            setPose(GlowwormPose.PRODUCE_THREAD);
        }
        growthTicks = UndergroundTuning.GLOWWORM_SILK_MIN
                + random.nextInt(UndergroundTuning.GLOWWORM_SILK_MAX - UndergroundTuning.GLOWWORM_SILK_MIN + 1);
    }

    private void crawlUnderCeiling(ServerLevel level, BlockPos pos) {
        if (targetPosition == null) {
            if (random.nextInt(100) != 0) return;
            int axis = random.nextInt(4);
            BlockPos next = pos.offset(axis == 0 ? 1 : axis == 1 ? -1 : 0, 0,
                    axis == 2 ? 1 : axis == 3 ? -1 : 0);
            if (!level.isEmptyBlock(next) || !hasCeiling(next)) return;
            targetPosition = next;
        }
        if (!level.isEmptyBlock(targetPosition) || !hasCeiling(targetPosition)) {
            targetPosition = null;
            return;
        }
        Vec3 d = new Vec3(targetPosition.getX() + 0.5 - getX(), 0,
                targetPosition.getZ() + 0.5 - getZ());
        if (d.lengthSqr() < 0.003) { targetPosition = null; return; }
        Vec3 step = d.normalize().scale(0.025);
        BlockPos next = BlockPos.containing(getX() + step.x, getY(), getZ() + step.z);
        if (!level.isEmptyBlock(next) || !hasCeiling(next)) { targetPosition = null; return; }
        move(net.minecraft.world.entity.MoverType.SELF, step);
        steerTowardMovement(step);
        if (horizontalCollision) targetPosition = null;
    }

    private boolean growThreadsChain(ServerLevel level, BlockPos pos) {
        int chainLength = 0;
        BlockPos check = pos.above();
        while (level.getBlockState(check).is(ModBlocks.GLOWWORM_THREADS) && chainLength < UndergroundTuning.GLOWWORM_MAX_CHAIN + 1) {
            chainLength++;
            check = check.above();
        }
        if (chainLength >= UndergroundTuning.GLOWWORM_MAX_CHAIN) return false;
        if (!level.getBlockState(pos).isAir()) return false;
        BlockState newSegment = ModBlocks.GLOWWORM_THREADS.defaultBlockState()
                .setValue(CaveHangingBlock.BASE, false).setValue(CaveHangingBlock.TIP, true);
        if (!level.setBlock(pos, newSegment, 3)) return false;
        level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01);
        setPos(getX(), pos.getY() - 1.0, getZ());
        return true;
    }

    private void tickGroundCrawl(ServerLevel level, BlockPos pos) {
        if (hasCeiling(pos) && level.isEmptyBlock(pos)
                && level.getMaxLocalRawBrightness(pos) <= UndergroundTuning.GLOWWORM_MAX_BLOCK_LIGHT) {
            setResting(true);
            if (poseHoldTicks == 0) pose(basePose());
            return;
        }
        if (!onGround()) return;
        if (targetPosition == null || random.nextInt(80) == 0
                || targetPosition.closerToCenterThan(position(), 0.35)
                || !level.isEmptyBlock(targetPosition)) {
            targetPosition = pos.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
        }
        double dx = targetPosition.getX() + 0.5 - getX();
        double dz = targetPosition.getZ() + 0.5 - getZ();
        double len = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
        Vec3 movement = new Vec3(dx / len * 0.035, getDeltaMovement().y, dz / len * 0.035);
        setDeltaMovement(movement);
        steerTowardMovement(movement);
    }

    private void steerTowardMovement(Vec3 movement) {
        float yRotDeg = (float) (Mth.atan2(movement.z, movement.x) * 180.0F / Math.PI) - 90.0F;
        setYRot(getYRot() + Mth.wrapDegrees(yRotDeg - getYRot()));
        zza = 0.0F;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isInvulnerableTo(level, source)) return false;
        if (isResting()) setResting(false);
        return super.hurtServer(level, source, amount);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (level() instanceof ServerLevel) {
                discard();
                ItemStack bottled = ItemUtils.createFilledResult(stack, player, new ItemStack(UndergroundItems.BOTTLED_GLOWWORM));
                return InteractionResult.SUCCESS.heldItemTransformedTo(bottled);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BRUSH)) {
            if (secretionCooldown > 0) return InteractionResult.SUCCESS;
            if (level() instanceof ServerLevel server) {
                secretionCooldown = UndergroundTuning.GLOWWORM_SECRETION_COOLDOWN;
                stack.hurtAndBreak(1, player, hand);
                spawnAtLocation(server, new ItemStack(UndergroundItems.BIOLUMINESCENT_SECRETION));
                server.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.15, getZ(), 6, 0.15, 0.1, 0.15, 0.01);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(UndergroundTags.GLOWWORM_FOOD)) {
            if (level() instanceof ServerLevel) {
                if (!player.isCreative()) stack.shrink(1);
                fedTicks = UndergroundTuning.GLOWWORM_FED_DURATION;
                setPose(GlowwormPose.FEED);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("Resting", isResting());
        out.putInt("FedTicks", fedTicks);
        out.putInt("SecretionCooldown", secretionCooldown);
        out.putInt("GrowthTicks", growthTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setResting(in.getBooleanOr("Resting", true));
        fedTicks = in.getIntOr("FedTicks", 0);
        secretionCooldown = in.getIntOr("SecretionCooldown", 0);
        growthTicks = in.getIntOr("GrowthTicks", UndergroundTuning.GLOWWORM_SILK_MIN);
    }

    public static boolean canSpawn(EntityType<GlowwormEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (pos.getY() >= level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos).getY()) return false;
        if (level.getMaxLocalRawBrightness(pos) > UndergroundTuning.GLOWWORM_MAX_BLOCK_LIGHT) return false;
        if (!level.getBlockState(pos.above()).is(UndergroundTags.GLOWWORM_CEILINGS)) return false;
        if (!level.getBlockState(pos).isAir()) return false;
        boolean humid = level.getBiome(pos).is(UndergroundTags.HUMID_CAVES);
        if (!humid && !nearWater(level, pos)) return false;
        if (level.getLevel() != null) {
            AABB area = new AABB(pos).inflate(UndergroundTuning.GLOWWORM_LOCAL_RADIUS);
            int nearby = level.getLevel().getEntitiesOfClass(GlowwormEntity.class, area).size();
            if (nearby >= UndergroundTuning.GLOWWORM_LOCAL_CAP) return false;
        }
        return level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
    }

    private static boolean nearWater(ServerLevelAccessor level, BlockPos pos) {
        int r = UndergroundTuning.GLOWWORM_HABITAT_WATER_RADIUS;
        for (int dx = -r; dx <= r; dx += 2) {
            for (int dz = -r; dz <= r; dz += 2) {
                if (!level.getFluidState(pos.offset(dx, 0, dz)).isEmpty()) return true;
            }
        }
        return false;
    }
}
