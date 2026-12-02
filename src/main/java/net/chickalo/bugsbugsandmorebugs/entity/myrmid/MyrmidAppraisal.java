package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * How one particular Myrmid judges goods. Built on {@link MyrmidItemValues} and the worker's own traits, memories
 * and circumstances; there are no fixed recipes. The same offer to the same worker in the same situation always
 * gets the same answer: poor bargaining knowledge produces a stable <i>misjudgement</i> per item (it may overpay or
 * underpay), not a reroll.
 */
public final class MyrmidAppraisal {
    private MyrmidAppraisal() {}

    public enum Verdict {
        ENTHUSIASTIC, ACCEPT, FAVORITE, HESITANT, UNFAVORABLE, INSULTING, DISLIKED, UNTRADEABLE;
        public boolean accepted() { return this == ENTHUSIASTIC || this == ACCEPT || this == FAVORITE; }
    }
    /** {@code count} items like {@code template} from one inventory slot. */
    public record Offer(int slot, ItemStack template, int count) {
        public ItemStack stack() { return template.copyWithCount(count); }
    }

    // -- perception ---------------------------------------------------------------------------------------------
    /** Stable per-worker, per-item error in [1 - spread, 1 + spread]; spread grows as bargaining knowledge falls. */
    static double misjudgement(UUID worker, ItemStack stack, int salt, int bargaining) {
        long h = worker.getMostSignificantBits() * 31L + worker.getLeastSignificantBits();
        h ^= BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().hashCode() * 0x9E3779B97F4A7C15L + salt;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        double u = (h >>> 11) * 0x1.0p-53;
        double spread = (100 - bargaining) / 100.0 * 0.6;
        return 1.0 + (u * 2.0 - 1.0) * spread;
    }
    /** Personal taste: 2 favourite, -1 disliked, 0 for everything that is not one of the gift foods. */
    static int taste(MyrmidTraits traits, ItemStack stack) {
        return traits.acceptsGiftType(stack) ? traits.preference(stack) : 0;
    }
    public static boolean dislikes(MyrmidWorkerEntity worker, ItemStack stack) { return taste(worker.traits(), stack) < 0; }

    /** What receiving this stack is worth to the worker. */
    public static double acquireValue(MyrmidWorkerEntity worker, ServerLevel level, ItemStack stack) {
        if (!MyrmidItemValues.tradeable(stack)) return 0;
        MyrmidTraits t = worker.traits();
        double unit = MyrmidItemValues.unitValue(stack) * misjudgement(worker.getUUID(), stack, 1, t.bargaining());
        int taste = taste(t, stack);
        if (taste < 0) return 0;
        if (taste == 2) unit *= 1.8;
        if (stack.is(AphidContent.HONEYDEW)) unit *= 1.25;
        // Plenty of something already makes more of it less interesting.
        unit *= Math.clamp(1.15 - worker.inventory().countOf(stack) / 48.0, 0.55, 1.15);
        MyrmidColonyData.Colony home = worker.home();
        if (home != null) unit *= MyrmidColonyStorage.get(level).demandFactor(level, home, stack);
        int n = stack.getCount();
        return unit * (Math.min(n, 16) + Math.max(0, n - 16) * 0.75);
    }
    /** What parting with {@code count} of this stack costs the worker. */
    public static double giveValue(MyrmidWorkerEntity worker, ItemStack stack, int count) {
        MyrmidTraits t = worker.traits();
        double unit = MyrmidItemValues.unitValue(stack) * misjudgement(worker.getUUID(), stack, 2, t.bargaining());
        int taste = taste(t, stack);
        if (taste == 2) unit *= 1.6;
        else if (taste < 0) unit *= 0.7;
        if (count >= worker.inventory().countOf(stack)) unit *= 1.2;   // giving away the last of something
        return unit * count;
    }
    /**
     * How much more (or less) a worker wants to receive than it gives. Generosity, friendliness, personal trust and
     * colony reputation all lower it; self-interest, distrust and colony ill-will raise it.
     */
    public static double requiredRatio(MyrmidWorkerEntity worker, UUID player) {
        MyrmidTraits t = worker.traits();
        double ratio = 1.0 + (50 - t.generosity()) * 0.008;
        MyrmidColonyData.Colony home = worker.home();
        int reputation = home == null ? 0 : home.reputationOf(player);
        double relation = Math.clamp((worker.trustOf(player) + reputation) / 2.0, -100, 100);
        ratio *= 1.0 - relation * 0.0025;
        ratio *= 1.0 - (t.friendliness() - 50) * 0.002;
        return Math.clamp(ratio, 0.55, 1.6);
    }

    // -- judging an exchange --------------------------------------------------------------------------------------
    public static Verdict judge(MyrmidWorkerEntity worker, ServerLevel level, UUID player, ItemStack payment, Offer offer) {
        if (!MyrmidItemValues.tradeable(payment)) return Verdict.UNTRADEABLE;
        if (dislikes(worker, payment)) return Verdict.DISLIKED;
        double receive = acquireValue(worker, level, payment);
        double give = Math.max(0.01, giveValue(worker, offer.template(), offer.count()));
        double need = requiredRatio(worker, player), ratio = receive / give;
        boolean favourite = taste(worker.traits(), payment) == 2;
        if (ratio >= need * 1.45) return favourite ? Verdict.FAVORITE : Verdict.ENTHUSIASTIC;
        if (ratio >= need) return favourite ? Verdict.FAVORITE : Verdict.ACCEPT;
        if (ratio >= need * 0.85) return Verdict.HESITANT;
        if (ratio >= need * 0.45) return Verdict.UNFAVORABLE;
        return Verdict.INSULTING;
    }

    // -- choosing what to offer -------------------------------------------------------------------------------------
    /** How many of a slot the worker would part with: favourites keep two back; untradeables never leave. */
    static int willingToGive(MyrmidWorkerEntity worker, int slot) {
        MyrmidInventory inv = worker.inventory();
        int available = inv.available(slot);
        if (available <= 0) return 0;
        ItemStack stack = inv.item(slot);
        if (!MyrmidItemValues.tradeable(stack)) return 0;
        return taste(worker.traits(), stack) == 2 ? Math.max(0, available - 2) : available;
    }
    /** Slots the worker is willing to offer, most expendable first (disliked, then plentiful). Deterministic. */
    public static List<Integer> offerCandidates(MyrmidWorkerEntity worker) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < MyrmidInventory.SIZE; i++) if (willingToGive(worker, i) > 0) out.add(i);
        out.sort(Comparator.<Integer>comparingInt(i -> taste(worker.traits(), worker.inventory().item(i)) < 0 ? 0 : 1)
            .thenComparingInt(i -> -willingToGive(worker, i)).thenComparingInt(i -> i));
        return out;
    }
    /** Myrmid-offering mode: about half of what it can spare from one slot (one, for unstackable goods). */
    public static Offer offerFromSlot(MyrmidWorkerEntity worker, int slot) {
        int spare = willingToGive(worker, slot);
        if (spare <= 0) return null;
        ItemStack stack = worker.inventory().item(slot);
        int count = stack.getMaxStackSize() <= 1 ? 1 : Math.max(1, (spare + 1) / 2);
        return new Offer(slot, stack.copyWithCount(1), Math.min(count, stack.getMaxStackSize()));
    }
    /**
     * Player-offering mode: the goods from its own inventory it believes are a fair return for {@code payment},
     * by its own judgement and appetite. Never exceeds what it can spare. Null when nothing suitable exists.
     */
    public static Offer counterOffer(MyrmidWorkerEntity worker, ServerLevel level, UUID player, ItemStack payment) {
        double target = acquireValue(worker, level, payment) / requiredRatio(worker, player);
        if (target <= 0) return null;
        Offer best = null;
        double bestValue = 0;
        for (int slot : offerCandidates(worker)) {
            ItemStack stack = worker.inventory().item(slot);
            int limit = Math.min(willingToGive(worker, slot), stack.getMaxStackSize()), k = 0;
            while (k < limit && giveValue(worker, stack, k + 1) <= target * 1.05) k++;
            if (k == 0) continue;
            double value = giveValue(worker, stack, k);
            if (value > bestValue) { best = new Offer(slot, stack.copyWithCount(1), k); bestValue = value; }
        }
        return best;
    }
}
