package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.List;

/**
 * One accepted order: the steps still to run and how long it has made no progress. It records items and
 * counts only, never who asked.
 *
 * @param <R> the recipe type; needs value equality, because a job finds its step by recipe
 */
public final class CraftJob<R extends CraftRecipe<?>> {

    /** One step's progress. */
    public static final class StepState<R> {
        private final R recipe;
        /** Runs not started yet. */
        private long toStart;
        /** Items of the output a machine still owes this step. */
        private long owed;

        public StepState(R recipe, long toStart, long owed) {
            this.recipe = recipe;
            this.toStart = Math.max(0, toStart);
            this.owed = Math.max(0, owed);
        }

        public R recipe() {
            return this.recipe;
        }

        public long toStart() {
            return this.toStart;
        }

        public long owed() {
            return this.owed;
        }

        boolean done() {
            return this.toStart == 0 && this.owed == 0;
        }
    }

    private final int id;
    private final R target;
    private final long amount;
    private final long totalRuns;
    private final List<StepState<R>> steps;
    private int waited;

    public CraftJob(int id, R target, long amount, long totalRuns, List<StepState<R>> steps, int waited) {
        this.id = id;
        this.target = target;
        this.amount = amount;
        this.totalRuns = Math.max(1, totalRuns);
        this.steps = new ArrayList<>(steps);
        this.waited = Math.max(0, waited);
    }

    /** A new job for {@code plan}, whose last step makes the ordered item. */
    static <K, R extends CraftRecipe<K>> CraftJob<R> of(int id, long amount, CraftPlan<K, R> plan) {
        List<StepState<R>> steps = new ArrayList<>(plan.steps().size());
        for (CraftPlan.Step<R> step : plan.steps()) {
            steps.add(new StepState<>(step.recipe(), step.runs(), 0));
        }
        R target = plan.steps().get(plan.steps().size() - 1).recipe();
        return new CraftJob<>(id, target, amount, plan.totalRuns(), steps, 0);
    }

    public int id() {
        return this.id;
    }

    /** The recipe that makes the ordered item. */
    public R target() {
        return this.target;
    }

    public long amount() {
        return this.amount;
    }

    public long totalRuns() {
        return this.totalRuns;
    }

    public List<StepState<R>> steps() {
        return List.copyOf(this.steps);
    }

    /** Ticks since the last progress. */
    public int waited() {
        return this.waited;
    }

    /** Runs that are finished; a machine's run counts once its items are back. */
    public long runsDone() {
        long open = 0;
        for (StepState<R> step : this.steps) {
            int perRun = Math.max(1, step.recipe.outputCount());
            open += step.toStart + (step.owed + perRun - 1) / perRun;
        }
        return Math.max(0, this.totalRuns - open);
    }

    public boolean done() {
        for (StepState<R> step : this.steps) {
            if (!step.done()) {
                return false;
            }
        }
        return true;
    }

    void addWait(int ticks) {
        this.waited += ticks;
    }

    private StepState<R> find(R recipe) {
        for (StepState<R> step : this.steps) {
            if (step.recipe.equals(recipe)) {
                return step;
            }
        }
        return null;
    }

    boolean wants(R recipe) {
        StepState<R> step = find(recipe);
        return step != null && step.toStart > 0;
    }

    void crafted(R recipe) {
        StepState<R> step = find(recipe);
        if (step != null && step.toStart > 0) {
            step.toStart--;
            this.waited = 0;
        }
    }

    void sentToMachine(R recipe) {
        StepState<R> step = find(recipe);
        if (step != null && step.toStart > 0) {
            step.toStart--;
            step.owed += recipe.outputCount();
            this.waited = 0;
        }
    }

    /** Books machine output against this job. @return how many items it was owed */
    long machineReturned(Object output, long items) {
        long booked = 0;
        for (StepState<R> step : this.steps) {
            if (step.owed > 0 && step.recipe.output().equals(output) && booked < items) {
                long part = Math.min(step.owed, items - booked);
                step.owed -= part;
                booked += part;
                this.waited = 0;
            }
        }
        return booked;
    }
}
