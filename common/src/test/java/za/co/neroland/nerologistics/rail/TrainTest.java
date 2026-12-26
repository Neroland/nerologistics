package za.co.neroland.nerologistics.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerologistics.rail.TrainRun.Phase;

/** Routes, timetables, waiting at a break and what a train shows of its load. */
class TrainTest {

    private static final int WAIT = 2_400;
    private static final int SLOW = 2;

    /** Eleven blocks: five east, one up, then south. */
    private static List<BlockPos> path() {
        List<BlockPos> path = new ArrayList<>();
        for (int x = 0; x <= 4; x++) {
            path.add(new BlockPos(x, 64, 0));
        }
        for (int x = 5; x <= 6; x++) {
            path.add(new BlockPos(x, 65, 0));
        }
        for (int z = 1; z <= 4; z++) {
            path.add(new BlockPos(6, 65, z));
        }
        return path;
    }

    private static RailGraph track() {
        RailGraph graph = new RailGraph();
        List<BlockPos> path = path();
        for (BlockPos pos : path) {
            graph.put(pos, pos.getZ() > 0 ? TrackShape.NORTH_SOUTH : TrackShape.EAST_WEST);
        }
        graph.put(new BlockPos(4, 64, 0), TrackShape.ASCENDING_EAST);
        graph.put(new BlockPos(6, 65, 0), TrackShape.SOUTH_WEST);
        return graph;
    }

    private static TrainRun run() {
        return TrainRun.depart(7L, TrackRoute.of(path()), 1_000L, 100L);
    }

    @Test
    void aRouteKeepsOnlyItsCorners() {
        List<BlockPos> path = path();
        assertEquals(path, track().route(List.of(path.get(0)), List.of(path.get(10)), 100));
        TrackRoute route = TrackRoute.of(path);
        assertEquals(11, route.length());
        assertEquals(10, route.end());
        assertTrue(route.corners().size() <= 5, route.toString());
        for (int i = 0; i < path.size(); i++) {
            assertEquals(path.get(i), route.block(i));
            assertEquals(i, route.indexOf(path.get(i)));
        }
        assertEquals(path.get(10), route.block(99));
        assertEquals(-1, route.indexOf(new BlockPos(3, 64, 1)));
        assertEquals(route, TrackRoute.CODEC.parse(JsonOps.INSTANCE,
                TrackRoute.CODEC.encodeStart(JsonOps.INSTANCE, route).result().orElseThrow()).result().orElseThrow());
    }

    @Test
    void aTrainMovesSmoothlyOverCurvesAndSlopes() {
        TrackRoute route = TrackRoute.of(path());
        assertEquals(new Vec3(0.5D, 64.1875D, 0.5D), route.point(0.0D));
        assertEquals(new Vec3(6.5D, 65.1875D, 4.5D), route.point(10.0D));
        Vec3 last = route.point(0.0D);
        for (double d = 0.05D; d <= 10.0D; d += 0.05D) {
            Vec3 next = route.point(d);
            assertTrue(next.distanceTo(last) < 0.12D, "no jump at " + d);
            last = next;
        }
        assertEquals(route.point(10.0D), route.point(50.0D));
    }

    @Test
    void aWholeTrackRunsToTime() {
        TrainRun run = run();
        assertSame(run, run.recheck(track(), 1_010L, WAIT));
        assertEquals(1_100L, run.arrival(WAIT, SLOW));
        assertEquals(5.0D, run.distance(1_050L), 1.0E-6D);
        assertEquals(Phase.RUNNING, run.phase(1_099L, WAIT));
    }

    @Test
    void aTrainWaitsAtABreakThenItsCargoGoesOnByTimer() {
        RailGraph track = track();
        track.remove(path().get(7));
        TrainRun run = run().recheck(track, 1_010L, WAIT);
        assertEquals(7, run.gap());
        assertEquals(Phase.RUNNING, run.phase(1_030L, WAIT));
        assertEquals(Phase.WAITING, run.phase(1_060L, WAIT));
        assertEquals(6.0D, run.distance(2_000L), 1.0E-6D, "it stands on the last good block");
        assertEquals(Phase.BY_TIMER, run.phase(1_060L + WAIT, WAIT));
        assertEquals(1_060L + WAIT + 4 * SLOW, run.arrival(WAIT, SLOW), "the wait, then the rest at the old speed");
        assertSame(run, run.recheck(track(), 1_060L + WAIT, WAIT), "too late for a repair");
    }

    @Test
    void aRepairSendsAWaitingTrainOn() {
        RailGraph track = track();
        track.remove(path().get(7));
        TrainRun waiting = run().recheck(track, 1_010L, WAIT);
        TrainRun again = waiting.recheck(track(), 1_500L, WAIT);
        assertEquals(-1, again.gap());
        assertEquals(6.0D, again.distance(1_500L), 1.0E-6D, "it starts from where it stood");
        assertEquals(1_540L, again.arrival(WAIT, SLOW));
        assertEquals(7L, again.id());
        TrainRun early = waiting.recheck(track(), 1_020L, WAIT);
        assertEquals(1_100L, early.arrival(WAIT, SLOW), "mended before the train got there: no delay at all");
        track.put(path().get(7), TrackShape.NORTH_SOUTH);
        track.remove(path().get(9));
        TrainRun next = waiting.recheck(track, 1_500L, WAIT);
        assertEquals(9, next.gap(), "it runs on to the next break");
        assertEquals(8.0D, next.distance(9_000L), 1.0E-6D);
    }

    @Test
    void aBreakBehindTheTrainDoesNotStopIt() {
        RailGraph track = track();
        track.remove(path().get(1));
        TrainRun run = run();
        assertSame(run, run.recheck(track, 1_050L, WAIT));
    }

    @Test
    void aTrainIsSavedWithItsCargo() {
        TrainRun run = new TrainRun(-5L, TrackRoute.of(path()), 3, 50L, 90L, 8);
        assertEquals(run, TrainRun.CODEC.parse(JsonOps.INSTANCE,
                TrainRun.CODEC.encodeStart(JsonOps.INSTANCE, run).result().orElseThrow()).result().orElseThrow());
    }

    @Test
    void carsShowTheirLoad() {
        assertEquals(1, TrainHauls.cars(1));
        assertEquals(1, TrainHauls.cars(18));
        assertEquals(2, TrainHauls.cars(19));
        assertEquals(3, TrainHauls.cars(54));
        assertEquals(1, TrainHauls.crates(1, 0));
        assertEquals(6, TrainHauls.crates(54, 2));
        assertEquals(6, TrainHauls.crates(20, 0));
        assertEquals(1, TrainHauls.crates(20, 1));
        assertEquals(0, TrainHauls.crates(18, 1));
    }
}
