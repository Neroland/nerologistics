package za.co.neroland.nerologistics.craft;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.conduit.NetworkControllerBlockEntity;
import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.network.ConduitEndpoint;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.network.NetworkMedium;
import za.co.neroland.nerologistics.storage.ItemKey;
import za.co.neroland.nerologistics.storage.StorageTerminalBlockEntity;

/**
 * Crafting on request over one item network: which recipes it knows, what an order takes, and starting it.
 * The terminal and the link module both go through here. Server thread only; nothing here knows a player.
 */
public final class CraftNetwork {

    /** The most items one order may ask for. */
    public static final int MAX_REQUEST = 4_096;

    /** What became of a request. The names go over the wire and into the link module; add, never rename. */
    public enum Result {
        /** The plan is ready, or the order was started. Items may still be missing. */
        OK,
        /** Crafting on request is off on this server. */
        DISABLED,
        /** No Network Controller manages this network. */
        NO_CONTROLLER,
        /** Every order slot is taken. */
        QUEUE_FULL,
        /** No card on the network makes this item. */
        NO_PATTERN,
        /** The plan is deeper or longer than a network can handle. */
        TOO_LARGE
    }

    /** A worked-out request; {@code plan} is {@code null} when there was nothing to plan. */
    public record Request(Result result, @Nullable CraftPlan<ItemKey, CraftPattern> plan) {
    }

    private CraftNetwork() {
    }

    /** Whether cards are run and orders are taken at all. */
    public static boolean enabled() {
        return NeroLogisticsConfig.enableAutoCrafting() && NeroLogisticsConfig.enableCraftingRequests();
    }

    /** The item network of the first conduit touching {@code pos}, or {@code null}. */
    @Nullable
    public static ConduitNetwork adjacentItemNetwork(Level level, BlockPos pos) {
        return StorageTerminalBlockEntity.adjacentNetwork(level, pos, NetworkMedium.ITEM);
    }

    /** The controller that keeps this network's orders, or {@code null} without one (or with two). */
    @Nullable
    public static NetworkControllerBlockEntity controller(Level level, ConduitNetwork network) {
        network.refreshControllers(level);
        BlockPos pos = network.controllerPos();
        return pos != null && !network.controllerConflict() && NeroLogisticsConfig.enableController()
                && level.getBlockEntity(pos) instanceof NetworkControllerBlockEntity controller ? controller : null;
    }

    /** Every pattern of the network's Pattern Crafters and Machine Links, without doubles. */
    public static Set<CraftPattern> patterns(Level level, ConduitNetwork network) {
        Set<CraftPattern> patterns = new LinkedHashSet<>();
        if (!enabled()) {
            return patterns;
        }
        Set<BlockPos> seen = new HashSet<>();
        for (ConduitEndpoint endpoint : network.endpoints(level)) {
            BlockPos pos = endpoint.neighborPos();
            // A block between two networks serves only the one it works for.
            if (seen.add(pos) && level.getBlockEntity(pos) instanceof PatternHost host
                    && adjacentItemNetwork(level, pos) == network) {
                patterns.addAll(host.patterns());
            }
        }
        return patterns;
    }

    /** Works out how to make {@code amount} of {@code target}, without starting anything. */
    public static Request preview(Level level, ConduitNetwork network, ItemKey target, int amount) {
        if (!enabled()) {
            return new Request(Result.DISABLED, null);
        }
        Set<CraftPattern> patterns = patterns(level, network);
        if (patterns.stream().noneMatch(pattern -> pattern.output().equals(target))) {
            return new Request(Result.NO_PATTERN, null);
        }
        Map<ItemKey, Long> stock = network.storageIndex().extractableSnapshot(level);
        CraftPlan<ItemKey, CraftPattern> plan = CraftPlanner.plan(target, clamp(amount), stock, patterns);
        if (plan.tooLarge()) {
            return new Request(Result.TOO_LARGE, plan);
        }
        NetworkControllerBlockEntity controller = controller(level, network);
        if (controller == null) {
            return new Request(Result.NO_CONTROLLER, plan);
        }
        return new Request(controller.craftQueue().jobs().size() >= NeroLogisticsConfig.craftingMaxJobs()
                ? Result.QUEUE_FULL : Result.OK, plan);
    }

    /** Plans again with what is in storage now and queues the order. */
    public static Request start(Level level, ConduitNetwork network, ItemKey target, int amount) {
        Request request = preview(level, network, target, amount);
        NetworkControllerBlockEntity controller = controller(level, network);
        if (request.result() != Result.OK || request.plan() == null || controller == null) {
            return request;
        }
        CraftJob<CraftPattern> job = controller.craftQueue().add(request.plan(), clamp(amount),
                NeroLogisticsConfig.craftingMaxJobs());
        if (job == null) {
            return new Request(Result.QUEUE_FULL, request.plan());
        }
        controller.setChanged();
        return request;
    }

    /** What the open runs of {@code job} still need and storage does not hold, for the job list. */
    public static Map<ItemKey, Long> missingFor(Level level, ConduitNetwork network, CraftJob<CraftPattern> job) {
        Map<ItemKey, Long> made = new HashMap<>();
        Map<ItemKey, Long> needed = new LinkedHashMap<>();
        for (CraftJob.StepState<CraftPattern> step : job.steps()) {
            CraftPattern pattern = step.recipe();
            made.merge(pattern.output(), step.toStart() * pattern.outputCount() + step.owed(), Long::sum);
            if (step.toStart() == 0) {
                continue;
            }
            pattern.inputs().forEach((key, count) -> {
                int kept = Math.min(count, pattern.returned().getOrDefault(key, 0));
                needed.merge(key, (count - kept) * step.toStart() + kept, Long::sum);
            });
            pattern.returned().forEach((key, count) -> made.merge(key, count * step.toStart(), Long::sum));
        }
        Map<ItemKey, Long> stock = network.storageIndex().extractableSnapshot(level);
        Map<ItemKey, Long> missing = new LinkedHashMap<>();
        needed.forEach((key, count) -> {
            long lack = count - made.getOrDefault(key, 0L) - stock.getOrDefault(key, 0L);
            if (lack > 0) {
                missing.put(key, lack);
            }
        });
        return missing;
    }

    /** Drops the order numbered {@code job}; what it already made stays in storage. @return whether there was one */
    public static boolean cancel(Level level, ConduitNetwork network, int job) {
        NetworkControllerBlockEntity controller = controller(level, network);
        if (controller == null || !controller.craftQueue().cancel(job)) {
            return false;
        }
        controller.setChanged();
        return true;
    }

    private static int clamp(int amount) {
        return Math.max(1, Math.min(MAX_REQUEST, amount));
    }

    /**
     * Takes the whole of {@code inputs} out of storage, or nothing. Items that turn up short between the count
     * and the taking go back; what no longer fits goes to {@code overflow}.
     */
    public static boolean takeInputs(Level level, ConduitNetwork network, Map<ItemKey, Integer> inputs,
            Consumer<ItemStack> overflow) {
        for (Map.Entry<ItemKey, Integer> input : inputs.entrySet()) {
            if (network.storageIndex().extractItem(level, input.getKey().prototype(), input.getValue(), true)
                    < input.getValue()) {
                return false;
            }
        }
        Map<ItemKey, Integer> taken = new LinkedHashMap<>();
        for (Map.Entry<ItemKey, Integer> input : inputs.entrySet()) {
            int got = (int) network.storageIndex().extractItem(level, input.getKey().prototype(),
                    input.getValue(), false);
            taken.put(input.getKey(), got);
            if (got < input.getValue()) {
                taken.forEach((key, count) -> store(level, network, key, count, overflow));
                return false;
            }
        }
        return true;
    }

    /** Puts items into storage; what does not fit goes to {@code overflow} in stacks. */
    public static void store(Level level, ConduitNetwork network, ItemKey key, long count,
            Consumer<ItemStack> overflow) {
        if (count <= 0) {
            return;
        }
        long left = count - network.storageIndex().insertItem(level, key.prototype(), count, false);
        int max = key.prototype().getMaxStackSize();
        while (left > 0) {
            int part = (int) Math.min(max, left);
            overflow.accept(key.prototype().copyWithCount(part));
            left -= part;
        }
    }

    /** The network's orders, or {@code null} when no controller keeps any. */
    @Nullable
    public static CraftQueue<CraftPattern> queue(Level level, ConduitNetwork network) {
        NetworkControllerBlockEntity controller = controller(level, network);
        return controller == null ? null : controller.craftQueue();
    }

    /** Jobs in list order, or none without a controller. */
    public static List<CraftJob<CraftPattern>> jobs(Level level, ConduitNetwork network) {
        CraftQueue<CraftPattern> queue = queue(level, network);
        return queue == null ? List.of() : queue.jobs();
    }
}
