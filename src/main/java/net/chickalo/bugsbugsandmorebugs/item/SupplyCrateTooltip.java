package net.chickalo.bugsbugsandmorebugs.item;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Tooltip payload for the graphical nine-slot preview; rendered client-side by ClientSupplyCrateTooltip. */
public record SupplyCrateTooltip(NonNullList<ItemStack> items) implements TooltipComponent { }
