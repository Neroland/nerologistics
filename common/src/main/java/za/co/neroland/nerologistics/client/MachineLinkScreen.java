package za.co.neroland.nerologistics.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerologistics.conduit.MachineLinkBlockEntity;
import za.co.neroland.nerologistics.menu.MachineLinkMenu;

/** Machine Link screen: which machine the clamp holds, whether it is ready, and its Pattern Cards. */
public class MachineLinkScreen extends PanelScreen<MachineLinkMenu> {

    private static final int READY = 0xFF6FD08C;

    public MachineLinkScreen(MachineLinkMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 172, 79);
    }

    @Override
    protected void drawLabels(GuiGraphicsExtractor extractor) {
        MachineLinkBlockEntity.Status status = this.menu.status();
        int width = this.imageWidth - 16;
        if (status != MachineLinkBlockEntity.Status.NO_MACHINE) {
            extractor.text(this.font, fit(this.menu.machine().getName(), width), 8, 19, TITLE, false);
        }
        extractor.text(this.font, fit(Component.translatable("gui.nerologistics.machine_link."
                        + status.name().toLowerCase(java.util.Locale.ROOT)), width), 8, 30,
                status == MachineLinkBlockEntity.Status.READY ? READY : WARN, false);
        extractor.text(this.font, Component.translatable("gui.nerologistics.pattern_cards"), 8, 43, SUBTLE, false);
    }
}
