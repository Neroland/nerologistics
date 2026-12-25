package za.co.neroland.nerologistics.craft;

import java.util.Map;

/**
 * One thing a network knows how to make: what a single run takes, what it makes, and what it hands back
 * (an empty bucket, a tool that is not used up). The planner and the job queue work on this interface only,
 * so they run without a game.
 *
 * @param <K> the item key; needs value equality
 */
public interface CraftRecipe<K> {

    /** Items one run takes, in a fixed order, every count at least 1. */
    Map<K, Integer> inputs();

    /** The item one run makes. */
    K output();

    /** How many of {@link #output()} one run makes, at least 1. */
    int outputCount();

    /** Items one run hands back. */
    Map<K, Integer> returned();
}
