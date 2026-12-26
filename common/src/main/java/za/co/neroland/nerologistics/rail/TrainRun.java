package za.co.neroland.nerologistics.rail;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One train's timetable: its route, the leg it is running and the first break ahead of it. The cargo itself stays in
 * the shipment queue, so a train is only ever a picture of it. Pure; ticks are overworld game time.
 *
 * @param id a random number that tells trains apart; it says nothing about any player
 * @param route the way along the track
 * @param from where on the route this leg began
 * @param fromTick when it began
 * @param endTick when the train reaches the end of the route if nothing is in the way
 * @param gap the first block it cannot reach, or -1 when the track is whole
 */
public record TrainRun(long id, TrackRoute route, int from, long fromTick, long endTick, int gap) {

    public static final Codec<TrainRun> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.LONG.fieldOf("id").forGetter(TrainRun::id),
            TrackRoute.CODEC.fieldOf("route").forGetter(TrainRun::route),
            Codec.INT.optionalFieldOf("from", 0).forGetter(TrainRun::from),
            Codec.LONG.fieldOf("from_tick").forGetter(TrainRun::fromTick),
            Codec.LONG.fieldOf("end_tick").forGetter(TrainRun::endTick),
            Codec.INT.optionalFieldOf("gap", -1).forGetter(TrainRun::gap)
    ).apply(inst, TrainRun::new));

    /** What a train is doing. */
    public enum Phase {
        RUNNING,
        /** Standing at a break, hoping for a repair. */
        WAITING,
        /** It waited long enough: the cargo is finishing its trip by timer and no train is drawn. */
        BY_TIMER
    }

    /** A train that leaves the start of {@code route} at {@code now} and takes {@code ticks}. */
    public static TrainRun depart(long id, TrackRoute route, long now, long ticks) {
        return new TrainRun(id, route, 0, now, now + Math.max(1L, ticks), -1);
    }

    private double free(long tick) {
        double whole = Math.max(1L, this.endTick - this.fromTick);
        return this.from + (this.route.end() - this.from) * Math.max(0L, tick - this.fromTick) / whole;
    }

    /** How far along the route the train is, in blocks; past the end once it has run in. */
    public double distance(long tick) {
        double free = free(tick);
        return this.gap < 0 ? free : Math.min(free, stop());
    }

    /** The last block before the break. */
    private int stop() {
        return Math.max(this.from, this.gap - 1);
    }

    /** When the train reaches the break and starts to wait. */
    private long stopTick() {
        int legs = this.route.end() - this.from;
        if (legs <= 0) {
            return this.fromTick;
        }
        long whole = Math.max(1L, this.endTick - this.fromTick);
        return this.fromTick + (whole * (stop() - this.from) + legs - 1) / legs;
    }

    public Phase phase(long tick, long waitTicks) {
        if (this.gap < 0 || tick < stopTick()) {
            return Phase.RUNNING;
        }
        return tick < stopTick() + waitTicks ? Phase.WAITING : Phase.BY_TIMER;
    }

    /**
     * When the cargo lands: at the end of the run, or, with a break ahead, after the wait and then the rest of the
     * way at {@code slowTicksPerBlock}.
     */
    public long arrival(long waitTicks, long slowTicksPerBlock) {
        if (this.gap < 0) {
            return this.endTick;
        }
        return stopTick() + waitTicks + (this.route.end() - stop()) * Math.max(1L, slowTicksPerBlock);
    }

    /**
     * The run after the track ahead changed: {@code track} is searched for the first break in front of the train. A
     * train that was waiting starts again from where it stands once the way is clear. Returns {@code this} when
     * nothing changed, and also once the cargo travels by timer.
     */
    public TrainRun recheck(TrackView track, long tick, long waitTicks) {
        Phase phase = phase(tick, waitTicks);
        if (phase == Phase.BY_TIMER) {
            return this;
        }
        int here = (int) Math.floor(distance(tick) + 1.0E-6D);
        int broken = firstBreak(track, Math.min(here, this.route.end()));
        if (broken == this.gap) {
            return this;
        }
        if (phase == Phase.RUNNING) {
            return new TrainRun(this.id, this.route, this.from, this.fromTick, this.endTick, broken);
        }
        int stop = stop();
        if (broken >= 0 && broken - 1 <= stop) {
            return this;
        }
        int legs = Math.max(1, this.route.end() - this.from);
        long whole = Math.max(1L, this.endTick - this.fromTick);
        long rest = Math.max(1L, (whole * (this.route.end() - stop) + legs - 1) / legs);
        return new TrainRun(this.id, this.route, stop, tick, tick + rest, broken);
    }

    private int firstBreak(TrackView track, int here) {
        for (int i = here; i < this.route.end(); i++) {
            if (!track.joined(this.route.block(i), this.route.block(i + 1))) {
                return i + 1;
            }
        }
        return -1;
    }
}
