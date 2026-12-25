package za.co.neroland.nerologistics.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.craft.CraftNetwork;
import za.co.neroland.nerologistics.menu.StorageTerminalMenu;
import za.co.neroland.nerologistics.network.ClientCrafting;
import za.co.neroland.nerologistics.network.CraftingPlanPayload;
import za.co.neroland.nerologistics.network.CraftingRequestPayload;
import za.co.neroland.nerologistics.network.CraftingStatePayload;
import za.co.neroland.nerologistics.network.CraftingStatePayload.Amount;
import za.co.neroland.nerologistics.network.CraftingStatePayload.JobLine;
import za.co.neroland.nerologistics.network.NeroLogisticsNetwork;
import za.co.neroland.nerologistics.storage.ItemKey;

/**
 * The Storage Terminal's Craft tab: what the network can make, the plan for one order, and the running
 * orders. It draws in the terminal's grid area; coordinates are relative to that area's top left corner.
 */
final class CraftPane {

    enum View {
        CLOSED, ITEMS, ORDER, JOBS
    }

    static final int WIDTH = StorageTerminalMenu.GRID_COLS * 18;
    static final int HEIGHT = StorageTerminalMenu.GRID_ROWS * 18;
    private static final int COLS = WIDTH / 18;
    private static final int LINE = 9;
    /** The plan starts below the item and amount row. */
    private static final int PLAN_Y = 20;

    private static final int TEXT = 0xFFD6ECFF;
    private static final int SUBTLE = 0xFF8DA0B4;
    private static final int WARN = 0xFFE0A64B;
    private static final int MISSING = 0xFFE56B6B;
    private static final int GOOD = 0xFF6FD08C;
    private static final int WELL = 0xFF1B2634;
    private static final int WELL_EDGE = 0xFF18202A;
    private static final int HOVER = 0x66FFFFFF;
    private static final int BUTTON = 0xFF223041;
    private static final int BUTTON_EDGE = 0xFF3A506B;

    /** The amount buttons: step, x, width. */
    private static final int[][] STEPS = {{-16, 70, 22}, {-1, 93, 16}, {1, 124, 16}, {16, 141, 21}};

    private record Line(Component text, int colour) {
    }

    private final int containerId;
    private final Font font;
    private View view = View.CLOSED;
    private int scroll;

    private List<ItemKey> craftables = List.of();
    private List<JobLine> jobs = List.of();
    private List<ItemStack> shown = List.of();

    private ItemStack target = ItemStack.EMPTY;
    private int amount = 1;
    @Nullable
    private CraftingPlanPayload plan;
    private List<Line> planLines = List.of();

    CraftPane(int containerId, Font font) {
        this.containerId = containerId;
        this.font = font;
    }

    View view() {
        return this.view;
    }

    int jobCount() {
        return this.jobs.size();
    }

    void show(View next) {
        this.view = next;
        this.scroll = 0;
    }

    /** Leaves the order or job list for the item list, or the tab altogether. */
    void back() {
        show(this.view == View.ITEMS ? View.CLOSED : View.ITEMS);
    }

    /** Collects what the server sent. @return whether the list of craftable items changed */
    boolean poll() {
        CraftingPlanPayload answer = ClientCrafting.pollPlan(this.containerId);
        if (answer != null && !this.target.isEmpty() && answer.target().equals(ItemKey.of(this.target))) {
            if (answer.started()) {
                if (this.view == View.ORDER) {
                    show(View.JOBS);
                }
            } else if (answer.amount() == this.amount) {
                this.plan = answer;
                this.planLines = lines(answer);
                this.scroll = Math.min(this.scroll, maxScroll());
            }
        }
        CraftingStatePayload state = ClientCrafting.pollState(this.containerId);
        if (state == null) {
            return false;
        }
        this.craftables = state.craftables();
        this.jobs = state.jobs();
        return true;
    }

    void filter(Predicate<ItemStack> search) {
        List<ItemStack> matching = new ArrayList<>();
        for (ItemKey item : this.craftables) {
            if (search.test(item.prototype())) {
                matching.add(item.prototype());
            }
        }
        matching.sort(Comparator.comparing(stack -> stack.getHoverName().getString(),
                String.CASE_INSENSITIVE_ORDER));
        this.shown = matching;
        this.scroll = Math.min(this.scroll, maxScroll());
    }

    // --- Orders --------------------------------------------------------------

    /** Whether the shown plan can be started as it stands. */
    boolean canStart() {
        return this.view == View.ORDER && this.plan != null && this.plan.result() == CraftNetwork.Result.OK;
    }

    void start() {
        if (canStart()) {
            send(CraftingRequestPayload.Action.START, this.target, this.amount);
        }
    }

    private void order(ItemStack item) {
        this.target = item;
        this.amount = 1;
        show(View.ORDER);
        preview();
    }

    private void preview() {
        this.plan = null;
        this.planLines = List.of();
        send(CraftingRequestPayload.Action.PREVIEW, this.target, this.amount);
    }

    private void send(CraftingRequestPayload.Action action, ItemStack item, int number) {
        NeroLogisticsNetwork.sendToServer(new CraftingRequestPayload(this.containerId, action, item, number));
    }

    private static List<Line> lines(CraftingPlanPayload plan) {
        List<Line> lines = new ArrayList<>();
        if (plan.result() != CraftNetwork.Result.OK) {
            lines.add(new Line(Component.translatable("gui.nerologistics.craft.result."
                    + plan.result().name().toLowerCase(Locale.ROOT)), WARN));
        }
        for (Amount missing : plan.missing()) {
            lines.add(new Line(Component.translatable("gui.nerologistics.craft.missing", text(missing)), MISSING));
        }
        if (!plan.missing().isEmpty() && plan.result() == CraftNetwork.Result.OK) {
            lines.add(new Line(Component.translatable("gui.nerologistics.craft.waits"), WARN));
        }
        for (CraftingPlanPayload.StepLine step : plan.steps()) {
            MutableComponent inputs = Component.empty();
            for (int i = 0; i < step.inputs().size(); i++) {
                inputs.append(i == 0 ? "" : ", ").append(text(step.inputs().get(i)));
            }
            lines.add(new Line(Component.translatable("gui.nerologistics.craft.step", text(step.output()), inputs),
                    TEXT));
        }
        int hidden = plan.totalSteps() - plan.steps().size();
        if (hidden > 0) {
            lines.add(new Line(Component.translatable("gui.nerologistics.craft.more_steps", hidden), SUBTLE));
        }
        return lines;
    }

    private static Component text(Amount amount) {
        return Component.translatable("gui.nerologistics.craft.amount",
                String.format(Locale.ROOT, "%,d", amount.count()), amount.item().prototype().getHoverName());
    }

    // --- Scrolling -----------------------------------------------------------

    int rows() {
        return switch (this.view) {
            case ITEMS -> (this.shown.size() + COLS - 1) / COLS;
            case ORDER -> this.planLines.size();
            case JOBS -> this.jobs.size();
            case CLOSED -> 0;
        };
    }

    int visibleRows() {
        return this.view == View.ORDER ? (HEIGHT - PLAN_Y) / LINE : HEIGHT / 18;
    }

    private int maxScroll() {
        return Math.max(0, rows() - visibleRows());
    }

    int scroll() {
        return this.scroll;
    }

    void scroll(int by) {
        this.scroll = Math.max(0, Math.min(maxScroll(), this.scroll + by));
    }

    // --- Drawing -------------------------------------------------------------

    /** Draws at ({@code x}, {@code y}) on the screen. @return the tooltip under the mouse, or an empty list */
    List<Component> draw(GuiGraphicsExtractor extractor, int x, int y, int mouseX, int mouseY) {
        int mx = mouseX - x;
        int my = mouseY - y;
        boolean inside = mx >= 0 && mx < WIDTH && my >= 0 && my < HEIGHT;
        return switch (this.view) {
            case ITEMS -> drawItems(extractor, x, y, inside ? cell(mx, my) : -1);
            case ORDER -> drawOrder(extractor, x, y, mx, my, inside);
            case JOBS -> drawJobs(extractor, x, y, mx, my, inside);
            case CLOSED -> List.of();
        };
    }

    private int cell(double mx, double my) {
        return (this.scroll + (int) my / 18) * COLS + (int) mx / 18;
    }

    private List<Component> drawItems(GuiGraphicsExtractor extractor, int x, int y, int hovered) {
        for (int i = 0; i < COLS * visibleRows(); i++) {
            int cx = x + i % COLS * 18;
            int cy = y + i / COLS * 18;
            int index = this.scroll * COLS + i;
            extractor.fill(cx - 1, cy - 1, cx + 17, cy + 17, WELL_EDGE);
            extractor.fill(cx, cy, cx + 16, cy + 16, WELL);
            if (index < this.shown.size()) {
                extractor.item(this.shown.get(index), cx, cy);
                if (index == hovered) {
                    extractor.fill(cx, cy, cx + 16, cy + 16, HOVER);
                }
            }
        }
        if (this.craftables.isEmpty()) {
            extractor.text(this.font, fit(Component.translatable("gui.nerologistics.craft.no_cards"), WIDTH),
                    x, y + 2, SUBTLE, false);
            return hovered >= 0 && hovered < COLS
                    ? List.of(Component.translatable("gui.nerologistics.craft.no_cards_help")) : List.of();
        }
        return hovered >= 0 && hovered < this.shown.size() ? List.of(this.shown.get(hovered).getHoverName(),
                Component.translatable("gui.nerologistics.craft.click").withStyle(ChatFormatting.GRAY)) : List.of();
    }

    private List<Component> drawOrder(GuiGraphicsExtractor extractor, int x, int y, int mx, int my, boolean inside) {
        extractor.item(this.target, x, y);
        extractor.text(this.font, fit(this.target.getHoverName(), 48), x + 20, y + 4, TEXT, false);
        for (int[] step : STEPS) {
            String label = (step[0] > 0 ? "+" : "") + step[0];
            drawButton(extractor, x + step[1], y + 2, step[2], label);
        }
        String count = Integer.toString(this.amount);
        extractor.text(this.font, count, x + 117 - this.font.width(count) / 2, y + 4, TEXT, false);
        if (this.plan == null) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.craft.planning"), x, y + PLAN_Y,
                    SUBTLE, false);
        }
        int hovered = inside && my >= PLAN_Y ? this.scroll + (my - PLAN_Y) / LINE : -1;
        for (int i = 0; i < visibleRows() && this.scroll + i < this.planLines.size(); i++) {
            Line line = this.planLines.get(this.scroll + i);
            extractor.text(this.font, fit(line.text(), WIDTH), x, y + PLAN_Y + i * LINE, line.colour(), false);
        }
        if (inside && my < 18 && mx < 69) {
            return List.of(this.target.getHoverName());
        }
        return hovered >= 0 && hovered < this.planLines.size() ? List.of(this.planLines.get(hovered).text())
                : List.of();
    }

    private List<Component> drawJobs(GuiGraphicsExtractor extractor, int x, int y, int mx, int my, boolean inside) {
        if (this.jobs.isEmpty()) {
            extractor.text(this.font, Component.translatable("gui.nerologistics.craft.no_jobs"), x, y + 2, SUBTLE,
                    false);
            return List.of();
        }
        for (int i = 0; i < visibleRows() && this.scroll + i < this.jobs.size(); i++) {
            JobLine job = this.jobs.get(this.scroll + i);
            int ry = y + i * 18;
            boolean stuck = !job.missing().isEmpty();
            extractor.item(job.target().prototype(), x, ry);
            extractor.text(this.font, fit(text(new Amount(job.target(), job.amount())), 122), x + 20, ry, TEXT, false);
            Component state = stuck
                    ? Component.translatable("gui.nerologistics.craft.missing", text(job.missing().get(0)))
                    : Component.translatable(job.waiting() ? "gui.nerologistics.craft.waiting"
                            : "gui.nerologistics.craft.progress", job.done(), job.total());
            extractor.text(this.font, fit(state, 122), x + 20, ry + 8, stuck ? MISSING : job.waiting() ? WARN : SUBTLE,
                    false);
            extractor.fill(x + 20, ry + 16, x + 142, ry + 17, WELL);
            extractor.fill(x + 20, ry + 16, x + 20 + (int) (122 * job.done() / Math.max(1, job.total())), ry + 17,
                    GOOD);
            drawButton(extractor, x + 148, ry + 2, 13, "x");
        }
        int hovered = inside ? this.scroll + my / 18 : -1;
        if (hovered < 0 || hovered >= this.jobs.size()) {
            return List.of();
        }
        JobLine job = this.jobs.get(hovered);
        List<Component> tooltip = new ArrayList<>();
        if (mx >= 148) {
            tooltip.add(Component.translatable("gui.nerologistics.craft.cancel"));
            tooltip.add(Component.translatable("gui.nerologistics.craft.cancel_help").withStyle(ChatFormatting.GRAY));
            return tooltip;
        }
        tooltip.add(text(new Amount(job.target(), job.amount())));
        tooltip.add(Component.translatable("gui.nerologistics.craft.progress", job.done(), job.total())
                .withStyle(ChatFormatting.GRAY));
        for (Amount missing : job.missing()) {
            tooltip.add(Component.translatable("gui.nerologistics.craft.missing", text(missing))
                    .withStyle(ChatFormatting.RED));
        }
        return tooltip;
    }

    private void drawButton(GuiGraphicsExtractor extractor, int x, int y, int width, String label) {
        extractor.fill(x, y, x + width, y + 12, BUTTON_EDGE);
        extractor.fill(x + 1, y + 1, x + width - 1, y + 11, BUTTON);
        extractor.text(this.font, label, x + (width - this.font.width(label)) / 2, y + 2, TEXT, false);
    }

    private String fit(Component text, int width) {
        String full = text.getString();
        return this.font.width(full) <= width ? full
                : this.font.plainSubstrByWidth(full, width - this.font.width("...")) + "...";
    }

    // --- Clicks --------------------------------------------------------------

    /** A left click at ({@code mx}, {@code my}) inside the pane. */
    void click(double mx, double my) {
        switch (this.view) {
            case ITEMS -> {
                int index = cell(mx, my);
                if (index < this.shown.size()) {
                    order(this.shown.get(index));
                }
            }
            case ORDER -> {
                for (int[] step : STEPS) {
                    if (my >= 2 && my < 14 && mx >= step[1] && mx < step[1] + step[2]) {
                        // From 1, +16 gives 16 rather than 17.
                        int next = this.amount == 1 && step[0] == 16 ? 16 : this.amount + step[0];
                        this.amount = Math.max(1, Math.min(CraftNetwork.MAX_REQUEST, next));
                        preview();
                    }
                }
            }
            case JOBS -> {
                int index = this.scroll + (int) my / 18;
                if (mx >= 148 && index < this.jobs.size()) {
                    send(CraftingRequestPayload.Action.CANCEL, ItemStack.EMPTY, this.jobs.get(index).id());
                }
            }
            case CLOSED -> { }
        }
    }
}
