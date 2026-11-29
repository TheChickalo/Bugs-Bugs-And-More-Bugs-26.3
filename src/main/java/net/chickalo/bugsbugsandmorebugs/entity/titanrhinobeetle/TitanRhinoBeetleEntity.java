package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle;

import java.util.EnumSet;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class TitanRhinoBeetleEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(TitanRhinoBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRUST = SynchedEntityData.defineId(TitanRhinoBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(TitanRhinoBeetleEntity.class, EntityDataSerializers.INT);
    // Remote client entities do not reliably maintain the server's on-ground flag.
    private static final EntityDataAccessor<Boolean> ANIMATION_GROUNDED = SynchedEntityData.defineId(TitanRhinoBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int IDLE = 0, EATING = 1, RESTING = 2;
    private int actionTicks, restCooldown = 600;
    public TitanRhinoBeetleEntity(EntityType<? extends TitanRhinoBeetleEntity> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.FOLLOW_RANGE, 16.0)
            .add(Attributes.TEMPT_RANGE, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder); builder.define(VARIANT, -1); builder.define(TRUST, 0); builder.define(ACTION, IDLE); builder.define(ANIMATION_GROUNDED, true);
    }
    public int variant() { return Math.max(0, entityData.get(VARIANT)); }
    public int action() { return entityData.get(ACTION); }
    public boolean animationGrounded() { return entityData.get(ANIMATION_GROUNDED); }
    private static boolean food(ItemStack s) { return s.is(Items.APPLE) || s.is(Items.SWEET_BERRIES) || s.is(Items.GLOW_BERRIES); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return action() != IDLE || isVehicle(); }
            @Override public boolean canContinueToUse() { return canUse(); }
            @Override public void start() { getNavigation().stop(); }
            @Override public void tick() { getNavigation().stop(); }
        });
        goalSelector.addGoal(2, new TemptGoal(this, 0.85, TitanRhinoBeetleEntity::food, false));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.50));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }
    public static boolean canSpawn(EntityType<TitanRhinoBeetleEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.getLevel().dimension().equals(ModDimensions.ELSEWHEREDIM_LEVEL_KEY)) return false;
        if (pos.getY() < 64 || level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - pos.getY() > 3) return false;
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
            && level.getFluidState(pos).isEmpty() && level.noCollision(type.getSpawnAABB(pos.getX()+0.5, pos.getY(), pos.getZ()+0.5));
    }
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (food(held)) {
            if (level() instanceof ServerLevel && action() == IDLE && !isVehicle() && isAlive()) {
                if (!player.isCreative()) held.shrink(1);
                entityData.set(TRUST, Math.min(3, entityData.get(TRUST)+1));
                heal(3.0F); setPersistenceRequired(); getNavigation().stop();
                actionTicks = 50; entityData.set(ACTION, EATING);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && entityData.get(TRUST) >= 3 && action() == IDLE && !isVehicle() && onGround() && !player.isShiftKeyDown()) {
            if (level() instanceof ServerLevel) { getNavigation().stop(); if (!player.startRiding(this)) return InteractionResult.PASS; }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }
    @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger(); }
    @Override protected boolean canAddPassenger(Entity passenger) { return !isVehicle() && passenger instanceof Player; }
    @Override protected void tickRidden(Player controller, Vec3 input) {
        super.tickRidden(controller, input); setYRot(controller.getYRot()); setXRot(0F); yBodyRot = getYRot(); yHeadRot = getYRot();
    }
    @Override protected Vec3 getRiddenInput(Player controller, Vec3 input) {
        return new Vec3(controller.xxa * 0.45F, 0, controller.zza * (controller.zza < 0 ? 0.3F : 1F));
    }
    @Override protected float getRiddenSpeed(Player controller) { return 0.15F; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 2.20 * scale, -0.0625 * scale);
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        entityData.set(ANIMATION_GROUNDED, onGround());
        if (entityData.get(VARIANT) < 0) entityData.set(VARIANT, random.nextInt(5));
        if (restCooldown > 0) restCooldown--;
        if (actionTicks > 0 && (--actionTicks == 0 || isInWater() || isVehicle() || hurtTime > 0)) { actionTicks = 0; entityData.set(ACTION, IDLE); }
        if (action() == IDLE && !isVehicle() && onGround() && !isInWater() && restCooldown == 0 && getNavigation().isDone()) {
            actionTicks = 160 + random.nextInt(161); restCooldown = 1200 + random.nextInt(1201); entityData.set(ACTION, RESTING);
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out); out.putInt("Variant", entityData.get(VARIANT)); out.putInt("Trust", entityData.get(TRUST));
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in); entityData.set(VARIANT, Math.clamp(in.getIntOr("Variant", -1), -1, 4)); entityData.set(TRUST, Math.clamp(in.getIntOr("Trust", 0), 0, 3));
    }
}
