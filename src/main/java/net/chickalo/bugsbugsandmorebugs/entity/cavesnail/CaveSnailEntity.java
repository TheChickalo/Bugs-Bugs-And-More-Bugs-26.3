package net.chickalo.bugsbugsandmorebugs.entity.cavesnail;

import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailEntity;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.underground.entity.CaveMossGrazeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * REAL IMPLEMENTATION (Revision 2 #6), replacing the earlier "SCAFFOLD ONLY" version. Reuses all
 * {@link SnailEntity} behaviour (shell retreat, climbing, trust, breeding) and only changes what a
 * cave-dwelling snail needs: cave food, cave offspring, cave spawn rules, cave moss grazing, and a
 * render-time regional skin derived from the entity's own UUID rather than a new synced field.
 *
 * <p>{@code depositSlime}'s sand-floor requirement (private in SnailEntity, so not overridable here)
 * is corrected separately by {@code CaveSnailSlimeMixin}.
 */
public class CaveSnailEntity extends SnailEntity {
    public final AnimationState hurtState = new AnimationState();
    private int lastHurtTime;

    public CaveSnailEntity(EntityType<? extends CaveSnailEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.07)
                .add(Attributes.FOLLOW_RANGE, 16.0).add(Attributes.TEMPT_RANGE, 10.0);
    }

    /** 0 limestone, 1 rooted, 2 drowned, 3 stillwater -- stable per individual, no synced field needed. */
    public int caveVariant() {
        return Math.floorMod(getUUID().hashCode(), 4);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new CaveMossGrazeGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(UndergroundTags.CAVE_SNAIL_FOOD);
    }

    @Override
    public CaveSnailEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return CaveSnailContent.ENTITY.create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        // The inherited surface-variant roll is harmless dead weight: caveVariant() (used by the
        // renderer) is derived from the UUID instead, never from SnailEntity's own private VARIANT field.
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    public static boolean canSpawnCaveSnail(EntityType<CaveSnailEntity> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) return false;
        var box = type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (!level.noCollision(box)) return false;
        return level.getBiome(pos).is(UndergroundTags.CAVE_SNAIL_HABITAT);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (hurtTime > 0 && lastHurtTime == 0) hurtState.start(tickCount);
            lastHurtTime = hurtTime;
        }
    }
}
