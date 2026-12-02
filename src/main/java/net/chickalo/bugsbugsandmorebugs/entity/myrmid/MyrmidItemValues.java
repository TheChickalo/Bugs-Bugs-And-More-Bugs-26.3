package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateStorage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

/**
 * Objective, data-driven worth of goods, before any individual Myrmid's opinion. Values come from item tags
 * ({@code bugsbugsandmorebugs:myrmid/value/<tier>} and {@code bugsbugsandmorebugs:myrmid/untradeable}), so packs and
 * other mods can classify their own items. The highest matching tier wins; unlisted items get {@link #DEFAULT}.
 * These numbers are never shown to players: Myrmids trade goods for goods, not for a hidden currency.
 */
public final class MyrmidItemValues {
    private MyrmidItemValues() {}

    public enum Tier {
        PRECIOUS("precious", 150), HIGH("high", 40), MODERATE("moderate", 12), LOW("low", 4), TRIVIAL("trivial", 1);
        public final TagKey<Item> tag;
        public final double value;
        Tier(String name, double value) { this.tag = tag("myrmid/value/" + name); this.value = value; }
    }
    public static final TagKey<Item> UNTRADEABLE = tag("myrmid/untradeable");
    /** Worth of an item no tag mentions: a little above dirt, below a crop. */
    public static final double DEFAULT = 3;

    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, MyrmidContent.id(path)); }

    /** Untradeable: tagged as such, or carrying an inventory of its own (filled crates, shulkers, bundles). */
    public static boolean tradeable(ItemStack stack) {
        if (stack.isEmpty() || stack.is(UNTRADEABLE)) return false;
        if (SupplyCrateStorage.hasContents(stack)) return false;
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle == null || bundle.isEmpty();
    }

    /** Objective worth of one item of this stack, adjusted for wear and enchantment. */
    public static double unitValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        double value = DEFAULT;
        for (Tier tier : Tier.values()) {
            if (stack.is(tier.tag)) { value = tier.value; break; }
        }
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0)
            value *= Math.max(0.15, 1.0 - (double) stack.getDamageValue() / stack.getMaxDamage());
        if (stack.isEnchanted()) value *= 1.5;
        return value;
    }

    public static double stackValue(ItemStack stack) { return unitValue(stack) * stack.getCount(); }
}
