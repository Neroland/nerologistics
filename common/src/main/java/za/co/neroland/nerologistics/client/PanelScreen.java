package za.co.neroland.nerologistics.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * The drawn dark-hull panel the crafting screens share: no texture asset, a well behind every slot (tinted
 * where the slot only shows a pattern) and flat buttons that send a menu button to the server.
 */
abstract class PanelScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    protected static final int PANEL = 0xFF11161D;
    protected static final int EDGE = 0xFF05080D;
    protected static final int WELL = 0xFF8B8B8B;
    protected static final int WELL_EDGE = 0xFF373737;
    protected static final int GHOST = 0xFF2A3340;
    protected static final int GHOST_EDGE = 0xFF18202A;
    protected static final int TITLE = 0xFFD6ECFF;
    protected static final int SUBTLE = 0xFF8DA0B4;
    protected static final int WARN = 0xFFE0A64B;
    protected static final int BUTTON = 0xFF223041;
    protected static final int BUTTON_HOVER = 0xFF2E4259;
    protected static final int BUTTON_EDGE = 0xFF3A506B;

    /** A flat button at panel coordinates; {@code id} is the menu button it presses. */
    private record PanelButton(int x, int y, int width, int height, int id, Supplier<Component> label,
            BooleanSupplier active) {
        boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private final List<PanelButton> buttons = new ArrayList<>();

    protected PanelScreen(T menu, Inventory playerInventory, Component title, int width, int height,
            int inventoryLabelY) {
        //? if >=26.1 {
        super(menu, playerInventory, title, width, height);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        *///?}
        this.titleLabelX = 8;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = inventoryLabelY;
    }

    protected final void button(int x, int y, int width, int height, int id, Supplier<Component> label,
            BooleanSupplier active) {
        this.buttons.add(new PanelButton(x, y, width, height, id, label, active));
    }

    /** Whether the slot at this menu index only shows a pattern. */
    protected boolean isGhost(int slot) {
        return false;
    }

    /** Draws under the slots, in screen coordinates. */
    protected void drawPanel(GuiGraphicsExtractor extractor, int x, int y) {
    }

    /** Draws the labels below the title, in panel coordinates. */
    protected void drawLabels(GuiGraphicsExtractor extractor) {
    }

    /** {@code text} cut to {@code width} pixels, with dots when something is missing. */
    protected final String fit(Component text, int width) {
        String full = text.getString();
        return this.font.width(full) <= width ? full
                : this.font.plainSubstrByWidth(full, width - this.font.width("...")) + "...";
    }

    //? if <26.1 {
    /*// Before 26.1 the panel is the container background (renderBg); render() then draws the slots, labels
    // and tooltip on top, which 26.x does inside extractContents.
    @Override
    protected void renderBg(GuiGraphicsExtractor extractor, float partialTick, int mouseX, int mouseY) {
        extractContents(extractor, mouseX, mouseY, partialTick);
    }

    @Override
    public void render(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        super.render(extractor, mouseX, mouseY, partialTick);
        this.renderTooltip(extractor, mouseX, mouseY);
    }

    *///?}
    //? if >=26.4 {
    @Override
    public void extractContents(GuiGraphicsExtractor extractor) {
        extractContents(extractor, extractor.mouseX(), extractor.mouseY(), extractor.partialTicks());
    }

    //?}
    //? if >=26.1 <26.4 {
    /*@Override
    *///?}
    public void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        int x = this.leftPos;
        int y = this.topPos;
        extractor.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, EDGE);
        extractor.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL);
        drawPanel(extractor, x, y);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x;
            int sy = y + slot.y;
            boolean ghost = isGhost(i);
            extractor.fill(sx - 1, sy - 1, sx + 17, sy + 17, ghost ? GHOST_EDGE : WELL_EDGE);
            extractor.fill(sx, sy, sx + 16, sy + 16, ghost ? GHOST : WELL);
        }
        for (PanelButton button : this.buttons) {
            boolean active = button.active().getAsBoolean();
            int bx = x + button.x();
            int by = y + button.y();
            extractor.fill(bx, by, bx + button.width(), by + button.height(), active ? BUTTON_EDGE : GHOST_EDGE);
            extractor.fill(bx + 1, by + 1, bx + button.width() - 1, by + button.height() - 1,
                    active && button.contains(mouseX - x, mouseY - y) ? BUTTON_HOVER : active ? BUTTON : PANEL);
            String label = fit(button.label().get(), button.width() - 4);
            extractor.text(this.font, label, bx + (button.width() - this.font.width(label)) / 2,
                    by + (button.height() - 8) / 2, active ? TITLE : SUBTLE, false);
        }
        //? if >=26.4 {
        super.extractContents(extractor);
        //?} else if >=26.1 {
        /*super.extractContents(extractor, mouseX, mouseY, partialTick);
        *///?}
    }

    //? if >=26.4 {
    @Override
    protected void extractLabels(GuiGraphicsExtractor extractor) {
        extractLabels(extractor, extractor.mouseX(), extractor.mouseY());
    }

    //?}
    //? if <26.4 {
    /*@Override
    *///?}
    protected void extractLabels(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        extractor.text(this.font, this.title, this.titleLabelX, this.titleLabelY, TITLE, false);
        extractor.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, SUBTLE, false);
        drawLabels(extractor);
    }

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return press(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return press(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }
    *///?}

    private boolean press(double mouseX, double mouseY, int mouseButton) {
        if (mouseButton != InputConstants.MOUSE_BUTTON_LEFT || this.minecraft == null
                || this.minecraft.gameMode == null) {
            return false;
        }
        for (PanelButton button : this.buttons) {
            if (button.contains(mouseX - this.leftPos, mouseY - this.topPos) && button.active().getAsBoolean()) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button.id());
                return true;
            }
        }
        return false;
    }
}
