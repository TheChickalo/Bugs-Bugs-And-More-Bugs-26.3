package net.chickalo.bugsbugsandmorebugs.entity.millipede;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.chickalo.bugsbugsandmorebugs.underground.entity.AbstractDecomposerEntity;
import net.chickalo.bugsbugsandmorebugs.underground.entity.Curlable;
import net.chickalo.bugsbugsandmorebugs.underground.entity.CurlUpGoal;
import net.chickalo.bugsbugsandmorebugs.underground.entity.MillipedeLitterGrazeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * REAL IMPLEMENTATION (Revision 2 #6, #8), replacing the "SCAFFOLD ONLY" version. Grazes leaf-litter
 * blocks ({@link MillipedeLitterGrazeGoal}) as its primary food source (feeding the shared decomposer
 * economy from {@link AbstractDecomposerEntity}), occasionally enriching the soil underneath into
 * Enriched Loam. Shares the {@link CurlUpGoal} defense with Cave Isopod (+10 armor here, per the stats
 * table). Unlike the other decomposers it has no alive molt -- the manifest only lists Elastic Chitin
 * as a death drop for this species, so none is produced here. Defensive Secretion is bottled from a
 * curled, recently-hurt ("provoked") individual with an empty glass bottle, on the same real cooldown
 * the manifest already defines ({@code MILLIPEDE_SECRETION_COOLDOWN}).
 */
public class GiantMillipedeEntity extends AbstractDecomposerEntity implements Curlable {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(GiantMillipedeEntity.class, EntityDataSerializers.INT);
    public final AnimationState poseAnimation = new AnimationState();
    public final AnimationState hurtAnimation = new AnimationState();
    private GiantMillipedePose lastClientPose = null;
    private int lastHurtTime;
    private int poseHoldTicks;

    private boolean curled;
    private int secretionCooldown;

    public GiantMillipedeEntity(EntityType<? extends GiantMillipedeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.ARMOR, UndergroundTuning.MILLIPEDE_ARMOR_BASE).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, GiantMillipedePose.IDLE.ordinal());
    }

    public GiantMillipedePose animPose() { return GiantMillipedePose.byId(entityData.get(POSE)); }
    protected void pose(GiantMillipedePose p) { if (animPose() != p) entityData.set(POSE, p.ordinal()); }

    private void setPose(GiantMillipedePose p) {
        pose(p);
        poseHoldTicks = p.ticks;
    }

    private GiantMillipedePose basePose() {
        return navigation.isInProgress() ? GiantMillipedePose.WALK : GiantMillipedePose.IDLE;
    }

    public void onGrazeStart() {
        if (!curled) setPose(GiantMillipedePose.FEED);
    }

    @Override
    public TagKey<Item> foodTag() { return UndergroundTags.MILLIPEDE_FOOD; }

    @Override
    protected int itemsPerFrass() { return UndergroundTuning.MILLIPEDE_ITEMS_PER_FRASS; }

    @Override
    protected int digestTicksTotal() { return UndergroundTuning.MILLIPEDE_DIGEST_TICKS; }

    @Override
    protected void onFoodEaten() {
        if (!level().isClientSide() && !curled) setPose(GiantMillipedePose.FEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            GiantMillipedePose p = animPose();
            if (p != lastClientPose) { poseAnimation.start(tickCount); lastClientPose = p; }
            if (hurtTime > 0 && lastHurtTime == 0) hurtAnimation.start(tickCount);
            lastHurtTime = hurtTime;
            return;
        }
        if (secretionCooldown > 0) secretionCooldown--;
        if (poseHoldTicks > 0) {
            poseHoldTicks--;
            if (poseHoldTicks == 0) {
                if (animPose() == GiantMillipedePose.CURL) pose(curled ? GiantMillipedePose.CURLED : basePose());
                else if (animPose() != GiantMillipedePose.CURLED) pose(basePose());
            }
        } else if (!curled && animPose() != GiantMillipedePose.CURLED) {
            pose(basePose());
        }
    }

    private boolean isProvoked() {
        return getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < UndergroundTuning.MILLIPEDE_PROVOKED_WINDOW;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE) && curled && isProvoked() && secretionCooldown <= 0) {
            if (level() instanceof ServerLevel) {
                secretionCooldown = UndergroundTuning.MILLIPEDE_SECRETION_COOLDOWN;
                setPose(GiantMillipedePose.SECRETE);
                ItemStack bottled = ItemUtils.createFilledResult(stack, player, new ItemStack(UndergroundItems.DEFENSIVE_SECRETION));
                return InteractionResult.SUCCESS.heldItemTransformedTo(bottled);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new CurlUpGoal(this));
        goalSelector.addGoal(2, new MillipedeLitterGrazeGoal(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) { return 1 + level.getRandom().nextInt(3); }

    @Override
    public boolean isCurled() { return curled; }

    @Override
    public void setCurled(boolean curled) {
        this.curled = curled;
        setPose(curled ? GiantMillipedePose.CURL : GiantMillipedePose.UNCURL);
    }

    @Override
    public double curlArmorBonus() { return UndergroundTuning.MILLIPEDE_ARMOR_CURLED_BONUS; }

    @Override
    public TagKey<EntityType<?>> curlThreatTag() { return UndergroundTags.SPRINGTAIL_PREDATORS; }

    @Override
    public double curlThreatRange() { return UndergroundTuning.MILLIPEDE_THREAT_RANGE; }

    @Override
    public int curlMinTicks() { return UndergroundTuning.MILLIPEDE_CURL_MIN; }

    @Override
    public int curlMaxTicks() { return UndergroundTuning.MILLIPEDE_CURL_MAX; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("SecretionCooldown", secretionCooldown);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        secretionCooldown = in.getIntOr("SecretionCooldown", 0);
    }

    public static boolean canSpawn(EntityType<GiantMillipedeEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.getLevel().dimension().equals(net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions.ELSEWHEREDIM_LEVEL_KEY)) return false;
        if (pos.getY() < -58) return false;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) return false;
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) return false;
        if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return false;
        if (!level.getBiome(pos).is(UndergroundTags.MILLIPEDE_HABITAT)) return false;
        if (level.getLevel() != null) {
            AABB area = new AABB(pos).inflate(UndergroundTuning.MILLIPEDE_LOCAL_RADIUS);
            int nearby = level.getLevel().getEntitiesOfClass(GiantMillipedeEntity.class, area).size();
            if (nearby >= UndergroundTuning.MILLIPEDE_LOCAL_CAP) return false;
        }
        return true;
    }
}
