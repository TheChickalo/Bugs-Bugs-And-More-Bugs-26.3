package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.Arrays;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bounded eight-slot, server-owned inventory. Never generates goods or shares mutable stacks. */
public final class MyrmidInventory {
    public static final int SIZE = 8;
    private final ItemStack[] slots = new ItemStack[SIZE];
    public MyrmidInventory() { Arrays.fill(slots, ItemStack.EMPTY); }
    public ItemStack item(int slot) { return slots[slot].copy(); }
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
        if (recipient == this) return false;
        for (int desired : new int[]{2, 0}) {
            for (int i = 0; i < SIZE; i++) {
                ItemStack stack = slots[i];
                if (stack.getCount() < 2 || !preference.acceptsGiftType(stack)
                        || preference.preference(stack) != desired) continue;
                if (recipient.insertOne(stack)) {
                    stack.shrink(1);
                    return true;
                }
            }
        }
        return false;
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
