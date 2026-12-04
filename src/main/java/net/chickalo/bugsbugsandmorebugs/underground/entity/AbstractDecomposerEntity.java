package net.chickalo.bugsbugsandmorebugs.underground.entity;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Shared behavior for Revision 2's three "decomposer" creatures (Giant Springtail, Giant Millipede,
 * Cave Isopod). All three eat qualifying organic items, hold a small internal buffer of
 * uneaten-but-swallowed food, and periodically digest a batch of it into one shared {@code Frass}
 * item -- this base class is the single real implementation of that economy (rather than three
 * separately hand-rolled, independently-bug-prone copies), parametrized per species via the abstract
 * methods below. Species-specific behavior (molting, predators, habitat, underwater handling for the
 * isopod) belongs in the subclass, not here.
 */
public abstract class AbstractDecomposerEntity extends PathfinderMob {
    protected int bufferedItems;
    protected int digestTicks;
    protected int eatCooldown;

    protected AbstractDecomposerEntity(EntityType<? extends AbstractDecomposerEntity> type, Level level) {
        super(type, level);
    }

    /** How many swallowed food items this species converts into one Frass. */
    protected abstract int itemsPerFrass();

    /** How long one digestion batch takes once enough items are buffered. */
    protected abstract int digestTicksTotal();

    /** Which items count as food for this species (also what {@link DecomposerEatItemGoal} looks for on the ground). */
    public abstract TagKey<Item> foodTag();

    /** Called once per completed digestion batch (i.e. once per Frass produced), for species-specific molt counters. */
    protected void onFrassProduced(ServerLevel level) {}

    /** Called whenever one food item is actually swallowed (ground-foraged or hand-fed), for species-specific feed animation. */
    protected void onFoodEaten() {}

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new DecomposerEatItemGoal(this));
    }

    public boolean canEatMore() {
        return bufferedItems < UndergroundTuning.DIGEST_BUFFER;
    }

    public boolean eatCooldownReady() {
        return eatCooldown <= 0;
    }

    /** Credits one swallowed food item to the buffer and resets the eat cooldown. Called by the goal and by hand-feeding. */
    public void swallowOneFoodItem() {
        bufferedItems = Math.min(UndergroundTuning.DIGEST_BUFFER, bufferedItems + 1);
        eatCooldown = UndergroundTuning.EAT_COOLDOWN;
        onFoodEaten();
    }

    @Override
    public void tick() {
        super.tick();
        if (eatCooldown > 0) eatCooldown--;
        if (!(level() instanceof ServerLevel server)) return;
        if (digestTicks > 0) {
            digestTicks--;
            if (digestTicks == 0) {
                bufferedItems = Math.max(0, bufferedItems - itemsPerFrass());
                spawnAtLocation(server, new ItemStack(UndergroundItems.FRASS));
                onFrassProduced(server);
            }
        } else if (bufferedItems >= itemsPerFrass()) {
            digestTicks = digestTicksTotal();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (canEatMore() && stack.is(foodTag())) {
            if (!player.isCreative()) stack.shrink(1);
            swallowOneFoodItem();
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("BufferedItems", bufferedItems);
        out.putInt("DigestTicks", digestTicks);
        out.putInt("EatCooldown", eatCooldown);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        bufferedItems = in.getIntOr("BufferedItems", 0);
        digestTicks = in.getIntOr("DigestTicks", 0);
        eatCooldown = in.getIntOr("EatCooldown", 0);
    }
}
