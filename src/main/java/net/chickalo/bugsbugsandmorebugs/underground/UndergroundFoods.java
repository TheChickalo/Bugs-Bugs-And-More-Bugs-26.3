package net.chickalo.bugsbugsandmorebugs.underground;

import net.minecraft.world.food.FoodProperties;

/** Food values. Matches the figures already published in IMPLEMENTATION_STATUS.md: raw 2/0.3, cooked 6/0.6. */
public final class UndergroundFoods {
    private UndergroundFoods() {}

    public static final FoodProperties RAW_BUG_MEAT = new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build();
    public static final FoodProperties COOKED_BUG_MEAT = new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build();
}
