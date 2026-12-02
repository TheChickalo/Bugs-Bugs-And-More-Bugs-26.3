package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.Arrays;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A bounded eight-slot, server-owned inventory. Never generates goods or shares mutable stacks.
 * Part of a slot can be reserved for an open negotiation: reserved items are invisible to sharing, gifting and
 * apologies until the reservation is released or the trade completes. Reservations are transient (never saved).
 */
public final class MyrmidInventory {
    public static final int SIZE = 8;
    private final ItemStack[] slots = new ItemStack[SIZE];
    private final int[] reserved = new int[SIZE];
    public MyrmidInventory() { Arrays.fill(slots, ItemStack.EMPTY); }
    public ItemStack item(int slot) { return slots[slot].copy(); }
    public ItemStack firstItem() {
        for (ItemStack stack : slots) if (!stack.isEmpty()) return stack.copyWithCount(1);
        return ItemStack.EMPTY;
    }
    /** Items in a slot that are not reserved for a negotiation. */
    public int available(int slot) { return Math.max(0, slots[slot].getCount() - reserved[slot]); }
    public int reserved(int slot) { return reserved[slot]; }
    /** Total units of an item (same components) this worker owns. */
    public int countOf(ItemStack like) {
        int n = 0;
        for (ItemStack stack : slots) if (ItemStack.isSameItemSameComponents(stack, like)) n += stack.getCount();
        return n;
    }
    public boolean reserve(int slot, int count) {
        if (slot < 0 || slot >= SIZE || count <= 0 || available(slot) < count) return false;
        reserved[slot] += count;
        return true;
    }
    public void release(int slot, int count) {
        if (slot >= 0 && slot < SIZE) reserved[slot] = Math.max(0, reserved[slot] - Math.max(0, count));
    }
    /** Whether the reserved goods are still exactly what was promised. */
    public boolean holdsReserved(int slot, ItemStack template, int count) {
        return slot >= 0 && slot < SIZE && reserved[slot] >= count && slots[slot].getCount() >= count
            && ItemStack.isSameItemSameComponents(slots[slot], template);
    }
    /** Whether {@code incoming} fits entirely once {@code count} items leave {@code slot}. Simulated on copies. */
    public boolean canAcceptAfterRemoving(int slot, int count, ItemStack incoming) {
        ItemStack[] sim = new ItemStack[SIZE];
        for (int i = 0; i < SIZE; i++) sim[i] = slots[i].copy();
        if (slot >= 0 && slot < SIZE) sim[slot].shrink(count);
        return insertInto(sim, incoming.copy()).isEmpty();
    }
    /** Removes reserved goods, clearing that reservation. Caller must have checked {@link #holdsReserved}. */
    public ItemStack takeReserved(int slot, int count) {
        if (!holdsReserved(slot, slots[slot], count)) return ItemStack.EMPTY;
        ItemStack out = slots[slot].copyWithCount(count);
        slots[slot].shrink(count);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        reserved[slot] -= count;
        return out;
    }
    /** All or nothing: inserts the whole stack, or changes nothing and returns false. */
    public boolean insertAll(ItemStack incoming) {
        ItemStack[] sim = new ItemStack[SIZE];
        for (int i = 0; i < SIZE; i++) sim[i] = slots[i].copy();
        if (!insertInto(sim, incoming.copy()).isEmpty()) return false;
        System.arraycopy(sim, 0, slots, 0, SIZE);
        for (int i = 0; i < SIZE; i++) if (slots[i].isEmpty()) slots[i] = ItemStack.EMPTY;
        return true;
    }
    private static ItemStack insertInto(ItemStack[] target, ItemStack stack) {
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            ItemStack s = target[i];
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) {
                int add = Math.min(stack.getCount(), s.getMaxStackSize() - s.getCount());
                if (add > 0) { s.grow(add); stack.shrink(add); }
            }
        }
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            if (target[i].isEmpty()) {
                int put = Math.min(stack.getCount(), stack.getMaxStackSize());
                target[i] = stack.copyWithCount(put);
                stack.shrink(put);
            }
        }
        return stack;
    }
    public boolean insertOne(ItemStack source) {
        if (source.isEmpty()) return false;
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = slots[i];
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, source)
                    && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                return true;
            }
        }
        for (int i = 0; i < SIZE; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = source.copyWithCount(1);
                return true;
            }
        }
        return false;
    }
    /** A generous worker may share a surplus, but never gives away its last unit. */
    public boolean shareOne(MyrmidInventory recipient, MyrmidTraits preference) {
        return !shareOneForDisplay(recipient, preference).isEmpty();
    }
    public ItemStack shareOneForDisplay(MyrmidInventory recipient, MyrmidTraits preference) {
        if (recipient == this) return ItemStack.EMPTY;
        for (int desired : new int[]{2, 0}) {
            for (int i = 0; i < SIZE; i++) {
                ItemStack stack = slots[i];
                if (available(i) < 2 || !preference.acceptsGiftType(stack)
                        || preference.preference(stack) != desired) continue;
                if (recipient.insertOne(stack)) {
                    ItemStack shown = stack.copyWithCount(1);
                    stack.shrink(1);
                    return shown;
                }
            }
        }
        return ItemStack.EMPTY;
    }
    /** Apologies are deliberate gifts, and may use the donor's last item. */
    public boolean hasApologyGift(MyrmidTraits recipient) {
        for (int i = 0; i < SIZE; i++) if (available(i) > 0 && recipient.acceptsGiftType(slots[i])) return true;
        return false;
    }
    public int selectApologyGift(MyrmidTraits recipient, boolean thoughtful, RandomSource random) {
        int chosen = -1, seen = 0, best = Integer.MIN_VALUE;
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = slots[i];
            if (available(i) <= 0 || !recipient.acceptsGiftType(stack)) continue;
            int rank = thoughtful ? recipient.preference(stack) : 0;
            if (rank > best) { chosen = i; best = rank; seen = 1; }
            else if (rank == best && random.nextInt(++seen) == 0) chosen = i;
        }
        return chosen;
    }
    public boolean transferOne(int slot, MyrmidInventory recipient) {
        if (recipient == this || slot < 0 || slot >= SIZE || available(slot) <= 0) return false;
        ItemStack stack = slots[slot];
        if (!recipient.insertOne(stack)) return false;
        stack.shrink(1);
        return true;
    }
    public void save(ValueOutput out) {
        for (int i = 0; i < SIZE; i++)
            if (!slots[i].isEmpty()) out.store("MyrmidItem" + i, ItemStack.CODEC, slots[i]);
    }
    public void load(ValueInput in) {
        Arrays.fill(slots, ItemStack.EMPTY);
        Arrays.fill(reserved, 0);
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = in.read("MyrmidItem" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty()) slots[i] = stack.copyWithCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
        }
    }
}
