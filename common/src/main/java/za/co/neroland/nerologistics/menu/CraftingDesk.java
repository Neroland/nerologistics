package za.co.neroland.nerologistics.menu;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.craft.CraftJob;
import za.co.neroland.nerologistics.craft.CraftNetwork;
import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.craft.CraftQueue;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.network.CraftingPlanPayload;
import za.co.neroland.nerologistics.network.CraftingRequestPayload;
import za.co.neroland.nerologistics.network.CraftingStatePayload;
import za.co.neroland.nerologistics.network.CraftingStatePayload.Amount;
import za.co.neroland.nerologistics.network.CraftingStatePayload.JobLine;
import za.co.neroland.nerologistics.network.NeroLogisticsNetwork;
import za.co.neroland.nerologistics.storage.ItemKey;

/** The server side of one open terminal's Craft tab. It plans at most twice a second, whatever is sent. */
final class CraftingDesk {

    private static final int PLAN_INTERVAL = 10;
    /** An order without progress for this long shows as waiting. */
    private static final int WAITING_AFTER = 60;

    private final int containerId;
    private final ServerPlayer player;
    private final Supplier<Level> level;
    private final Supplier<ConduitNetwork> network;
    /** The latest of each, so quick clicks on the amount cost one plan. A start is never lost to a preview. */
    @Nullable
    private CraftingRequestPayload preview;
    @Nullable
    private CraftingRequestPayload start;
    private int planCooldown;
    private int stateCooldown;
    @Nullable
    private CraftingStatePayload sent;

    CraftingDesk(int containerId, ServerPlayer player, Supplier<Level> level, Supplier<ConduitNetwork> network) {
        this.containerId = containerId;
        this.player = player;
        this.level = level;
        this.network = network;
    }

    void handle(CraftingRequestPayload payload) {
        switch (payload.action()) {
            case PREVIEW -> this.preview = payload.item().isEmpty() ? null : payload;
            case START -> this.start = payload.item().isEmpty() ? null : payload;
            case CANCEL -> cancel(payload.number());
        }
    }

    private void cancel(int job) {
        ConduitNetwork network = this.network.get();
        CraftQueue<CraftPattern> queue = network == null ? null : CraftNetwork.queue(this.level.get(), network);
        if (queue != null && queue.cancel(job)) {
            this.stateCooldown = 0;
        }
    }

    /** Runs every tick while the terminal is open. */
    void tick() {
        if (this.planCooldown > 0) {
            this.planCooldown--;
        } else if (this.start != null || this.preview != null) {
            this.planCooldown = PLAN_INTERVAL;
            answer();
        }
        if (--this.stateCooldown <= 0) {
            this.stateCooldown = Math.max(1, NeroLogisticsConfig.terminalResyncTicks());
            CraftingStatePayload state = state();
            if (!state.equals(this.sent)) {
                this.sent = state;
                NeroLogisticsNetwork.sendToPlayer(this.player, state);
            }
        }
    }

    private void answer() {
        boolean starting = this.start != null;
        CraftingRequestPayload asked = starting ? this.start : this.preview;
        this.start = null;
        if (!starting) {
            this.preview = null;
        }
        ItemKey target = ItemKey.of(asked.item());
        ConduitNetwork network = this.network.get();
        CraftNetwork.Request answer = network == null
                ? new CraftNetwork.Request(CraftNetwork.Result.NO_CONTROLLER, null)
                : starting ? CraftNetwork.start(this.level.get(), network, target, asked.number())
                        : CraftNetwork.preview(this.level.get(), network, target, asked.number());
        boolean started = starting && answer.result() == CraftNetwork.Result.OK;
        if (started) {
            this.stateCooldown = 0;
        }
        NeroLogisticsNetwork.sendToPlayer(this.player,
                CraftingPlanPayload.of(this.containerId, target, asked.number(), answer, started));
    }

    private CraftingStatePayload state() {
        ConduitNetwork network = this.network.get();
        if (network == null) {
            return new CraftingStatePayload(this.containerId, List.of(), List.of());
        }
        Level level = this.level.get();
        Set<ItemKey> craftables = new LinkedHashSet<>();
        for (CraftPattern pattern : CraftNetwork.patterns(level, network)) {
            if (craftables.size() < CraftingStatePayload.MAX_CRAFTABLES) {
                craftables.add(pattern.output());
            }
        }
        List<JobLine> jobs = new ArrayList<>();
        for (CraftJob<CraftPattern> job : CraftNetwork.jobs(level, network)) {
            List<Amount> missing = new ArrayList<>();
            for (Map.Entry<ItemKey, Long> entry : CraftNetwork.missingFor(level, network, job).entrySet()) {
                if (missing.size() < CraftingStatePayload.MAX_MISSING) {
                    missing.add(new Amount(entry.getKey(), entry.getValue()));
                }
            }
            jobs.add(new JobLine(job.id(), job.target().output(), job.amount(), job.runsDone(), job.totalRuns(),
                    job.waited() > WAITING_AFTER, missing));
        }
        return new CraftingStatePayload(this.containerId, List.copyOf(craftables), jobs);
    }
}
