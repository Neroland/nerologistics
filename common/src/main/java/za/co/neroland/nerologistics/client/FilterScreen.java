package za.co.neroland.nerologistics.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerologistics.menu.FilterMenu;

/**
 * Item-duct filter screen — a procedural dark-hull panel (no texture asset), mirroring the storage
 * terminal screen. The top row is the whitelist filter; drop example items in (they are not consumed).
 */
public class FilterScreen extends AbstractContainerScreen<FilterMenu> {

    private static final int PANEL = 0xFF11161D;
    private static final int EDGE = 0xFF05080D;
    private static final int WELL = 0xFF8B8B8B;
    private static final int WELL_EDGE = 0xFF373737;
    private static final int TITLE = 0xFFD6ECFF;
    private final Button[] faceButtons = new Button[FilterMenu.FACES];
    private static final int SUBTLE = 0xFF8DA0B4;

    public FilterScreen(FilterMenu menu, Inventory playerInventory, Component title) {
        //? if >=26.1 {
        super(menu, playerInventory, title, 224, 222);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = 224;
        this.imageHeight = 222;
        *///?}
        this.titleLabelX = 8;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        for (int face = 0; face < FilterMenu.FACES; face++) {
            int id = face;
            this.faceButtons[face] = addRenderableWidget(Button.builder(this.menu.faceLabel(face), button -> {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
                }
            }).bounds(this.leftPos + FilterMenu.faceX(face), this.topPos + FilterMenu.faceY(face),
                    FilterMenu.FACE_WIDTH, FilterMenu.FACE_HEIGHT).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int face = 0; face < FilterMenu.FACES; face++) {
            this.faceButtons[face].setMessage(this.menu.faceLabel(face));
        }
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
        int w = this.imageWidth;
        int h = this.imageHeight;
        extractor.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        extractor.fill(x, y, x + w, y + h, PANEL);
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive()) continue;
            int sx = x + slot.x;
            int sy = y + slot.y;
            extractor.fill(sx - 1, sy - 1, sx + 17, sy + 17, WELL_EDGE);
            extractor.fill(sx, sy, sx + 16, sy + 16, WELL);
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
        if (this.menu.showsFluids()) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.duct.fluid"), 8, 84, TITLE, false);
        }
        if (this.menu.showsItems()) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.duct.item"),
                    8, this.menu.showsFluids() ? 118 : 86, TITLE, false);
        }
        if (this.menu.showsEnergy()) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.duct.energy", this.menu.energyRate()),
                    8, 89, TITLE, false);
        }
        extractor.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, SUBTLE, false);
    }
}
