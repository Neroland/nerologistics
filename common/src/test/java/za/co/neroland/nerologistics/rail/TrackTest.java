package za.co.neroland.nerologistics.rail;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import org.junit.jupiter.api.Test;

/** How track shapes itself, joins up, is searched and is saved. */
class TrackTest {

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    /** Lays pieces the way a player does: each new one picks its shape, then its loose neighbours bend to it. */
    private static RailGraph lay(Direction facing, BlockPos... pieces) {
        RailGraph graph = new RailGraph();
        for (BlockPos pos : pieces) {
            graph.put(pos, TrackLayout.choose(graph, pos, facing));
            TrackShape shape = graph.at(pos);
            assertNotNull(shape);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!shape.opens(side)) {
                    continue;
                }
                BlockPos beside = pos.relative(side);
                BlockPos there = shape.climbs(side) ? beside.above()
                        : graph.at(beside) != null ? beside : beside.below();
                if (graph.next(pos, side) == null && graph.at(there) != null) {
                    TrackShape bent = TrackLayout.bent(graph, there, side.getOpposite(), there.getY() < pos.getY());
                    if (bent != null) {
                        graph.put(there, bent);
                    }
                }
            }
        }
        return graph;
    }

    private static RailGraph line(int length) {
        RailGraph graph = new RailGraph();
        for (int x = 0; x < length; x++) {
            graph.put(at(x, 64, 0), TrackShape.EAST_WEST);
        }
        return graph;
    }

    @Test
    void everyShapeOpensOnTwoSidesAndTurnsCleanly() {
        for (TrackShape shape : TrackShape.values()) {
            long open = Direction.Plane.HORIZONTAL.stream().filter(shape::opens).count();
            assertEquals(shape == TrackShape.CROSS ? 4 : 2, open, shape.getSerializedName());
            assertFalse(shape.opens(Direction.UP));
            TrackShape turned = shape;
            for (int i = 0; i < 4; i++) {
                turned = turned.rotate(Rotation.CLOCKWISE_90);
            }
            // A level straight turned twice is itself; everything comes back after four turns.
            assertEquals(shape, turned);
            assertEquals(shape, shape.mirror(Mirror.FRONT_BACK).mirror(Mirror.FRONT_BACK));
            assertEquals(shape, TrackShape.byOrdinal(shape.ordinal()));
        }
        assertEquals(TrackShape.SOUTH_EAST, TrackShape.NORTH_EAST.rotate(Rotation.CLOCKWISE_90));
        assertEquals(TrackShape.ASCENDING_EAST, TrackShape.ASCENDING_NORTH.rotate(Rotation.CLOCKWISE_90));
        assertNull(TrackShape.byOrdinal(-1));
        assertNull(TrackShape.byOrdinal(99));
    }

    @Test
    void trackCurvesByItself() {
        RailGraph graph = lay(Direction.EAST, at(0, 64, 0), at(1, 64, 0), at(2, 64, 0), at(2, 64, 1), at(2, 64, 2));
        assertEquals(TrackShape.EAST_WEST, graph.at(at(1, 64, 0)));
        assertEquals(TrackShape.SOUTH_WEST, graph.at(at(2, 64, 0)), "the corner bends to the piece laid beside it");
        assertEquals(TrackShape.NORTH_SOUTH, graph.at(at(2, 64, 1)));
        assertEquals(5, graph.reachable(List.of(at(0, 64, 0))).size());
    }

    @Test
    void trackClimbsByItself() {
        RailGraph up = lay(Direction.EAST, at(0, 64, 0), at(1, 64, 0), at(2, 65, 0), at(3, 65, 0));
        assertEquals(TrackShape.ASCENDING_EAST, up.at(at(1, 64, 0)), "the lower piece becomes the slope");
        assertEquals(TrackShape.EAST_WEST, up.at(at(2, 65, 0)));
        assertEquals(4, up.reachable(List.of(at(0, 64, 0))).size());
        RailGraph down = lay(Direction.EAST, at(0, 65, 0), at(1, 64, 0), at(2, 64, 0));
        assertEquals(TrackShape.ASCENDING_WEST, down.at(at(1, 64, 0)));
        assertEquals(3, down.reachable(List.of(at(0, 65, 0))).size());
    }

    @Test
    void aFinishedLineIsNotBentByTrackBesideIt() {
        RailGraph graph = lay(Direction.EAST, at(0, 64, 0), at(1, 64, 0), at(2, 64, 0), at(1, 64, 1));
        assertEquals(TrackShape.EAST_WEST, graph.at(at(1, 64, 0)));
        assertEquals(1, graph.reachable(List.of(at(1, 64, 1))).size());
    }

    @Test
    void junctionsBranchAndTheShortestWayWins() {
        RailGraph graph = line(5);
        graph.put(at(2, 64, 0), TrackShape.CROSS);
        graph.put(at(2, 64, 1), TrackShape.NORTH_SOUTH);
        graph.put(at(2, 64, 2), TrackShape.NORTH_SOUTH);
        assertEquals(7, graph.reachable(List.of(at(0, 64, 0))).size());
        assertEquals(List.of(at(0, 64, 0), at(1, 64, 0), at(2, 64, 0), at(2, 64, 1), at(2, 64, 2)),
                graph.route(List.of(at(0, 64, 0)), List.of(at(2, 64, 2)), 100));
        assertEquals(5, graph.route(List.of(at(0, 64, 0)), List.of(at(4, 64, 0), at(2, 64, 2)), 100).size());
        assertNull(graph.route(List.of(at(0, 64, 0)), List.of(at(4, 64, 0)), 4), "longer than allowed");
        assertNull(graph.route(List.of(at(0, 64, 0)), List.of(at(9, 64, 9)), 100));
        assertFalse(graph.looseEnd(at(2, 64, 0)), "the spare side of a junction is not a break");
        assertTrue(graph.looseEnd(at(4, 64, 0)));
    }

    @Test
    void theMapOfTrackIsSavedAsRuns() {
        RailGraph graph = line(1_000);
        graph.put(at(500, 64, 0), TrackShape.CROSS);
        graph.put(at(500, 64, 1), TrackShape.NORTH_EAST);
        graph.put(at(-1, 63, 0), TrackShape.ASCENDING_EAST);
        graph.put(at(-2, 62, 0), TrackShape.ASCENDING_EAST);
        graph.put(at(-300, -40, -7), TrackShape.ASCENDING_NORTH);
        graph.put(at(-300, -39, -8), TrackShape.ASCENDING_NORTH);
        long[] runs = graph.encode();
        assertEquals(2 * 6, runs.length, "two halves of the line, junction, curve and two climbs");
        RailGraph read = RailGraph.decode(runs);
        assertEquals(graph.pieces(), read.pieces());
        assertArrayEquals(runs, read.encode());
        assertEquals(0, RailGraph.decode(new long[] {0L, 1L << 8 | 200, 5L}).size(), "unknown shapes are skipped");
    }

    @Test
    void oneDimensionHoldsALimitedAmountOfTrack() {
        long tooLong = (long) RailGraph.MAX_TRACK + 500L;
        RailGraph graph = RailGraph.decode(
                new long[] {at(0, 64, 0).asLong(), tooLong << 8 | TrackShape.EAST_WEST.ordinal()});
        assertEquals(RailGraph.MAX_TRACK, graph.size());
        assertTrue(graph.isFull());
        assertFalse(graph.put(at(0, 70, 0), TrackShape.CROSS));
        assertTrue(graph.put(at(0, 64, 0), TrackShape.CROSS), "a known piece may still change shape");
        int version = graph.version();
        assertTrue(graph.remove(at(0, 64, 0)));
        assertFalse(graph.remove(at(0, 64, 0)));
        assertEquals(version + 1, graph.version());
    }
}
