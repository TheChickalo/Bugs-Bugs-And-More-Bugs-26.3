package net.chickalo.bugsbugsandmorebugs.inventory;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    private ModMenus() {}

    public static final MenuType<SupplyCrateMenu> SUPPLY_CRATE = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "supply_crate"),
            new MenuType<>(SupplyCrateMenu::new, FeatureFlags.VANILLA_SET));

    public static final MenuType<MyrmidBarterMenu> MYRMID_BARTER = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "myrmid_barter"),
            new MenuType<>(MyrmidBarterMenu::new, FeatureFlags.VANILLA_SET));

    public static void register() {
        BugsBugsAndMoreBugs.LOGGER.info("Registering menus for " + BugsBugsAndMoreBugs.MOD_ID);
    }
}
