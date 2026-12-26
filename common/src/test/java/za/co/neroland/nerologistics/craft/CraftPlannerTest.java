package za.co.neroland.nerologistics.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The order planner on plain strings: what it makes, in which order, and what it reports as missing. */
class CraftPlannerTest {

    record Recipe(Map<String, Integer> inputs, String output, int outputCount, Map<String, Integer> returned)
            implements CraftRecipe<String> {
        static Recipe of(String output, int count, Map<String, Integer> inputs) {
            return new Recipe(inputs, output, count, Map.of());
        }
    }

    static final Recipe PLANKS = Recipe.of("planks", 4, Map.of("log", 1));
    static final Recipe STICKS = Recipe.of("stick", 4, Map.of("planks", 2));
    static final Recipe CHEST = Recipe.of("chest", 1, Map.of("planks", 8));

    private static List<String> steps(CraftPlan<String, Recipe> plan) {
        return plan.steps().stream().map(step -> step.recipe().output() + " x" + step.runs()).toList();
    }

    @Test
    @DisplayName("a chest from logs: 8 planks from 2 logs, then 1 chest")
    void chestFromLogs() {
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("chest", 1, Map.of("log", 2L), List.of(CHEST, PLANKS));
        assertEquals(List.of("planks x2", "chest x1"), steps(plan));
        assertTrue(plan.complete());
        assertEquals(3, plan.totalRuns());
    }

    @Test
    @DisplayName("stock of a part is used before making more, but stock of the ordered item is not")
    void usesStockOfPartsOnly() {
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("chest", 1, Map.of("planks", 5L, "log", 9L, "chest", 3L),
                List.of(CHEST, PLANKS));
        assertEquals(List.of("planks x1", "chest x1"), steps(plan));
    }

    @Test
    @DisplayName("a missing input is listed and the plan above it is still complete")
    void missingInput() {
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("chest", 2, Map.of("log", 1L), List.of(CHEST, PLANKS));
        assertEquals(List.of("planks x4", "chest x2"), steps(plan));
        assertEquals(Map.of("log", 3L), plan.missing());
        assertFalse(plan.tooLarge());
    }

    @Test
    @DisplayName("surplus of one step feeds the next one")
    void surplusIsReused() {
        Recipe sign = Recipe.of("sign", 1, Map.of("stick", 1));
        Recipe post = new Recipe(new java.util.LinkedHashMap<>(Map.of("sign", 1, "stick", 3)), "post", 1, Map.of());
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("post", 1, Map.of("planks", 2L), List.of(post, sign, STICKS));
        assertTrue(plan.complete(), () -> plan.missing().toString());
        assertEquals(1, plan.steps().stream().filter(step -> step.recipe() == STICKS).findFirst().orElseThrow().runs());
    }

    @Test
    @DisplayName("recipes that need each other end as a missing item, not a loop")
    void cycles() {
        Recipe ingot = Recipe.of("ingot", 9, Map.of("block", 1));
        Recipe block = Recipe.of("block", 1, Map.of("ingot", 9));
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("block", 1, Map.of(), List.of(ingot, block));
        assertEquals(Map.of("block", 1L), plan.missing());
        CraftPlan<String, Recipe> stocked = CraftPlanner.plan("block", 1, Map.of("ingot", 9L), List.of(ingot, block));
        assertEquals(List.of("block x1"), steps(stocked));
        assertTrue(stocked.complete());
    }

    @Test
    @DisplayName("of two recipes for one item, the one storage can supply wins")
    void picksTheRecipeStorageCanSupply() {
        Recipe birch = Recipe.of("planks", 4, Map.of("birch", 1));
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("chest", 1, Map.of("birch", 2L),
                List.of(CHEST, PLANKS, birch));
        assertTrue(plan.complete());
        assertEquals(birch, plan.steps().get(0).recipe());
        CraftPlan<String, Recipe> neither = CraftPlanner.plan("chest", 1, Map.of(), List.of(CHEST, PLANKS, birch));
        assertEquals(Map.of("log", 2L), neither.missing());
    }

    @Test
    @DisplayName("an item that comes back is needed once, and an emptied one is free for the next step")
    void returnedItems() {
        Recipe dye = new Recipe(Map.of("mould", 1, "clay", 1), "tile", 1, Map.of("mould", 1));
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("tile", 64, Map.of("mould", 1L, "clay", 64L), List.of(dye));
        assertTrue(plan.complete());

        Recipe cake = new Recipe(Map.of("milk", 3), "cake", 1, Map.of("bucket", 3));
        Map<String, Integer> inputs = new java.util.LinkedHashMap<>();
        inputs.put("cake", 1);
        inputs.put("bucket", 2);
        Recipe party = new Recipe(inputs, "party", 1, Map.of());
        assertTrue(CraftPlanner.plan("party", 1, Map.of("milk", 3L), List.of(party, cake)).complete());
    }

    @Test
    @DisplayName("eight levels are planned and a ninth is reported as too large")
    void depthLimit() {
        List<Recipe> chain = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            chain.add(Recipe.of("p" + i, 1, Map.of("p" + (i + 1), 1)));
        }
        CraftPlan<String, Recipe> eight = CraftPlanner.plan("p1", 1, Map.of("p9", 1L), chain);
        assertTrue(eight.complete());
        assertEquals(8, eight.steps().size());
        CraftPlan<String, Recipe> nine = CraftPlanner.plan("p0", 1, Map.of("p9", 1L), chain);
        assertTrue(nine.tooLarge());
        assertEquals(Map.of("p8", 1L), nine.missing());
    }

    @Test
    @DisplayName("a plan stops at 256 steps")
    void stepLimit() {
        List<Recipe> recipes = new ArrayList<>();
        Map<String, Integer> all = new java.util.LinkedHashMap<>();
        for (int i = 0; i < 300; i++) {
            all.put("part" + i, 1);
            recipes.add(Recipe.of("part" + i, 1, Map.of("ore", 1)));
        }
        recipes.add(Recipe.of("machine", 1, all));
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("machine", 1, Map.of("ore", 999L), recipes);
        assertTrue(plan.tooLarge());
        assertTrue(plan.steps().size() <= CraftPlanner.MAX_STEPS);
    }

    @Test
    @DisplayName("many recipes for every item stay inside the work limit")
    void boundedWork() {
        List<Recipe> recipes = new ArrayList<>();
        for (int level = 0; level < 8; level++) {
            for (int variant = 0; variant < 9; variant++) {
                recipes.add(Recipe.of("l" + level, 1, Map.of("l" + (level + 1), 1, "gone" + variant, 1)));
            }
        }
        CraftPlan<String, Recipe> plan = CraftPlanner.plan("l0", 1, Map.of(), recipes);
        assertFalse(plan.complete());
        assertTrue(plan.tooLarge());
    }

    @Test
    @DisplayName("hundreds of recipes for one item count towards the work limit one by one")
    void boundedWorkAcrossAlternatives() {
        List<Recipe> recipes = new ArrayList<>();
        for (int level = 0; level < 3; level++) {
            for (int variant = 0; variant < 300; variant++) {
                recipes.add(Recipe.of("l" + level, 1,
                        Map.of("l" + (level + 1), 1, "gone" + level + "x" + variant, 1)));
            }
        }
        // Without the limit this is 27 million tries.
        CraftPlan<String, Recipe> plan = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> CraftPlanner.plan("l0", 1, Map.of(), recipes));
        assertTrue(plan.tooLarge());
    }
}
