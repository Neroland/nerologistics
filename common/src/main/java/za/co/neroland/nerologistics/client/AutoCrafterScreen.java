package za.co.neroland.nerologistics.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerologistics.menu.AutoCrafterMenu;

/** Pattern Crafter screen: the standing pattern, the output buffer, and the Pattern Cards it runs for orders. */
public class AutoCrafterScreen extends PanelScreen<AutoCrafterMenu> {

    /** Slots 0-9 are the ghost pattern (3x3 inputs and the output). */
    private static final int GHOST_SLOTS = 10;

    public AutoCrafterScreen(AutoCrafterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 223, 130);
    }

    @Override
    protected boolean isGhost(int slot) {
        return slot < GHOST_SLOTS;
    }

    @Override
    protected void drawLabels(GuiGraphicsExtractor extractor) {
        extractor.text(this.font, Component.translatable("gui.nerologistics.pattern_cards"), 8, 99, SUBTLE, false);
    }
}
