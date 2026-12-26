package za.co.neroland.nerologistics.craft;

import java.util.List;
import java.util.Map;

/**
 * What making an order takes: the steps in the order they become possible, and what the network lacks.
 *
 * @param steps    each recipe once, with how often it runs; a step only needs items from storage or from
 *                 steps before it
 * @param missing  items that neither storage nor a recipe can supply, with their amounts
 * @param tooLarge the order hit a planning limit, so {@code missing} holds whole branches that were not
 *                 worked out
 */
public record CraftPlan<K, R extends CraftRecipe<K>>(List<Step<R>> steps, Map<K, Long> missing, boolean tooLarge) {

    /** One recipe and how many times it runs. */
    public record Step<R>(R recipe, long runs) {
    }

    /** Whether storage holds everything the steps need. */
    public boolean complete() {
        return this.missing.isEmpty();
    }

    /** All runs of all steps. */
    public long totalRuns() {
        long total = 0;
        for (Step<R> step : this.steps) {
            total += step.runs();
        }
        return total;
    }
}
