package net.chickalo.bugsbugsandmorebugs.inventory;

import java.util.List;
import net.chickalo.bugsbugsandmorebugs.item.SupplyCrateItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Shared Supply Crate rules for the placed block entity, the hand-held inventory and the tooltip.
 * Contents always travel in the vanilla {@code minecraft:container} component; a filled crate additionally
 * carries {@code max_stack_size = 1} so two crates can never merge, even with identical contents.
 */
public final class SupplyCrateStorage {
    public static final int SIZE = 9;
    /** Empty, otherwise-identical crates stack this far. */
    public static final int EMPTY_STACK_SIZE = 16;
    private SupplyCrateStorage() {}

    /**
     * Whether a stack may go into a Supply Crate. Rejects every Supply Crate, anything vanilla refuses to put in a
     * container item (shulker boxes), and any other item that is itself carrying an inventory.
     */
    public static boolean canStore(ItemStack stack) {
        if (stack.isEmpty()) return true;
        if (stack.getItem() instanceof SupplyCrateItem) return false;
        if (!stack.getItem().canFitInsideContainerItems()) return false;
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null && contents.nonEmptyItems().iterator().hasNext()) return false;
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle == null || bundle.isEmpty();
    }

    public static NonNullList<ItemStack> read(ItemStack crate) {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ItemContainerContents contents = crate.get(DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(items);
        return items;
    }

    /** Writes contents back into one specific crate stack; an emptied crate becomes stackable again. */
    public static void write(ItemStack crate, List<ItemStack> items) {
        if (isEmpty(items)) {
            // Restore the item's own defaults (not a "removed" marker), so an emptied crate stacks with fresh ones.
            crate.copyFrom(DataComponents.CONTAINER, crate.getItem().components());
            crate.copyFrom(DataComponents.MAX_STACK_SIZE, crate.getItem().components());
        } else {
            crate.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            crate.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    public static boolean isEmpty(List<ItemStack> items) {
        for (ItemStack stack : items) if (!stack.isEmpty()) return false;
        return true;
    }

    public static int occupied(List<ItemStack> items) {
        int n = 0;
        for (ItemStack stack : items) if (!stack.isEmpty()) n++;
        return n;
    }

    public static boolean hasContents(ItemStack crate) {
        ItemContainerContents contents = crate.get(DataComponents.CONTAINER);
        return contents != null && contents.nonEmptyItems().iterator().hasNext();
    }
}
