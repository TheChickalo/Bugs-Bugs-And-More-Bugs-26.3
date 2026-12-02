package net.chickalo.bugsbugsandmorebugs.client.gui;

import net.chickalo.bugsbugsandmorebugs.inventory.ModMenus;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateStorage;
import net.chickalo.bugsbugsandmorebugs.item.SupplyCrateItem;
import net.chickalo.bugsbugsandmorebugs.item.SupplyCrateTooltip;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;

/** Client-only registration for Round 6 menus, screens and tooltips. */
public final class ModScreens {
    private ModScreens() {}

    public static void register() {
        MenuScreens.register(ModMenus.SUPPLY_CRATE, SupplyCrateScreen::new);
        MenuScreens.register(ModMenus.MYRMID_BARTER, MyrmidBarterScreen::new);
        ClientTooltipComponentCallback.EVENT.register(data ->
                data instanceof SupplyCrateTooltip crate ? new ClientSupplyCrateTooltip(crate) : null);
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!(stack.getItem() instanceof SupplyCrateItem)) return;
            int used = SupplyCrateStorage.occupied(SupplyCrateStorage.read(stack));
            lines.add(Component.translatable("tooltip.bugsbugsandmorebugs.supply_crate.slots", used, SupplyCrateStorage.SIZE)
                    .withStyle(ChatFormatting.GRAY));
            if (used == 0) lines.add(Component.translatable("tooltip.bugsbugsandmorebugs.supply_crate.hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        });
    }
}
