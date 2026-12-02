package net.chickalo.bugsbugsandmorebugs.client.gui;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import static net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.*;

/**
 * Vertical barter layout: the Myrmid's offer on top, the player's below, exchange arrows between them. The arrow
 * pointing away from whoever proposes is lit in the colour of the current answer. The client only displays and
 * sends button presses; every decision is made on the server.
 */
public class MyrmidBarterScreen extends AbstractContainerScreen<MyrmidBarterMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/gui/container/myrmid_barter.png");
    private static final int ARROW_IDLE = 0, ARROW_GOOD = 1, ARROW_UNSURE = 2, ARROW_BAD = 3, ARROW_DIM = 4;
    private static final int LABEL = 0x404040, AMBER = 0xFFC7862B, BAR_BACK = 0xFF555555;
    private Button action, another, mode;

    public MyrmidBarterScreen(MyrmidBarterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 208);
        this.inventoryLabelY = 115;
    }

    @Override protected void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        action = addRenderableWidget(Button.builder(Component.translatable("gui.bugsbugsandmorebugs.barter.evaluate"),
                b -> press(primaryButton())).bounds(leftPos + 38, topPos + 93, 100, 16).build());
        another = addRenderableWidget(Button.builder(Component.literal("↻"), b -> press(BUTTON_ANOTHER))
                .bounds(leftPos + 102, topPos + 28, 16, 16)
                .tooltip(Tooltip.create(Component.translatable("gui.bugsbugsandmorebugs.barter.another"))).build());
        mode = addRenderableWidget(Button.builder(Component.literal("⇅"), b -> press(BUTTON_MODE))
                .bounds(leftPos + 58, topPos + 46, 16, 16)
                .tooltip(Tooltip.create(Component.translatable("gui.bugsbugsandmorebugs.barter.mode"))).build());
        refreshWidgets();
    }

    private int primaryButton() { return acceptable(menu.state()) ? BUTTON_ACCEPT : BUTTON_EVALUATE; }
    private void press(int button) {
        if (this.minecraft != null && this.minecraft.gameMode != null)
            this.minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override protected void containerTick() {
        super.containerTick();
        refreshWidgets();
    }
    private void refreshWidgets() {
        if (action == null) return;
        int state = menu.state();
        boolean exhausted = state == STATE_EXHAUSTED;
        action.setMessage(Component.translatable(acceptable(state)
                ? "gui.bugsbugsandmorebugs.barter.accept" : "gui.bugsbugsandmorebugs.barter.evaluate"));
        action.active = !exhausted;
        another.visible = menu.mode() == MODE_MYRMID;
        another.active = !exhausted;
        mode.active = !exhausted;
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        // Exchange arrows: down = the Myrmid's goods coming to you, up = yours going to it.
        int state = menu.state();
        boolean myrmidProposes = menu.mode() == MODE_MYRMID;
        boolean hasOffer = menu.getSlot(OFFER_SLOT).hasItem();
        int answer = arrowColour(state);
        int down = myrmidProposes ? (hasOffer ? answer : ARROW_DIM) : (hasOffer ? answer : ARROW_DIM);
        int up = myrmidProposes ? (menu.getSlot(PAYMENT_SLOT).hasItem() ? answer : ARROW_DIM)
                : (menu.getSlot(PAYMENT_SLOT).hasItem() ? ARROW_IDLE : ARROW_DIM);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 80, y + 48, 176 + down * 8, 0, 7, 13, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 89, y + 48, 176 + up * 8, 16, 7, 13, 256, 256);
        // Patience: a thin amber bar, no numbers.
        int fill = Math.round(30 * menu.patiencePercent() / 100.0F);
        graphics.fill(x + 20, y + 54, x + 52, y + 57, BAR_BACK);
        if (fill > 0) graphics.fill(x + 21, y + 55, x + 21 + fill, y + 56, AMBER);
    }

    private static int arrowColour(int state) {
        return switch (state) {
            case STATE_ENTHUSIASTIC, STATE_ACCEPTED, STATE_FAVORITE, STATE_PROPOSED, STATE_COMPLETED -> ARROW_GOOD;
            case STATE_HESITANT, STATE_NEED_PAYMENT, STATE_NO_ROOM -> ARROW_UNSURE;
            case STATE_UNFAVORABLE, STATE_INSULTED, STATE_DISLIKED, STATE_EXHAUSTED, STATE_NO_OFFER,
                 STATE_UNTRADEABLE, STATE_NOTHING_TO_OFFER -> ARROW_BAD;
            default -> ARROW_IDLE;
        };
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        Component theirs = Component.translatable("gui.bugsbugsandmorebugs.barter.their_offer");
        Component yours = Component.translatable("gui.bugsbugsandmorebugs.barter.your_offer");
        graphics.text(this.font, theirs, (imageWidth - font.width(theirs)) / 2, 17, LABEL, false);
        graphics.text(this.font, yours, (imageWidth - font.width(yours)) / 2, 83, LABEL, false);
        Component status = Component.translatable("gui.bugsbugsandmorebugs.barter.state." + menu.state());
        graphics.text(this.font, status, 100, 51, LABEL, false);
    }
}
