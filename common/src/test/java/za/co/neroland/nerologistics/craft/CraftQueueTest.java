package za.co.neroland.nerologistics.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerologistics.craft.CraftPlannerTest.Recipe;

/** The order queue: progress, machine output, the wait limit and the job limit. */
class CraftQueueTest {

    private static final int TIMEOUT = 6_000;

    private static CraftPlan<String, Recipe> chest(long amount) {
        return CraftPlanner.plan("chest", amount, Map.of(), List.of(CraftPlannerTest.CHEST, CraftPlannerTest.PLANKS));
    }

    @Test
    @DisplayName("an order runs its steps and leaves the queue when the last one is done")
    void runsToTheEnd() {
        CraftQueue<Recipe> queue = new CraftQueue<>();
        CraftJob<Recipe> job = queue.add(chest(1), 1, 8);
        assertEquals(CraftPlannerTest.CHEST, job.target());
        assertEquals(3, job.totalRuns());
        queue.crafted(queue.jobFor(CraftPlannerTest.PLANKS), CraftPlannerTest.PLANKS);
        assertEquals(1, job.runsDone());
        queue.crafted(queue.jobFor(CraftPlannerTest.PLANKS), CraftPlannerTest.PLANKS);
        assertNull(queue.jobFor(CraftPlannerTest.PLANKS));
        queue.crafted(queue.jobFor(CraftPlannerTest.CHEST), CraftPlannerTest.CHEST);
        assertTrue(queue.isEmpty());
    }

    @Test
    @DisplayName("the queue holds eight orders and refuses the ninth")
    void jobLimit() {
        CraftQueue<Recipe> queue = new CraftQueue<>();
        for (int i = 0; i < 8; i++) {
            assertNotNull(queue.add(chest(1), 1, 8));
        }
        assertNull(queue.add(chest(1), 1, 8));
        assertTrue(queue.cancel(queue.jobs().get(0).id()));
        assertNotNull(queue.add(chest(1), 1, 8));
        assertEquals(8, queue.jobs().stream().map(CraftJob::id).distinct().count());
    }

    @Test
    @DisplayName("an order without progress is dropped after five minutes; progress restarts the wait")
    void timeout() {
        CraftQueue<Recipe> queue = new CraftQueue<>();
        queue.add(chest(1), 1, 8);
        assertEquals(0, queue.tick(TIMEOUT - 1, TIMEOUT));
        queue.crafted(queue.jobFor(CraftPlannerTest.PLANKS), CraftPlannerTest.PLANKS);
        assertEquals(0, queue.tick(TIMEOUT - 1, TIMEOUT));
        assertEquals(1, queue.tick(1, TIMEOUT));
        assertTrue(queue.isEmpty());
    }

    @Test
    @DisplayName("a machine's run is done when its items are back, oldest order first")
    void machineOutput() {
        Recipe smelt = Recipe.of("ingot", 1, Map.of("raw", 1));
        CraftQueue<Recipe> queue = new CraftQueue<>();
        CraftJob<Recipe> first = queue.add(CraftPlanner.plan("ingot", 2, Map.of(), List.of(smelt)), 2, 8);
        CraftJob<Recipe> second = queue.add(CraftPlanner.plan("ingot", 1, Map.of(), List.of(smelt)), 1, 8);
        for (int i = 0; i < 3; i++) {
            queue.sentToMachine(queue.jobFor(smelt), smelt);
        }
        assertNull(queue.jobFor(smelt));
        assertEquals(0, first.runsDone());
        queue.machineReturned("cobble", 5);
        queue.machineReturned("ingot", 1);
        assertEquals(1, first.runsDone());
        assertEquals(0, second.runsDone());
        queue.machineReturned("ingot", 64);
        assertTrue(queue.isEmpty());
    }
}
