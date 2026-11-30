package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.Arrays;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bounded eight-slot, server-owned inventory. Never generates goods or shares mutable stacks. */
public final class MyrmidInventory {
    public static final int SIZE = 8;
    private final ItemStack[] slots = new ItemStack[SIZE];
    public MyrmidInventory() { Arrays.fill(slots, ItemStack.EMPTY); }
    public ItemStack item(int slot) { return slots[slot].copy(); }
    public ItemStack firstItem() {
        for (ItemStack stack : slots) if (!stack.isEmpty()) return stack.copyWithCount(1);
        return ItemStack.EMPTY;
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
                if (stack.getCount() < 2 || !preference.acceptsGiftType(stack)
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
        for (ItemStack stack : slots) if (recipient.acceptsGiftType(stack)) return true;
        return false;
    }
    public int selectApologyGift(MyrmidTraits recipient, boolean thoughtful, RandomSource random) {
        int chosen = -1, seen = 0, best = Integer.MIN_VALUE;
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = slots[i];
            if (!recipient.acceptsGiftType(stack)) continue;
            int rank = thoughtful ? recipient.preference(stack) : 0;
            if (rank > best) { chosen = i; best = rank; seen = 1; }
            else if (rank == best && random.nextInt(++seen) == 0) chosen = i;
        }
        return chosen;
    }
    public boolean transferOne(int slot, MyrmidInventory recipient) {
        if (recipient == this || slot < 0 || slot >= SIZE || slots[slot].isEmpty()) return false;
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
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = in.read("MyrmidItem" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty()) slots[i] = stack.copyWithCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
        }
    }
}
