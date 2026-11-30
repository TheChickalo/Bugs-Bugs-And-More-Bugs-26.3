package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood;

import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidBroodAnimator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Stationary, persistent brood for nursery integration; no automatic growth or item conversion. */
public final class MyrmidBroodEntity extends PathfinderMob implements MyrmidBroodAnimated {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MyrmidBroodEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PIGMENTED = SynchedEntityData.defineId(MyrmidBroodEntity.class, EntityDataSerializers.BOOLEAN);
    private MyrmidBroodAnimator animator;
    public MyrmidBroodEntity(EntityType<? extends MyrmidBroodEntity> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }
    @Override protected void registerGoals() { }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, MyrmidBroodStage.EGG.ordinal());
        builder.define(PIGMENTED, false);
    }
    public void setBroodStage(MyrmidBroodStage stage) {
        entityData.set(STAGE, stage == null || stage == MyrmidBroodStage.NONE ? MyrmidBroodStage.EGG.ordinal() : stage.ordinal());
    }
    @Override public MyrmidBroodStage broodStage() {
        return MyrmidBroodStage.values()[Math.clamp(entityData.get(STAGE), 1, MyrmidBroodStage.values().length - 1)];
    }
    @Override public boolean broodPigmented() { return broodStage() == MyrmidBroodStage.PUPA && entityData.get(PIGMENTED); }
    @Override public MyrmidBroodAnimator broodAnimator() {
        if (animator == null) animator = new MyrmidBroodAnimator();
        return animator;
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            broodAnimator().setState(broodStage().restClip);
            broodAnimator().tick();
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("BroodStage", broodStage().ordinal());
        out.putBoolean("BroodPigmented", entityData.get(PIGMENTED));
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(STAGE, Math.clamp(in.getIntOr("BroodStage", 1), 1, MyrmidBroodStage.values().length - 1));
        entityData.set(PIGMENTED, in.getBooleanOr("BroodPigmented", false));
    }
}
