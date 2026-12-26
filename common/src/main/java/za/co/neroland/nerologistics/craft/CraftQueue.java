package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The orders of one network, oldest first. Crafters and Machine Links ask it whether a recipe is wanted
 * ({@link #jobFor}), then report what they did. An order that makes no progress for the timeout is dropped;
 * whatever it already made is in storage and stays there.
 */
public final class CraftQueue<R extends CraftRecipe<?>> {

    private final List<CraftJob<R>> jobs = new ArrayList<>();
    private int nextId = 1;

    /** Adds an order for {@code plan}. @return the new job, or {@code null} when the queue is full or the plan is empty */
    public <K, P extends CraftRecipe<K>> CraftJob<R> add(CraftPlan<K, P> plan, long amount, int maxJobs) {
        if (this.jobs.size() >= maxJobs || plan.steps().isEmpty()) {
            return null;
        }
        @SuppressWarnings("unchecked") // P is R at every call site; the wildcard in R only hides the key type
        CraftJob<R> job = (CraftJob<R>) (CraftJob<?>) CraftJob.of(this.nextId, amount, plan);
        this.nextId = this.nextId == Integer.MAX_VALUE ? 1 : this.nextId + 1;
        this.jobs.add(job);
        return job;
    }

    public List<CraftJob<R>> jobs() {
        return List.copyOf(this.jobs);
    }

    public boolean isEmpty() {
        return this.jobs.isEmpty();
    }

    /** Replaces everything with saved orders. */
    public void restore(List<CraftJob<R>> saved) {
        this.jobs.clear();
        this.jobs.addAll(saved);
        this.nextId = 1;
        for (CraftJob<R> job : saved) {
            this.nextId = Math.max(this.nextId, job.id() + 1);
        }
    }

    public boolean cancel(int id) {
        return this.jobs.removeIf(job -> job.id() == id);
    }

    /** The oldest order that still has to start {@code recipe}, or {@code null}. */
    public CraftJob<R> jobFor(R recipe) {
        for (CraftJob<R> job : this.jobs) {
            if (job.wants(recipe)) {
                return job;
            }
        }
        return null;
    }

    /** A crafter finished one run. */
    public void crafted(CraftJob<R> job, R recipe) {
        job.crafted(recipe);
        removeDone();
    }

    /** One run's items went into a machine. */
    public void sentToMachine(CraftJob<R> job, R recipe) {
        job.sentToMachine(recipe);
    }

    /** A machine gave back {@code items} of {@code output}; the oldest orders are served first. */
    public void machineReturned(Object output, long items) {
        long left = items;
        for (CraftJob<R> job : this.jobs) {
            if (left <= 0) {
                break;
            }
            left -= job.machineReturned(output, left);
        }
        removeDone();
    }

    /** Lets time pass. @return how many orders were dropped for making no progress */
    public int tick(int ticks, int timeout) {
        int dropped = 0;
        for (Iterator<CraftJob<R>> it = this.jobs.iterator(); it.hasNext();) {
            CraftJob<R> job = it.next();
            job.addWait(ticks);
            if (job.waited() >= timeout) {
                it.remove();
                dropped++;
            }
        }
        return dropped;
    }

    private void removeDone() {
        this.jobs.removeIf(CraftJob::done);
    }
}
