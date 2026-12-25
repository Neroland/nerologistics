package za.co.neroland.nerologistics.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerologistics.menu.PatternEncoderMenu;

/** Pattern Encoder screen: lay out a recipe, pick crafting or machine, and write it onto a card. */
public class PatternEncoderScreen extends PanelScreen<PatternEncoderMenu> {

    public PatternEncoderScreen(PatternEncoderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 200, 107);
        button(112, 20, 56, 14, PatternEncoderMenu.BUTTON_MODE, () -> Component.translatable(menu.machineMode()
                ? "gui.nerologistics.pattern_encoder.machine" : "gui.nerologistics.pattern_encoder.crafting"),
                () -> true);
        button(112, 58, 56, 14, PatternEncoderMenu.BUTTON_CLEAR,
                () -> Component.translatable("gui.nerologistics.pattern_encoder.clear"), () -> true);
        button(34, 85, 108, 14, PatternEncoderMenu.BUTTON_WRITE,
                () -> Component.translatable("gui.nerologistics.pattern_encoder.write"),
                () -> menu.slots.get(PatternEncoderMenu.OUTPUT).hasItem()
                        && menu.slots.get(PatternEncoderMenu.CARD_SLOT).hasItem());
    }

    @Override
    protected boolean isGhost(int slot) {
        return slot < PatternEncoderMenu.GHOSTS;
    }

    /** The arrow from the grid to the result. */
    @Override
    protected void drawPanel(GuiGraphicsExtractor extractor, int x, int y) {
        extractor.fill(x + 66, y + 45, x + 78, y + 47, BUTTON_EDGE);
        for (int i = 0; i < 4; i++) {
            extractor.fill(x + 78 + i, y + 42 + i, x + 79 + i, y + 50 - i, BUTTON_EDGE);
        }
    }
}
