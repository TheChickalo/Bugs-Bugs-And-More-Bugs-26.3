package net.chickalo.bugsbugsandmorebugs.entity.caveisopod;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.chickalo.bugsbugsandmorebugs.underground.entity.AbstractDecomposerEntity;
import net.chickalo.bugsbugsandmorebugs.underground.entity.Curlable;
import net.chickalo.bugsbugsandmorebugs.underground.entity.CurlUpGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * REAL IMPLEMENTATION (Revision 2 #6, #8), replacing the "SCAFFOLD ONLY" version. The scaffold
 * extended a {@code WaterAnimal} class that does not exist in this version of Minecraft (confirmed by
 * compiling against the real 26.3 jar) -- this real version extends {@link AbstractDecomposerEntity}
 * (a PathfinderMob) directly and gets its underwater tolerance from {@link #canBreatheUnderwater()} /
 * {@link #shouldTakeDrowningDamage()} instead, which are real, verified methods on this version's
 * LivingEntity. The shared {@link CurlUpGoal} defense drives the {@link CaveIsopodPose}
 * CURL/CURLED/UNCURL sequence exactly, since the pose enum's own timings (20/0/24 ticks) already match
 * a curl-transition-then-hold-then-uncurl-transition shape.
 */
public class CaveIsopodEntity extends AbstractDecomposerEntity implements Curlable {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(CaveIsopodEntity.class, EntityDataSerializers.INT);
    /** Color morph for CaveIsopodRenderer's 3-texture array (0=default,1=ochre,2=verdigris); fixed at spawn. */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(CaveIsopodEntity.class, EntityDataSerializers.INT);
    public final AnimationState poseAnimation = new AnimationState();
    public final AnimationState hurtAnimation = new AnimationState();
    private CaveIsopodPose lastClientPose = null;
    private int lastHurtTime;
    private int poseHoldTicks;

    private boolean curled;
    private int moltPhase; // 0 = waiting for meals, 1 = first-half molt counting down, 2 = waiting to drop second plate
    private int moltTicks = -1;

    public CaveIsopodEntity(EntityType<? extends CaveIsopodEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.MOVEMENT_SPEED, 0.06)
                .add(Attributes.ARMOR, UndergroundTuning.ISOPOD_ARMOR_BASE).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, CaveIsopodPose.IDLE.ordinal());
        builder.define(VARIANT, 0);
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
            EntitySpawnReason reason, net.minecraft.world.entity.SpawnGroupData groupData) {
        entityData.set(VARIANT, random.nextInt(3));
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    public int variant() { return entityData.get(VARIANT); }

    public CaveIsopodPose animPose() { return CaveIsopodPose.byId(entityData.get(POSE)); }
    protected void pose(CaveIsopodPose p) { if (animPose() != p) entityData.set(POSE, p.ordinal()); }

    private void setPose(CaveIsopodPose p) {
        pose(p);
        poseHoldTicks = p.ticks;
    }

    private CaveIsopodPose basePose() {
        if (isInWater() && !onGround()) return CaveIsopodPose.SWIM;
        return navigation.isInProgress() ? CaveIsopodPose.WALK : CaveIsopodPose.IDLE;
    }

    @Override
    public TagKey<Item> foodTag() { return UndergroundTags.ISOPOD_FOOD; }

    @Override
    protected int itemsPerFrass() { return UndergroundTuning.ISOPOD_ITEMS_PER_FRASS; }

    @Override
    protected int digestTicksTotal() { return UndergroundTuning.ISOPOD_DIGEST_TICKS; }

    @Override
    protected void onFoodEaten() {
        if (!level().isClientSide() && !curled) setPose(CaveIsopodPose.FEED);
    }

    @Override
    protected void onFrassProduced(ServerLevel level) {
        if (moltPhase == 0) {
            moltPhase = 1;
            moltTicks = UndergroundTuning.ISOPOD_MOLT_MIN
                    + random.nextInt(UndergroundTuning.ISOPOD_MOLT_MAX - UndergroundTuning.ISOPOD_MOLT_MIN + 1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            CaveIsopodPose p = animPose();
            if (p != lastClientPose) { poseAnimation.start(tickCount); lastClientPose = p; }
            if (hurtTime > 0 && lastHurtTime == 0) hurtAnimation.start(tickCount);
            lastHurtTime = hurtTime;
            return;
        }
        if (poseHoldTicks > 0) {
            poseHoldTicks--;
            if (poseHoldTicks == 0) {
                if (animPose() == CaveIsopodPose.CURL) pose(curled ? CaveIsopodPose.CURLED : basePose());
                else if (animPose() != CaveIsopodPose.CURLED) pose(basePose());
            }
        } else if (!curled && animPose() != CaveIsopodPose.CURLED) {
            pose(basePose());
        }
        if (moltTicks > 0) {
            moltTicks--;
            if (moltTicks == 0) {
                if (moltPhase == 1 && level() instanceof ServerLevel server) {
                    spawnAtLocation(server, new ItemStack(UndergroundItems.ISOPOD_PLATE));
                    moltPhase = 2;
                    moltTicks = UndergroundTuning.ISOPOD_SECOND_HALF_DELAY;
                } else if (moltPhase == 2 && level() instanceof ServerLevel server) {
                    spawnAtLocation(server, new ItemStack(UndergroundItems.ISOPOD_PLATE));
                    moltPhase = 0;
                    moltTicks = -1;
                }
            }
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new CurlUpGoal(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
    }

    @Override
    public boolean canBreatheUnderwater() { return true; }

    @Override
    protected boolean shouldTakeDrowningDamage() { return false; }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) { return 1 + level.getRandom().nextInt(3); }

    @Override
    public boolean isCurled() { return curled; }

    @Override
    public void setCurled(boolean curled) {
        this.curled = curled;
        setPose(curled ? CaveIsopodPose.CURL : CaveIsopodPose.UNCURL);
    }

    @Override
    public double curlArmorBonus() { return UndergroundTuning.ISOPOD_ARMOR_CURLED_BONUS; }

    @Override
    public TagKey<EntityType<?>> curlThreatTag() { return UndergroundTags.ISOPOD_PREDATORS; }

    @Override
    public double curlThreatRange() { return UndergroundTuning.ISOPOD_THREAT_RANGE; }

    @Override
    public int curlMinTicks() { return UndergroundTuning.ISOPOD_CURL_MIN; }

    @Override
    public int curlMaxTicks() { return UndergroundTuning.ISOPOD_CURL_MAX; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("MoltPhase", moltPhase);
        out.putInt("MoltTicks", moltTicks);
        out.putInt("Variant", variant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        moltPhase = in.getIntOr("MoltPhase", 0);
        moltTicks = in.getIntOr("MoltTicks", -1);
        entityData.set(VARIANT, in.getIntOr("Variant", 0));
    }

    public static boolean canSpawn(EntityType<CaveIsopodEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return false;
        if (!level.getFluidState(pos).is(FluidTags.WATER) && !level.getFluidState(pos.below()).is(FluidTags.WATER)) return false;
        if (!level.getBiome(pos).is(UndergroundTags.ISOPOD_HABITAT)) return false;
        if (level.getLevel() != null) {
            AABB area = new AABB(pos).inflate(UndergroundTuning.ISOPOD_LOCAL_RADIUS);
            int nearby = level.getLevel().getEntitiesOfClass(CaveIsopodEntity.class, area).size();
            if (nearby >= UndergroundTuning.ISOPOD_LOCAL_CAP) return false;
        }
        return true;
    }
}
