package net.chickalo.bugsbugsandmorebugs.entity.aphid;

import java.util.EnumMap;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Passive sap feeder. Gameplay runs on server; all supplied animations run on client. */
public final class AphidEntity extends PathfinderMob implements AphidAnimated {
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(AphidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEQUENCE = SynchedEntityData.defineId(AphidEntity.class, EntityDataSerializers.INT);
    private static final int FEED_COOLDOWN = 2400, FEED_TICKS = 80;
    private int cooldown = 200, actionTicks, fleeTicks, seenSequence = -1, nextPlantScan, readyTicks;
    private boolean honeydewReady, harvestedThisAction, wasGrounded = true;
    private final EnumMap<AphidAnimation, AnimationState> states = new EnumMap<>(AphidAnimation.class);
    private final float[] blend = new float[AphidAnimation.VALUES.length], previousBlend = new float[blend.length];
    private int clientActionAge;

    public AphidEntity(EntityType<? extends AphidEntity> type, Level level) {
        super(type, level);
        for (AphidAnimation a : AphidAnimation.VALUES) states.put(a, new AnimationState());
    }
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 4.0)
            .add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.FOLLOW_RANGE, 8.0);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, AphidAnimation.IDLE.ordinal());
        builder.define(SEQUENCE, 0);
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    private AphidAnimation pose() { return AphidAnimation.VALUES[entityData.get(POSE)]; }
    private void action(AphidAnimation a, int ticks) {
        entityData.set(POSE, a.ordinal());
        entityData.set(SEQUENCE, entityData.get(SEQUENCE) + 1);
        actionTicks = ticks;
    }
    private void idle() { action(AphidAnimation.IDLE, 0); }
    private boolean busy() { return actionTicks > 0; }
    @Override public AnimationState aphidAnimationState(AphidAnimation a) { return states.get(a); }
    @Override public float aphidBlend(AphidAnimation a, float partialTick) {
        int i = a.ordinal(); return previousBlend[i] + (blend[i] - previousBlend[i]) * partialTick;
    }
    @Override public boolean aphidScurrying() { return pose() == AphidAnimation.SCURRY || pose() == AphidAnimation.STARTLED || pose() == AphidAnimation.HURT; }
    @Override public int aphidVariant() {
        int v = Math.floorMod(getUUID().hashCode(), 20);
        return v < 10 ? 0 : v < 12 ? 1 : v < 14 ? 2 : v < 16 ? 3 : v < 18 ? 4 : 5;
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return busy() && fleeTicks == 0; }
            @Override public boolean canContinueToUse() { return canUse(); }
            @Override public void start() { getNavigation().stop(); }
            @Override public void tick() { getNavigation().stop(); }
        });
        goalSelector.addGoal(3, new PlantGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 3.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }
    private boolean host(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.is(BlockTags.CROPS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS);
    }
    private boolean nearbyPlant() {
        BlockPos p = blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 1, 1)))
            if (host(q)) return true;
        return false;
    }
    private final class PlantGoal extends Goal {
        private BlockPos target;
        private int time;
        PlantGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (cooldown > 0 || busy() || fleeTicks > 0 || honeydewReady || tickCount < nextPlantScan) return false;
            nextPlantScan = tickCount + 60 + random.nextInt(40);
            BlockPos p = blockPosition();
            double best = Double.MAX_VALUE; target = null;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-4,-1,-4), p.offset(4,1,4))) {
                if (!host(q)) continue;
                // Choose a free adjacent square, not the plant's collision box.
                for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos at = q.relative(d);
                    if (!level().getBlockState(at).isAir() || !level().getFluidState(at).isEmpty()) continue;
                    if (level().getBlockState(at.below()).getCollisionShape(level(),at.below()).isEmpty()) continue;
                    double dist = distanceToSqr(at.getX()+0.5, at.getY(), at.getZ()+0.5);
                    if (dist < best) { best = dist; target = at.immutable(); }
                }
            }
            return target != null;
        }
        @Override public void start() { time = 0; getNavigation().moveTo(target.getX()+0.5,target.getY(),target.getZ()+0.5,0.85); }
        @Override public boolean canContinueToUse() { return target != null && time < 100 && !busy() && fleeTicks == 0 && cooldown == 0; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            time++;
            if (nearbyPlant() && distanceToSqr(target.getX()+0.5,target.getY(),target.getZ()+0.5) < 1.1) {
                getNavigation().stop();
                // Face the nearest available host.
                BlockPos p = blockPosition();
                BlockPos closest = null; double best = Double.MAX_VALUE;
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,1,1))) {
                    if (!host(q)) continue;
                    double d = distanceToSqr(q.getX()+0.5,q.getY(),q.getZ()+0.5);
                    if (d < best) { best = d; closest = q.immutable(); }
                }
                if (closest != null) getLookControl().setLookAt(closest.getX()+0.5,closest.getY()+0.15,closest.getZ()+0.5,30F,30F);
                action(AphidAnimation.INVESTIGATE_PLANT,AphidAnimation.INVESTIGATE_PLANT.lengthTicks());
            } else if (getNavigation().isDone() && time % 20 == 0) getNavigation().moveTo(target.getX()+0.5,target.getY(),target.getZ()+0.5,0.85);
        }
        @Override public void stop() { target = null; getNavigation().stop(); }
    }
    /** Future farmer goal may reserve this aphid, stop nearby and call this when aligned. */
    public boolean beginTending() {
        if (!(level() instanceof ServerLevel) || !isAlive() || busy() || fleeTicks > 0 || !onGround() || isInWater()) return false;
        getNavigation().stop(); action(AphidAnimation.BEING_TENDED,48); return true;
    }
    public boolean hasHoneydew() { return honeydewReady; }
    /** Atomic server-side harvest. Call only after recipient inventory capacity has been checked. */
    public ItemStack collectHoneydew() {
        if (!(level() instanceof ServerLevel) || !isAlive() || !honeydewReady) return ItemStack.EMPTY;
        honeydewReady = false; readyTicks = 0; cooldown = FEED_COOLDOWN; return new ItemStack(AphidContent.HONEYDEW);
    }
    @Override public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
        boolean hit = super.hurtServer(server, source, amount);
        if (hit && isAlive()) { fleeTicks = 80; action(AphidAnimation.HURT, AphidAnimation.HURT.lengthTicks()); }
        return hit;
    }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) { tickAnimations(); return; }
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (cooldown > 0) --cooldown;
        if (honeydewReady && ++readyTicks >= 100) {
            ItemStack drop = collectHoneydew();
            if (!drop.isEmpty()) spawnAtLocation(server, drop);
        }
        if (fleeTicks > 0) --fleeTicks;
        if (isInWater() || !onGround()) {
            if (pose() != AphidAnimation.AIRBORNE) action(AphidAnimation.AIRBORNE,0);
            wasGrounded = false; return;
        }
        if (!wasGrounded) { wasGrounded = true; action(AphidAnimation.LAND,AphidAnimation.LAND.lengthTicks()); return; }
        if (fleeTicks > 0) {
            if (pose() == AphidAnimation.HURT && actionTicks > 0) { --actionTicks; return; }
            if (pose() != AphidAnimation.SCURRY) action(AphidAnimation.SCURRY,0);
            return;
        }
        if (busy()) {
            AphidAnimation a = pose();
            if ((a == AphidAnimation.INVESTIGATE_PLANT || a == AphidAnimation.FEED) && !nearbyPlant()) { idle(); return; }
            // 0.92 seconds rounds up to server tick 19: authoritative one-time resource marker.
            if (a == AphidAnimation.PRODUCE_HONEYDEW && !harvestedThisAction && actionTicks <= a.lengthTicks() - 19) {
                harvestedThisAction = true; honeydewReady = true; readyTicks = 0;
                server.sendParticles(ParticleTypes.FALLING_HONEY, getX(),getY()+0.16,getZ(),2,0.10,0.03,0.10,0.0);
            }
            if (--actionTicks > 0) return;
            switch (a) {
                case INVESTIGATE_PLANT -> action(AphidAnimation.FEED,FEED_TICKS);
                case FEED -> action(AphidAnimation.FEED_END,AphidAnimation.FEED_END.lengthTicks());
                case FEED_END -> { harvestedThisAction = false; action(AphidAnimation.PRODUCE_HONEYDEW,AphidAnimation.PRODUCE_HONEYDEW.lengthTicks()); }
                case PRODUCE_HONEYDEW, BEING_TENDED -> action(AphidAnimation.CONTENT,AphidAnimation.CONTENT.lengthTicks());
                default -> idle();
            }
            return;
        }
        if (pose() != AphidAnimation.IDLE) idle();
        if (getNavigation().isDone() && random.nextInt(180) == 0) {
            AphidAnimation a = switch (random.nextInt(5)) {
                case 0 -> AphidAnimation.GROOM; case 1 -> AphidAnimation.REST;
                case 2 -> AphidAnimation.IDLE_LOOK_AROUND; case 3 -> AphidAnimation.IDLE_SHIFT_WEIGHT;
                default -> AphidAnimation.ALERT;
            };
            action(a,a.lengthTicks());
        }
    }
    private void tickAnimations() {
        AphidAnimation current = pose(); int seq = entityData.get(SEQUENCE);
        if (seq != seenSequence) { seenSequence = seq; clientActionAge = 0; for (AphidAnimation a : AphidAnimation.VALUES) states.get(a).stop(); }
        ++clientActionAge;
        for (AphidAnimation a : AphidAnimation.VALUES) {
            boolean active = a == current && (a.looping || clientActionAge <= a.lengthTicks());
            AnimationState state = states.get(a);
            if (active) state.startIfStopped(tickCount); else state.stop();
            int i = a.ordinal(); previousBlend[i] = blend[i];
            float step = a == AphidAnimation.REST ? 0.1F : 1F/6F;
            blend[i] = active ? Math.min(1F,blend[i]+step) : Math.max(0F,blend[i]-step);
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out); out.putInt("HoneydewCooldown",cooldown); out.putInt("HoneydewReady",honeydewReady ? 1 : 0); out.putInt("HoneydewReadyTicks",readyTicks);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in); cooldown = Math.max(0,Math.min(FEED_COOLDOWN,in.getIntOr("HoneydewCooldown",200))); honeydewReady = in.getIntOr("HoneydewReady",0) != 0; readyTicks = Math.max(0,Math.min(99,in.getIntOr("HoneydewReadyTicks",0)));
    }
}
