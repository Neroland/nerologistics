package za.co.neroland.nerologistics.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.nerologistics.menu.StorageTerminalMenu;
import za.co.neroland.nerologistics.network.ClientStorageTerminal;
import za.co.neroland.nerologistics.network.NeroLogisticsNetwork;
import za.co.neroland.nerologistics.network.StorageTerminalActionPayload;
import za.co.neroland.nerologistics.network.StorageTerminalContentsPayload;

/**
 * Storage Terminal screen — the AE2-<i>similar</i> browser on the shared procedural dark-hull
 * panel. A 9×4 scrollable grid shows the payload-synced network contents with abbreviated counts
 * (exact count in the tooltip); the search box filters by item name or mod id and the sort button
 * cycles count↓ / name / mod — all client-side over the last synced list, no round-trips. Grid
 * clicks send {@link StorageTerminalActionPayload} intents referencing lines by exact prototype
 * (see the payload's trust model); the Fluids tab lists mB totals and supports bucket fill/drain
 * from the cursor. The mailbox ({@link ClientStorageTerminal}) is polled each container tick.
 */
public class StorageTerminalScreen extends AbstractContainerScreen<StorageTerminalMenu> {

    private static final int PANEL = 0xFF11161D;
    private static final int EDGE = 0xFF05080D;
    private static final int WELL = 0xFF8B8B8B;
    private static final int WELL_EDGE = 0xFF373737;
    private static final int GRID = 0xFF1B2634;
    private static final int GRID_EDGE = 0xFF18202A;
    private static final int GRID_HOVER = 0x66FFFFFF;
    private static final int TITLE = 0xFFD6ECFF;
    private static final int SUBTLE = 0xFF8DA0B4;
    private static final int WARN = 0xFFE0A64B;
    private static final int BUTTON_BG = 0xFF223041;
    private static final int BUTTON_EDGE = 0xFF3A506B;
    private static final int BUTTON_TEXT = 0xFFD6ECFF;
    private static final int SCROLL_TRACK = 0xFF0B1017;
    private static final int SCROLL_THUMB = 0xFF3A506B;

    private static final int W = 194;
    /** Hotbar wells plus the same 6-pixel bottom margin as before. */
    private static final int H = StorageTerminalMenu.HOTBAR_Y + 24;
    /** Counts are drawn at this size, and smaller still when that does not fit a cell. */
    private static final float COUNT_SCALE = 0.75F;
    private static final int COLS = StorageTerminalMenu.GRID_COLS;
    private static final int ROWS = StorageTerminalMenu.GRID_ROWS;
    private static final int GRID_X = StorageTerminalMenu.GRID_X;
    private static final int GRID_Y = StorageTerminalMenu.GRID_Y;
    /** Scrollbar geometry, right of the grid. */
    private static final int SCROLL_X = GRID_X + COLS * 18 + 4;
    private static final int SCROLL_W = 6;
    /** Sort/tab button strip below the grid. */
    private static final int BUTTON_Y = GRID_Y + ROWS * 18 + 4;
    private static final int BUTTON_H = 12;
    private static final int SORT_X = GRID_X;
    private static final int SORT_W = 70;
    private static final int TAB_X = GRID_X + 74;
    private static final int TAB_W = 44;
    private static final int CRAFT_X = GRID_X + 122;
    private static final int CRAFT_W = 40;
    /** The two buttons of the strip while the Craft tab is open. */
    private static final int WIDE_W = 60;
    private static final int RIGHT_X = GRID_X + COLS * 18 - WIDE_W;
    /** The player "Inventory" label sits under the button strip, never on it. */
    static final int INVENTORY_LABEL_Y = BUTTON_Y + BUTTON_H + 4;

    private enum SortMode {
        COUNT("gui.nerologistics.storage_terminal.sort.count"),
        NAME("gui.nerologistics.storage_terminal.sort.name"),
        MOD("gui.nerologistics.storage_terminal.sort.mod");

        final String key;

        SortMode(String key) {
            this.key = key;
        }
    }

    private CraftPane craft;
    private EditBox searchBox;
    private String searchText = "";
    private SortMode sortMode = SortMode.COUNT;
    private boolean fluidTab;
    private int scrollRow;
    private int lastAppliedRevision = -1;

    /** The filtered+sorted view the grid renders (rebuilt on sync/search/sort changes). */
    private final List<StorageTerminalContentsPayload.ItemLine> itemView = new ArrayList<>();
    private final List<StorageTerminalContentsPayload.FluidLine> fluidView = new ArrayList<>();

    public StorageTerminalScreen(StorageTerminalMenu menu, Inventory playerInventory, Component title) {
        //? if >=26.1 {
        super(menu, playerInventory, title, W, H);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        *///?}
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = StorageTerminalMenu.INV_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
    }

    /** The search box's width; a bordered box draws its text 4 px in from each side. */
    private static final int SEARCH_W = 90;

    /**
     * Fits the search hint inside the box: returned as is when it fits, otherwise cut to the widest
     * prefix that fits with an ellipsis, so a long translation never spills past the box or the panel.
     */
    private Component fitHint(Component hint) {
        int max = SEARCH_W - 8;
        String text = hint.getString();
        if (this.font.width(text) <= max) {
            return hint;
        }
        String ellipsis = "\u2026";
        int end = text.length();
        while (end > 0 && this.font.width(text.substring(0, end).stripTrailing() + ellipsis) > max) {
            end--;
        }
        return Component.literal(text.substring(0, end).stripTrailing() + ellipsis);
    }

    @Override
    protected void init() {
        super.init();
        if (this.craft == null) {
            this.craft = new CraftPane(this.menu.containerId, this.font);
        }
        this.searchBox = new EditBox(this.font, this.leftPos + 96, this.topPos + 4, SEARCH_W, 12,
                Component.translatable("gui.nerologistics.storage_terminal.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setBordered(true);
        this.searchBox.setHint(fitHint(Component.translatable("gui.nerologistics.storage_terminal.search_hint")));
        this.searchBox.setTooltip(Tooltip.create(
                Component.translatable("gui.nerologistics.storage_terminal.search_help")));
        this.searchBox.setValue(this.searchText);
        this.searchBox.setResponder(text -> {
            this.searchText = text;
            rebuildView();
        });
        this.addRenderableWidget(this.searchBox);
        rebuildView();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        StorageTerminalContentsPayload payload = ClientStorageTerminal.poll(this.menu.containerId);
        if (payload != null) {
            this.menu.applyContents(payload);
        }
        if (this.craft.poll() || this.lastAppliedRevision != viewRevision()) {
            rebuildView();
        }
        if (this.fluidTab && !this.menu.hasFluidNetwork()) {
            this.fluidTab = false;
            rebuildView();
        }
    }

    /** Cheap change detector: list identity moves with each applied payload. */
    private int viewRevision() {
        return System.identityHashCode(this.menu.clientItems())
                ^ System.identityHashCode(this.menu.clientFluids());
    }

    // --- View building (pure client) ----------------------------------------

    private void rebuildView() {
        this.lastAppliedRevision = viewRevision();
        String query = this.searchText.trim().toLowerCase(Locale.ROOT);
        this.craft.filter(stack -> matches(query, stack));
        this.itemView.clear();
        for (StorageTerminalContentsPayload.ItemLine line : this.menu.clientItems()) {
            if (matches(query, line.prototype())) {
                this.itemView.add(line);
            }
        }
        switch (this.sortMode) {
            case COUNT -> this.itemView.sort(
                    Comparator.comparingLong(StorageTerminalContentsPayload.ItemLine::count).reversed()
                            .thenComparing(line -> line.prototype().getHoverName().getString(),
                                    String.CASE_INSENSITIVE_ORDER));
            case NAME -> this.itemView.sort(
                    Comparator.comparing((StorageTerminalContentsPayload.ItemLine line) ->
                            line.prototype().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER));
            case MOD -> this.itemView.sort(
                    Comparator.comparing((StorageTerminalContentsPayload.ItemLine line) -> modId(line))
                            .thenComparing(line -> line.prototype().getHoverName().getString(),
                                    String.CASE_INSENSITIVE_ORDER));
        }
        this.fluidView.clear();
        for (StorageTerminalContentsPayload.FluidLine line : this.menu.clientFluids()) {
            if (query.isEmpty() || line.fluidId().toString().toLowerCase(Locale.ROOT).contains(query)) {
                this.fluidView.add(line);
            }
        }
        this.fluidView.sort(Comparator
                .comparingLong(StorageTerminalContentsPayload.FluidLine::amount).reversed()
                .thenComparing(line -> line.fluidId().toString()));
        int maxRow = Math.max(0, (activeSize() + COLS - 1) / COLS - ROWS);
        this.scrollRow = Math.min(this.scrollRow, maxRow);
    }

    private static boolean matches(String query, ItemStack stack) {
        if (query.isEmpty()) {
            return true;
        }
        if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        return modId(stack).contains(query);
    }

    private static String modId(StorageTerminalContentsPayload.ItemLine line) {
        return modId(line.prototype());
    }

    private static String modId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
    }

    private int activeSize() {
        return this.fluidTab ? this.fluidView.size() : this.itemView.size();
    }

    /** 1234 → "1234"; larger counts abbreviate to 1.2k / 34k / 1.2M / 3.4G (tooltip stays exact). */
    static String abbreviate(long count) {
        if (count < 10_000L) {
            return Long.toString(count);
        }
        double value = count;
        String[] units = {"k", "M", "G", "T"};
        int unit = -1;
        while (value >= 1_000D && unit < units.length - 1) {
            value /= 1_000D;
            unit++;
        }
        return value < 10D
                ? String.format(Locale.ROOT, "%.1f%s", value, units[unit])
                : String.format(Locale.ROOT, "%.0f%s", value, units[unit]);
    }

    // --- Rendering -----------------------------------------------------------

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
        extractor.fill(x - 1, y - 1, x + W + 1, y + H + 1, EDGE);
        extractor.fill(x, y, x + W, y + H, PANEL);
        // Player slots (procedural wells, like every other NeroLogistics screen).
        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x;
            int sy = y + slot.y;
            extractor.fill(sx - 1, sy - 1, sx + 17, sy + 17, WELL_EDGE);
            extractor.fill(sx, sy, sx + 16, sy + 16, WELL);
        }
        if (craftOpen()) {
            List<Component> tooltip = this.craft.draw(extractor, x + GRID_X, y + GRID_Y, mouseX, mouseY);
            if (!tooltip.isEmpty()) {
                extractor.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
            }
        } else {
            extractGrid(extractor, x, y);
            extractGridEntries(extractor, mouseX, mouseY);
        }
        extractScrollbar(extractor);
        extractButtons(extractor);
        //? if >=26.4 {
        super.extractContents(extractor);
        //?} else if >=26.1 {
        /*super.extractContents(extractor, mouseX, mouseY, partialTick);
        *///?}
    }

    private boolean craftOpen() {
        return this.craft != null && this.craft.view() != CraftPane.View.CLOSED;
    }

    private static void extractGrid(GuiGraphicsExtractor extractor, int x, int y) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int gx = x + GRID_X + col * 18;
                int gy = y + GRID_Y + row * 18;
                extractor.fill(gx - 1, gy - 1, gx + 17, gy + 17, GRID_EDGE);
                extractor.fill(gx, gy, gx + 16, gy + 16, GRID);
            }
        }
    }

    private void extractGridEntries(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        int hovered = gridIndexAt(mouseX, mouseY);
        for (int cell = 0; cell < ROWS * COLS; cell++) {
            int index = this.scrollRow * COLS + cell;
            if (index >= activeSize()) {
                break;
            }
            int gx = this.leftPos + GRID_X + (cell % COLS) * 18;
            int gy = this.topPos + GRID_Y + (cell / COLS) * 18;
            if (this.fluidTab) {
                StorageTerminalContentsPayload.FluidLine line = this.fluidView.get(index);
                ItemStack icon = fluidIcon(line.fluidId());
                extractor.item(icon, gx, gy);
                extractCount(extractor, icon, gx, gy, abbreviate(line.amount() / 1000L) + "B");
            } else {
                StorageTerminalContentsPayload.ItemLine line = this.itemView.get(index);
                extractor.item(line.prototype(), gx, gy);
                extractCount(extractor, line.prototype(), gx, gy, abbreviate(line.count()));
            }
            if (index == hovered) {
                extractor.fill(gx, gy, gx + 16, gy + 16, GRID_HOVER);
            }
        }
        if (hovered >= 0 && hovered < activeSize()) {
            extractTooltipFor(extractor, hovered, mouseX, mouseY);
        }
    }

    /** The count in a cell's corner, small enough that every count stays inside its own cell. */
    private void extractCount(GuiGraphicsExtractor extractor, ItemStack icon, int gx, int gy, String count) {
        extractor.itemDecorations(this.font, icon, gx, gy, "");
        int width = this.font.width(count);
        float scale = Math.min(COUNT_SCALE, 16.0F / width);
        //? if >=1.21.6 {
        extractor.pose().pushMatrix();
        extractor.pose().translate(gx + 17.0F - width * scale, gy + 17.0F - 8.0F * scale);
        extractor.pose().scale(scale, scale);
        extractor.text(this.font, count, 0, 0, 0xFFFFFFFF);
        extractor.pose().popMatrix();
        //?} else {
        /*extractor.pose().pushPose();
        extractor.pose().translate(gx + 17.0F - width * scale, gy + 17.0F - 8.0F * scale, 200.0F);
        extractor.pose().scale(scale, scale, 1.0F);
        extractor.text(this.font, count, 0, 0, 0xFFFFFFFF);
        extractor.pose().popPose();
        *///?}
    }

    private void extractTooltipFor(GuiGraphicsExtractor extractor, int index, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        if (this.fluidTab) {
            StorageTerminalContentsPayload.FluidLine line = this.fluidView.get(index);
            ItemStack icon = fluidIcon(line.fluidId());
            lines.add(icon.is(Items.BARRIER)
                    ? Component.literal(line.fluidId().toString())
                    : icon.getHoverName());
            lines.add(Component.translatable("gui.nerologistics.storage_terminal.tooltip.mb",
                    String.format(Locale.ROOT, "%,d", line.amount())).withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal(line.fluidId().toString()).withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable("gui.nerologistics.storage_terminal.tooltip.fluid_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            StorageTerminalContentsPayload.ItemLine line = this.itemView.get(index);
            if (this.minecraft != null) {
                lines.addAll(Screen.getTooltipFromItem(this.minecraft, line.prototype()));
            }
            lines.add(Component.translatable("gui.nerologistics.storage_terminal.tooltip.count",
                    String.format(Locale.ROOT, "%,d", line.count())).withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal(modId(line)).withStyle(ChatFormatting.BLUE));
        }
        extractor.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    /** A renderable stand-in for a fluid: its bucket, or a barrier when it has no bucket item. */
    private static ItemStack fluidIcon(Identifier fluidId) {
        Fluid fluid = BuiltInRegistries.FLUID.getValue(fluidId);
        if (fluid == null || fluid == Fluids.EMPTY) {
            return new ItemStack(Items.BARRIER);
        }
        //? if >=26.4 {
        ItemStack bucket = new ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(fluid.getBucket()));
        //?} else {
        /*ItemStack bucket = new ItemStack(fluid.getBucket());
        *///?}
        return bucket.isEmpty() ? new ItemStack(Items.BARRIER) : bucket;
    }

    private void extractScrollbar(GuiGraphicsExtractor extractor) {
        int x = this.leftPos + SCROLL_X;
        int top = this.topPos + GRID_Y;
        int height = ROWS * 18;
        extractor.fill(x, top, x + SCROLL_W, top + height, SCROLL_TRACK);
        int totalRows = Math.max(1, craftOpen() ? this.craft.rows() : (activeSize() + COLS - 1) / COLS);
        int visible = craftOpen() ? this.craft.visibleRows() : ROWS;
        int thumbH = Math.max(8, Math.min(height, height * visible / totalRows));
        int maxRow = Math.max(0, totalRows - visible);
        int thumbY = maxRow == 0 ? top
                : top + (height - thumbH) * (craftOpen() ? this.craft.scroll() : this.scrollRow) / maxRow;
        extractor.fill(x + 1, thumbY, x + SCROLL_W - 1, thumbY + thumbH, SCROLL_THUMB);
    }

    private void extractButtons(GuiGraphicsExtractor extractor) {
        if (craftOpen()) {
            drawButton(extractor, SORT_X, WIDE_W, Component.translatable(
                    this.craft.view() == CraftPane.View.ITEMS ? "gui.nerologistics.craft.storage"
                            : "gui.nerologistics.craft.back"), true);
            if (this.craft.view() == CraftPane.View.ITEMS) {
                drawButton(extractor, RIGHT_X, WIDE_W,
                        Component.translatable("gui.nerologistics.craft.jobs", this.craft.jobCount()), true);
            } else if (this.craft.view() == CraftPane.View.ORDER) {
                drawButton(extractor, RIGHT_X, WIDE_W, Component.translatable("gui.nerologistics.craft.start"),
                        this.craft.canStart());
            }
            return;
        }
        drawButton(extractor, SORT_X, SORT_W,
                Component.translatable(this.sortMode.key), !this.fluidTab);
        if (this.menu.hasFluidNetwork()) {
            drawButton(extractor, TAB_X, TAB_W, Component.translatable(this.fluidTab
                    ? "gui.nerologistics.storage_terminal.tab.fluids"
                    : "gui.nerologistics.storage_terminal.tab.items"), true);
        }
        drawButton(extractor, CRAFT_X, CRAFT_W, Component.translatable("gui.nerologistics.craft"), true);
    }

    private void drawButton(GuiGraphicsExtractor extractor, int bx, int bw, Component label, boolean lit) {
        int x = this.leftPos + bx;
        int y = this.topPos + BUTTON_Y;
        extractor.fill(x - 1, y - 1, x + bw + 1, y + BUTTON_H + 1, BUTTON_EDGE);
        extractor.fill(x, y, x + bw, y + BUTTON_H, BUTTON_BG);
        int tw = this.font.width(label);
        extractor.text(this.font, label, x + (bw - tw) / 2, y + 2, lit ? BUTTON_TEXT : SUBTLE, false);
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
        int status = this.menu.status();
        if (status != StorageTerminalMenu.STATUS_OK) {
            extractor.text(this.font, Component.translatable(
                    status == StorageTerminalMenu.STATUS_DISABLED
                            ? "gui.nerologistics.storage_terminal.disabled"
                            : "gui.nerologistics.storage_terminal.no_network"),
                    GRID_X, GRID_Y + 2, WARN, false);
        } else if (activeSize() == 0 && !craftOpen()) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.storage_terminal.empty"),
                    GRID_X, GRID_Y + 2, SUBTLE, false);
        }
        extractor.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                SUBTLE, false);
    }

    // --- Input ---------------------------------------------------------------

    /** The view index under the mouse, or -1 (screen coordinates). */
    private int gridIndexAt(double mouseX, double mouseY) {
        int gx = (int) (mouseX - this.leftPos - GRID_X);
        int gy = (int) (mouseY - this.topPos - GRID_Y);
        if (gx < 0 || gy < 0 || gx >= COLS * 18 || gy >= ROWS * 18) {
            return -1;
        }
        int col = gx / 18;
        int row = gy / 18;
        return (this.scrollRow + row) * COLS + col;
    }

    private boolean inGrid(double mouseX, double mouseY) {
        return mouseX >= this.leftPos + GRID_X && mouseX < this.leftPos + GRID_X + COLS * 18
                && mouseY >= this.topPos + GRID_Y && mouseY < this.topPos + GRID_Y + ROWS * 18;
    }

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        MouseButtonEvent event = new MouseButtonEvent(mouseX, mouseY, button);
    *///?}
        double mx = event.x();
        double my = event.y();
        // Search box: right-click clears it; a click anywhere else stops typing, so the inventory
        // key and the grid behave normally again (the box otherwise keeps focus and swallows keys).
        if (this.searchBox != null) {
            boolean overSearch = this.searchBox.isMouseOver(mx, my);
            if (overSearch && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                this.searchBox.setValue("");
                this.setFocused(this.searchBox);
                this.searchBox.setFocused(true);
                return true;
            }
            if (!overSearch && this.searchBox.isFocused()) {
                stopSearching();
            }
        }
        if (craftOpen()) {
            if (hitButton(mx, my, SORT_X, WIDE_W)) {
                this.craft.back();
                return true;
            }
            if (hitButton(mx, my, RIGHT_X, WIDE_W)) {
                if (this.craft.view() == CraftPane.View.ITEMS) {
                    this.craft.show(CraftPane.View.JOBS);
                } else {
                    this.craft.start();
                }
                return true;
            }
            if (inGrid(mx, my)) {
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    this.craft.click(mx - this.leftPos - GRID_X, my - this.topPos - GRID_Y);
                }
                return true;
            }
        } else if (hitButton(mx, my, CRAFT_X, CRAFT_W)) {
            this.craft.show(CraftPane.View.ITEMS);
            return true;
        }
        // Sort button.
        if (!craftOpen() && hitButton(mx, my, SORT_X, SORT_W)) {
            this.sortMode = SortMode.values()[(this.sortMode.ordinal() + 1) % SortMode.values().length];
            rebuildView();
            return true;
        }
        // Items/Fluids tab.
        if (!craftOpen() && this.menu.hasFluidNetwork() && hitButton(mx, my, TAB_X, TAB_W)) {
            this.fluidTab = !this.fluidTab;
            this.scrollRow = 0;
            rebuildView();
            return true;
        }
        if (inGrid(mx, my) && this.menu.status() == StorageTerminalMenu.STATUS_OK) {
            handleGridClick(event, gridIndexAt(mx, my));
            return true;
        }
        //? if >=1.21.9 {
        return super.mouseClicked(event, doubleClick);
        //?} else {
        /*return super.mouseClicked(mouseX, mouseY, button);
        *///?}
    }

    private boolean hitButton(double mx, double my, int bx, int bw) {
        int x = this.leftPos + bx;
        int y = this.topPos + BUTTON_Y;
        return mx >= x && mx < x + bw && my >= y && my < y + BUTTON_H;
    }

    private void handleGridClick(MouseButtonEvent event, int index) {
        boolean rightClick = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        ItemStack carried = this.menu.getCarried();
        if (this.fluidTab) {
            if (carried.is(Items.BUCKET) && index >= 0 && index < this.fluidView.size()) {
                send(StorageTerminalActionPayload.Action.FILL_BUCKET, ItemStack.EMPTY,
                        this.fluidView.get(index).fluidId());
            //? if >=1.21.9 {
            } else if (carried.getItem() instanceof BucketItem bucket
                    && bucket.getContent() != Fluids.EMPTY) {
            //?} else {
            /*// Before 1.21.9 a bucket's fluid is private; any bucket but the empty one carries a fluid.
            } else if (carried.getItem() instanceof BucketItem bucket && bucket != Items.BUCKET) {
            *///?}
                send(StorageTerminalActionPayload.Action.DRAIN_BUCKET, ItemStack.EMPTY, null);
            }
            return;
        }
        if (!carried.isEmpty()) {
            send(rightClick ? StorageTerminalActionPayload.Action.INSERT_CARRIED_ONE
                    : StorageTerminalActionPayload.Action.INSERT_CARRIED, ItemStack.EMPTY, null);
            return;
        }
        if (index < 0 || index >= this.itemView.size()) {
            return;
        }
        ItemStack prototype = this.itemView.get(index).prototype();
        StorageTerminalActionPayload.Action action;
        if (rightClick) {
            action = StorageTerminalActionPayload.Action.EXTRACT_HALF;
        } else if (event.hasShiftDown()) {
            action = StorageTerminalActionPayload.Action.EXTRACT_TO_INVENTORY;
        } else {
            action = StorageTerminalActionPayload.Action.EXTRACT_STACK;
        }
        send(action, prototype, null);
    }

    private void send(StorageTerminalActionPayload.Action action, ItemStack prototype,
            Identifier fluidId) {
        NeroLogisticsNetwork.sendToServer(new StorageTerminalActionPayload(
                this.menu.containerId, action, prototype, fluidId));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inGrid(mouseX, mouseY) || (mouseX >= this.leftPos + SCROLL_X
                && mouseX < this.leftPos + SCROLL_X + SCROLL_W
                && mouseY >= this.topPos + GRID_Y && mouseY < this.topPos + GRID_Y + ROWS * 18)) {
            if (craftOpen()) {
                this.craft.scroll(-(int) Math.signum(scrollY));
                return true;
            }
            int maxRow = Math.max(0, (activeSize() + COLS - 1) / COLS - ROWS);
            this.scrollRow = Math.max(0, Math.min(maxRow, this.scrollRow - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** Drop keyboard focus from the search box; the filter text stays applied. */
    private void stopSearching() {
        this.searchBox.setFocused(false);
        this.setFocused(null);
    }

    /**
     * Escape always closes the terminal, even mid-search. Otherwise a focused search box swallows
     * typing (including the inventory key) so letters go into the filter instead of closing.
     * Escape must be tested with {@code isEscape()}: on 26.3 {@code key()} is an SDL scancode
     * (Escape = 41), not the GLFW key code 256, so a raw-code check never matches there.
     */
    //? if >=1.21.9 {
    @Override
    public boolean keyPressed(KeyEvent event) {
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        KeyEvent event = new KeyEvent(keyCode, scanCode, modifiers);
    *///?}
        if (event.isEscape()) {
            this.onClose();
            return true;
        }
        //? if >=1.21.9 {
        if (this.searchBox != null
                && (this.searchBox.keyPressed(event) || this.searchBox.canConsumeInput())) {
        //?} else {
        /*if (this.searchBox != null
                && (this.searchBox.keyPressed(keyCode, scanCode, modifiers) || this.searchBox.canConsumeInput())) {
        *///?}
            return true;
        }
        //? if >=1.21.9 {
        return super.keyPressed(event);
        //?} else {
        /*return super.keyPressed(keyCode, scanCode, modifiers);
        *///?}
    }
}
