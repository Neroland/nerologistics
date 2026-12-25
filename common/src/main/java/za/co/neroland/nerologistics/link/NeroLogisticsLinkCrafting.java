package za.co.neroland.nerologistics.link;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.link.LinkActionResult;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.craft.CraftJob;
import za.co.neroland.nerologistics.craft.CraftNetwork;
import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.craft.CraftPlan;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.network.NetworkMedium;
import za.co.neroland.nerologistics.storage.ItemKey;

/**
 * Crafting on request over the link: the {@code crafting} section and the {@code request_craft} action.
 *
 * <p>A network is named by its Network Controller, and both halves apply the same rule: the controller has to be
 * within the requester's reach. An order records items and counts only, so nothing here can say who placed one.
 * Repeated request ids and the request rate are the bridge's business. Server thread only.
 */
final class NeroLogisticsLinkCrafting {

    /** Craftable items listed per network unless the client asks for another number. */
    private static final int DEFAULT_CRAFTABLES = 200;
    private static final int MAX_CRAFTABLES = 1_000;
    /** Missing items and plan steps listed per order. */
    private static final int MAX_LINES = 64;
    /** An order without progress for this long reads as waiting, as in the terminal. */
    private static final int WAITING_AFTER = 60;

    private NeroLogisticsLinkCrafting() {
    }

    // --- section: crafting ----------------------------------------------------

    /** Fills {@code root} with one row per item network whose controller is in reach. */
    static void snapshot(JsonObject root, @Nullable NeroLogisticsLinkAccess.Reach reach, Map<String, String> params) {
        root.addProperty("crafting_enabled", CraftNetwork.enabled());
        root.addProperty("max_jobs", NeroLogisticsConfig.craftingMaxJobs());
        root.addProperty("max_amount", CraftNetwork.MAX_REQUEST);
        JsonArray networks = new JsonArray();
        root.add("networks", networks);
        if (reach == null || !CraftNetwork.enabled()) {
            return;
        }
        String query = NeroLogisticsLinkAccess.query(params, "q");
        int limit = NeroLogisticsLinkAccess.boundedQuery(params, "limit", DEFAULT_CRAFTABLES, 1, MAX_CRAFTABLES);
        ServerLevel level = reach.level();
        for (ConduitNetwork network : NeroLogisticsLinkAccess.networksInReach(reach)) {
            if (network.medium() != NetworkMedium.ITEM || CraftNetwork.controller(level, network) == null
                    || !reach.covers(network.controllerPos())) {
                continue;
            }
            JsonObject row = new JsonObject();
            row.add("controller_position", NeroLogisticsLinkAccess.position(network.controllerPos()));
            craftables(row, level, network, query, limit);
            JsonArray jobs = new JsonArray();
            for (CraftJob<CraftPattern> job : CraftNetwork.jobs(level, network)) {
                jobs.add(job(level, network, job));
            }
            row.add("jobs", jobs);
            networks.add(row);
        }
    }

    private static void craftables(JsonObject row, ServerLevel level, ConduitNetwork network, @Nullable String query,
            int limit) {
        Map<String, ItemKey> found = new LinkedHashMap<>();
        for (CraftPattern pattern : CraftNetwork.patterns(level, network)) {
            ItemKey output = pattern.output();
            if (query == null || id(output).contains(query)
                    || name(output).toLowerCase(Locale.ROOT).contains(query)) {
                found.putIfAbsent(key(output), output);
            }
        }
        List<Map.Entry<String, ItemKey>> sorted = new ArrayList<>(found.entrySet());
        sorted.sort(Comparator.comparing(entry -> name(entry.getValue())));
        Map<ItemKey, Long> stock = network.storageIndex().itemSnapshot(level);
        JsonArray lines = new JsonArray();
        for (Map.Entry<String, ItemKey> entry : sorted.subList(0, Math.min(limit, sorted.size()))) {
            JsonObject line = item(entry.getValue());
            line.addProperty("key", entry.getKey());
            line.addProperty("stored", stock.getOrDefault(entry.getValue(), 0L));
            lines.add(line);
        }
        row.add("craftable", lines);
        row.addProperty("craftable_truncated", sorted.size() > limit);
    }

    private static JsonObject job(ServerLevel level, ConduitNetwork network, CraftJob<CraftPattern> job) {
        JsonObject row = item(job.target().output());
        row.addProperty("id", job.id());
        row.addProperty("amount", job.amount());
        row.addProperty("runs_done", job.runsDone());
        row.addProperty("runs_total", job.totalRuns());
        row.addProperty("waiting", job.waited() > WAITING_AFTER);
        row.add("missing", amounts(CraftNetwork.missingFor(level, network, job)));
        return row;
    }

    // --- action: request_craft ------------------------------------------------

    /**
     * Plans an order and, unless {@code preview} is true, starts it. A refusal the player can act on, such as a
     * full queue, is a normal answer with {@code started: false} and a {@code reason}.
     */
    static LinkActionResult request(@Nullable NeroLogisticsLinkAccess.Reach reach, JsonObject params) {
        if (reach == null) {
            return LinkActionResult.error(LinkActionResult.Error.PLAYER_OFFLINE_REQUIRED,
                    "You can only order a craft while you are online and near the network.");
        }
        Integer x = NeroLogisticsLinkAccess.integer(params, "x");
        Integer y = NeroLogisticsLinkAccess.integer(params, "y");
        Integer z = NeroLogisticsLinkAccess.integer(params, "z");
        Integer amount = NeroLogisticsLinkAccess.integer(params, "amount");
        String wanted = NeroLogisticsLinkAccess.string(params, "item");
        if (x == null || y == null || z == null || wanted == null) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION,
                    "The 'item' parameter and the controller's 'x', 'y' and 'z' are required.");
        }
        if (amount == null || amount < 1 || amount > CraftNetwork.MAX_REQUEST) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION,
                    "The 'amount' parameter must be between 1 and " + CraftNetwork.MAX_REQUEST + ".");
        }
        if (!CraftNetwork.enabled()) {
            return LinkActionResult.error(LinkActionResult.Error.ACTION_DISABLED,
                    "Crafting on request is disabled on this server.");
        }
        ServerLevel level = reach.level();
        ConduitNetwork network = networkAt(reach, new BlockPos(x, y, z));
        if (network == null) {
            // The same answer for "too far", "not loaded" and "no controller there".
            return LinkActionResult.error(LinkActionResult.Error.NOT_OWNER,
                    "There is no network you can reach with a controller at that position.");
        }
        ItemKey target = null;
        for (CraftPattern pattern : CraftNetwork.patterns(level, network)) {
            if (key(pattern.output()).equals(wanted)) {
                target = pattern.output();
                break;
            }
        }
        if (target == null) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION, "No Pattern Card there makes that item.");
        }
        boolean preview = "true".equalsIgnoreCase(NeroLogisticsLinkAccess.string(params, "preview"));
        CraftNetwork.Request answer = preview ? CraftNetwork.preview(level, network, target, amount)
                : CraftNetwork.start(level, network, target, amount);
        JsonObject result = item(target);
        result.addProperty("schema_version", NeroLogisticsLinkModule.SCHEMA_VERSION);
        result.addProperty("key", wanted);
        result.addProperty("amount", amount);
        result.addProperty("started", !preview && answer.result() == CraftNetwork.Result.OK);
        result.addProperty("reason", answer.result().name().toLowerCase(Locale.ROOT));
        CraftPlan<ItemKey, CraftPattern> plan = answer.plan();
        result.add("steps", steps(plan));
        result.add("missing", plan == null ? new JsonArray() : amounts(plan.missing()));
        return LinkActionResult.ok(result);
    }

    @Nullable
    private static ConduitNetwork networkAt(NeroLogisticsLinkAccess.Reach reach, BlockPos controller) {
        if (!reach.covers(controller)) {
            return null;
        }
        for (ConduitNetwork network : NeroLogisticsLinkAccess.networksInReach(reach)) {
            if (network.medium() == NetworkMedium.ITEM && CraftNetwork.controller(reach.level(), network) != null
                    && controller.equals(network.controllerPos())) {
                return network;
            }
        }
        return null;
    }

    private static JsonArray steps(@Nullable CraftPlan<ItemKey, CraftPattern> plan) {
        JsonArray steps = new JsonArray();
        if (plan == null || plan.tooLarge()) {
            return steps;
        }
        for (CraftPlan.Step<CraftPattern> step : plan.steps()) {
            if (steps.size() >= MAX_LINES) {
                break;
            }
            JsonObject row = item(step.recipe().output());
            row.addProperty("count", step.runs() * step.recipe().outputCount());
            Map<ItemKey, Long> inputs = new LinkedHashMap<>();
            step.recipe().inputs().forEach((input, count) -> inputs.put(input, count * step.runs()));
            row.add("inputs", amounts(inputs));
            steps.add(row);
        }
        return steps;
    }

    // --- rows -----------------------------------------------------------------

    private static JsonArray amounts(Map<ItemKey, Long> items) {
        JsonArray rows = new JsonArray();
        for (Map.Entry<ItemKey, Long> entry : items.entrySet()) {
            if (rows.size() >= MAX_LINES) {
                break;
            }
            JsonObject row = item(entry.getKey());
            row.addProperty("count", entry.getValue());
            rows.add(row);
        }
        return rows;
    }

    private static JsonObject item(ItemKey item) {
        JsonObject row = new JsonObject();
        row.addProperty("item", id(item));
        row.addProperty("name", name(item));
        return row;
    }

    private static String id(ItemKey item) {
        return BuiltInRegistries.ITEM.getKey(item.prototype().getItem()).toString();
    }

    /** The item type's own name, never one a player typed on an anvil. */
    private static String name(ItemKey item) {
        return item.prototype().getItem().getDefaultInstance().getHoverName().getString();
    }

    /** What a client names an item by: its id, with a suffix when it carries more than its type. */
    private static String key(ItemKey item) {
        return item.equals(ItemKey.of(item.prototype().getItem().getDefaultInstance())) ? id(item)
                : id(item) + "#" + Integer.toHexString(item.hashCode());
    }
}
