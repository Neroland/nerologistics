package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out how to make an order from what is in storage and the recipes on the network.
 *
 * <p>Items in storage are used first, then recipes, up to {@link #MAX_DEPTH} levels deep. When several
 * recipes make the same item, the first one that storage can fully supply wins; if none can, the first one
 * is planned so the player sees what it lacks. A recipe that would need its own product, and an item with no
 * recipe, end their branch as missing items.
 *
 * <p>Pure and bounded: at most {@link #MAX_STEPS} steps and {@link #MAX_VISITS} tried recipes per plan,
 * whatever the recipes look like. It changes nothing it is given.
 */
public final class CraftPlanner {

    /** How many levels of recipes one order may go down. */
    public static final int MAX_DEPTH = 8;

    /** How many different steps one plan may hold. */
    public static final int MAX_STEPS = 256;

    /** How many recipes one plan may try, which bounds the work when many recipes make the same item. */
    static final int MAX_VISITS = 4_096;

    /** The largest amount of one item a plan works with, far below where the arithmetic could overflow. */
    static final long MAX_AMOUNT = 1_000_000_000L;

    private CraftPlanner() {
    }

    /**
     * Plans {@code amount} more of {@code target}. What storage already holds of the target is not counted
     * towards the order: asking for 64 makes 64.
     */
    public static <K, R extends CraftRecipe<K>> CraftPlan<K, R> plan(K target, long amount, Map<K, Long> stock,
            Collection<R> recipes) {
        Map<K, List<R>> byOutput = new LinkedHashMap<>();
        for (R recipe : recipes) {
            List<R> makers = byOutput.computeIfAbsent(recipe.output(), key -> new ArrayList<>());
            if (!makers.contains(recipe)) {
                makers.add(recipe);
            }
        }
        Run<K, R> run = new Run<>(stock, byOutput);
        run.make(target, Math.max(1, Math.min(amount, MAX_AMOUNT)), 0);
        List<CraftPlan.Step<R>> steps = new ArrayList<>(run.state.steps.size());
        run.state.steps.forEach((recipe, runs) -> steps.add(new CraftPlan.Step<>(recipe, runs)));
        return new CraftPlan<>(List.copyOf(steps), java.util.Collections.unmodifiableMap(run.state.missing),
                run.state.tooLarge);
    }

    /** Everything a branch changes, copied when a branch is tried out. */
    private static final class State<K, R> {
        /** Stock used so far (positive) or items made and not used yet (negative). */
        final Map<K, Long> used;
        final Map<R, Long> steps;
        final Map<K, Long> missing;
        boolean tooLarge;

        State() {
            this.used = new LinkedHashMap<>();
            this.steps = new LinkedHashMap<>();
            this.missing = new LinkedHashMap<>();
        }

        State(State<K, R> other) {
            this.used = new LinkedHashMap<>(other.used);
            this.steps = new LinkedHashMap<>(other.steps);
            this.missing = new LinkedHashMap<>(other.missing);
            this.tooLarge = other.tooLarge;
        }
    }

    private static final class Run<K, R extends CraftRecipe<K>> {
        private final Map<K, Long> stock;
        private final Map<K, List<R>> byOutput;
        private final Set<K> path = new HashSet<>();
        private State<K, R> state = new State<>();
        private int visits;

        Run(Map<K, Long> stock, Map<K, List<R>> byOutput) {
            this.stock = stock;
            this.byOutput = byOutput;
        }

        private long available(K key) {
            return this.stock.getOrDefault(key, 0L) - this.state.used.getOrDefault(key, 0L);
        }

        private void take(K key, long amount) {
            this.state.used.merge(key, amount, Long::sum);
        }

        /** Takes {@code amount} from storage and earlier surplus, and makes the rest. */
        private void supply(K key, long amount, int depth) {
            long fromStock = Math.min(amount, Math.max(0, available(key)));
            if (fromStock > 0) {
                take(key, fromStock);
            }
            if (amount > fromStock) {
                make(key, amount - fromStock, depth);
                take(key, amount - fromStock);
            }
        }

        /** Makes at least {@code amount}; the whole output becomes available. */
        private void make(K key, long amount, int depth) {
            List<R> makers = this.byOutput.getOrDefault(key, List.of());
            if (makers.isEmpty() || this.path.contains(key)) {
                miss(key, amount);
                return;
            }
            if (depth >= MAX_DEPTH || this.visits >= MAX_VISITS || amount > MAX_AMOUNT) {
                this.state.tooLarge = true;
                miss(key, amount);
                return;
            }
            this.path.add(key);
            if (makers.size() == 1) {
                this.visits++;
                run(makers.get(0), amount, depth);
            } else {
                State<K, R> before = this.state;
                State<K, R> first = null;
                for (R maker : makers) {
                    if (this.visits++ >= MAX_VISITS && first != null) {
                        first.tooLarge = true;
                        break;
                    }
                    this.state = new State<>(before);
                    run(maker, amount, depth);
                    if (first == null) {
                        first = this.state;
                    }
                    if (this.state.missing.equals(before.missing)) {
                        first = this.state;
                        break;
                    }
                }
                this.state = first;
            }
            this.path.remove(key);
        }

        private void run(R recipe, long amount, int depth) {
            if (!this.state.steps.containsKey(recipe) && this.state.steps.size() >= MAX_STEPS) {
                this.state.tooLarge = true;
                miss(recipe.output(), amount);
                return;
            }
            int perRun = Math.max(1, recipe.outputCount());
            long runs = (amount + perRun - 1) / perRun;
            Map<K, Integer> returned = recipe.returned();
            for (Map.Entry<K, Integer> input : recipe.inputs().entrySet()) {
                // An item that comes straight back is needed once, however often the step runs.
                int kept = Math.min(input.getValue(), returned.getOrDefault(input.getKey(), 0));
                long needed = (input.getValue() - kept) * runs + kept;
                supply(input.getKey(), needed, depth + 1);
            }
            for (Map.Entry<K, Integer> back : returned.entrySet()) {
                int kept = Math.min(back.getValue(), recipe.inputs().getOrDefault(back.getKey(), 0));
                take(back.getKey(), -((back.getValue() - kept) * runs + kept));
            }
            take(recipe.output(), -(runs * perRun));
            // The steps below this one may have used up the last places.
            if (this.state.steps.containsKey(recipe) || this.state.steps.size() < MAX_STEPS) {
                this.state.steps.merge(recipe, runs, Long::sum);
            } else {
                this.state.tooLarge = true;
            }
        }

        private void miss(K key, long amount) {
            this.state.missing.merge(key, amount, Long::sum);
            // Counted as if it arrives, so the steps above it are still planned in full.
            take(key, -amount);
        }
    }
}
