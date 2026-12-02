package net.chickalo.bugsbugsandmorebugs.client.gui;

import net.chickalo.bugsbugsandmorebugs.item.SupplyCrateTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

/** A compact, vanilla-styled row of nine slots showing a crate's actual items and counts. */
public final class ClientSupplyCrateTooltip implements ClientTooltipComponent {
    private static final int SLOT = 18, COLUMNS = 9;
    // Vanilla slot colours: dark top/left edge, light bottom/right edge, mid-grey well.
    private static final int EDGE_DARK = 0xFF373737, EDGE_LIGHT = 0xFFFFFFFF, WELL = 0xFF8B8B8B, AMBER = 0xFFC7862B;
    private final SupplyCrateTooltip tooltip;

    public ClientSupplyCrateTooltip(SupplyCrateTooltip tooltip) { this.tooltip = tooltip; }

    @Override public int getHeight(Font font) { return SLOT + 4; }
    @Override public int getWidth(Font font) { return COLUMNS * SLOT + 2; }

    @Override public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        // A thin amber rule under the row: the only Myrmid accent.
        graphics.fill(x + 1, y + SLOT + 1, x + COLUMNS * SLOT + 1, y + SLOT + 2, AMBER);
        for (int i = 0; i < COLUMNS; i++) {
            int sx = x + 1 + i * SLOT, sy = y;
            graphics.fill(sx, sy, sx + SLOT, sy + SLOT, EDGE_DARK);
            graphics.fill(sx + 1, sy + 1, sx + SLOT, sy + SLOT, EDGE_LIGHT);
            graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, WELL);
            ItemStack stack = i < tooltip.items().size() ? tooltip.items().get(i) : ItemStack.EMPTY;
            if (stack.isEmpty()) continue;
            graphics.item(stack, sx + 1, sy + 1);
            graphics.itemDecorations(font, stack, sx + 1, sy + 1);
        }
    }
}
