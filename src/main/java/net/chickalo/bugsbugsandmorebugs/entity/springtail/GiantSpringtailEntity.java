package net.chickalo.bugsbugsandmorebugs.entity.springtail;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.chickalo.bugsbugsandmorebugs.underground.entity.AbstractDecomposerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * REAL IMPLEMENTATION (Revision 2 #6, #8), replacing the "SCAFFOLD ONLY" version. The decomposer
 * economy (eat, digest, produce Frass) is the one shared implementation in
 * {@link AbstractDecomposerEntity}; this class adds the molt, predator avoidance, and the
 * {@link GiantSpringtailPose} state machine (HOP as an idle flavor flourish, FEED when swallowing
 * food, GROOM right after a molt, ESCAPE while a tagged predator is nearby).
 */
public class GiantSpringtailEntity extends AbstractDecomposerEntity {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(GiantSpringtailEntity.class, EntityDataSerializers.INT);
    public final AnimationState poseAnimation = new AnimationState();
    public final AnimationState hurtAnimation = new AnimationState();
    private GiantSpringtailPose lastClientPose = null;
    private int lastHurtTime;
    private int poseHoldTicks;

    private int mealsSinceMolt;
    private int moltTicks = -1;

    public GiantSpringtailEntity(EntityType<? extends GiantSpringtailEntity> type, Level level) {
        super(type, level);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 16.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, GiantSpringtailPose.IDLE.ordinal());
    }

    public GiantSpringtailPose animPose() { return GiantSpringtailPose.byId(entityData.get(POSE)); }
    protected void pose(GiantSpringtailPose p) { if (animPose() != p) entityData.set(POSE, p.ordinal()); }

    private void setPose(GiantSpringtailPose p) {
        pose(p);
        poseHoldTicks = p.ticks;
    }

    @Override
    public TagKey<Item> foodTag() { return UndergroundTags.SPRINGTAIL_FOOD; }

    @Override
    protected int itemsPerFrass() { return UndergroundTuning.SPRINGTAIL_ITEMS_PER_FRASS; }

    @Override
    protected int digestTicksTotal() { return UndergroundTuning.SPRINGTAIL_DIGEST_TICKS; }

    @Override
    protected void onFoodEaten() {
        if (!level().isClientSide()) setPose(GiantSpringtailPose.FEED);
    }

    @Override
    protected void onFrassProduced(ServerLevel level) {
        mealsSinceMolt++;
        if (mealsSinceMolt >= UndergroundTuning.SPRINGTAIL_MOLT_MEALS && moltTicks < 0) {
            moltTicks = UndergroundTuning.SPRINGTAIL_MOLT_MIN
                    + random.nextInt(UndergroundTuning.SPRINGTAIL_MOLT_MAX - UndergroundTuning.SPRINGTAIL_MOLT_MIN + 1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            GiantSpringtailPose p = animPose();
            if (p != lastClientPose) { poseAnimation.start(tickCount); lastClientPose = p; }
            if (hurtTime > 0 && lastHurtTime == 0) hurtAnimation.start(tickCount);
            lastHurtTime = hurtTime;
            return;
        }
        if (poseHoldTicks > 0) {
            poseHoldTicks--;
            if (poseHoldTicks == 0) pose(navigation.isInProgress() ? GiantSpringtailPose.WALK : GiantSpringtailPose.IDLE);
        } else if (animPose() != GiantSpringtailPose.ESCAPE) {
            pose(navigation.isInProgress() ? GiantSpringtailPose.WALK : GiantSpringtailPose.IDLE);
            if (animPose() == GiantSpringtailPose.IDLE && random.nextInt(140) == 0) setPose(GiantSpringtailPose.HOP);
        }
        if (moltTicks > 0) {
            moltTicks--;
            if (moltTicks == 0 && level() instanceof ServerLevel server) {
                spawnAtLocation(server, new ItemStack(UndergroundItems.ELASTIC_CHITIN));
                mealsSinceMolt = 0;
                moltTicks = -1;
                setPose(GiantSpringtailPose.GROOM);
            }
        }
        boolean threatened = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0),
                e -> e.isAlive() && e.getType().builtInRegistryHolder().is(UndergroundTags.SPRINGTAIL_PREDATORS)).isEmpty();
        if (threatened && animPose() != GiantSpringtailPose.ESCAPE) setPose(GiantSpringtailPose.ESCAPE);
        else if (!threatened && animPose() == GiantSpringtailPose.ESCAPE && poseHoldTicks <= 0) pose(GiantSpringtailPose.WALK);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LivingEntity.class, 10.0F, 1.6, 1.8,
                e -> e.getType().builtInRegistryHolder().is(UndergroundTags.SPRINGTAIL_PREDATORS)));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("MealsSinceMolt", mealsSinceMolt);
        out.putInt("MoltTicks", moltTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        mealsSinceMolt = in.getIntOr("MealsSinceMolt", 0);
        moltTicks = in.getIntOr("MoltTicks", -1);
    }

    public static boolean canSpawn(EntityType<GiantSpringtailEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.getLevel().dimension().equals(net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions.ELSEWHEREDIM_LEVEL_KEY)) return false;
        if (pos.getY() < -58) return false;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) return false;
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) return false;
        if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return false;
        if (!level.getBiome(pos).is(UndergroundTags.SPRINGTAIL_HABITAT)) return false;
        if (level.getLevel() != null) {
            AABB area = new AABB(pos).inflate(UndergroundTuning.SPRINGTAIL_LOCAL_RADIUS);
            int nearby = level.getLevel().getEntitiesOfClass(GiantSpringtailEntity.class, area).size();
            if (nearby >= UndergroundTuning.SPRINGTAIL_LOCAL_CAP) return false;
        }
        return true;
    }
}
