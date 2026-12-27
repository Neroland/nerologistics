package za.co.neroland.nerologistics.freight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerologistics.rail.RailGraph;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrackShape;

/** Which stations colony freight picks: the rules of an ordinary haul. */
class FreightPlanTest {

    static BlockPos at(int x, int z) {
        return new BlockPos(x, 64, z);
    }

    /** A straight line of track along x. */
    static void lay(RailGraph graph, int from, int to, int z) {
        for (int x = from; x <= to; x++) {
            graph.put(at(x, z), TrackShape.EAST_WEST);
        }
    }

    static FreightPlan.Track track(RailGraph graph) {
        return new FreightPlan.Track() {
            @Override
            public List<BlockPos> beside(BlockPos station) {
                return Direction.Plane.HORIZONTAL.stream().map(station::relative)
                        .filter(pos -> graph.at(pos) != null).toList();
            }

            @Override
            public TrackRoute route(Collection<BlockPos> starts, Collection<BlockPos> goals) {
                List<BlockPos> path = graph.route(starts, goals, RailGraph.MAX_ROUTE);
                return path == null ? null : TrackRoute.of(path);
            }
        };
    }

    @Test
    void trackWinsEvenOverANearerStation() {
        RailGraph graph = new RailGraph();
        lay(graph, 1, 199, 0);
        FreightPlan plan = FreightPlan.between(Map.of(at(0, 0), ""), Map.of(at(200, 0), "", at(100, 5), ""),
                track(graph)).orElseThrow();
        assertEquals(at(200, 0), plan.to());
        assertEquals(198L, plan.ticks(), "one tick for each block of track");
        assertEquals(54, plan.maxStacks());
    }

    @Test
    void theShortestTrackOfSeveralLinesWins() {
        RailGraph graph = new RailGraph();
        lay(graph, 1, 299, 0);
        lay(graph, 1, 149, 10);
        FreightPlan plan = FreightPlan.between(Map.of(at(0, 0), "Ore", at(0, 10), "Food"),
                Map.of(at(300, 0), "ore", at(150, 10), "food"), track(graph)).orElseThrow();
        assertEquals(at(0, 10), plan.from());
        assertEquals(at(150, 10), plan.to());
    }

    @Test
    void withoutTrackItGoesByTimerToTheNearestStationInRange() {
        FreightPlan.Track none = track(new RailGraph());
        FreightPlan plan = FreightPlan.between(Map.of(at(0, 0), ""), Map.of(at(300, 0), "", at(100, 0), ""), none)
                .orElseThrow();
        assertEquals(at(100, 0), plan.to());
        assertTrue(plan.route().isEmpty());
        assertEquals(200L, plan.ticks());
        assertEquals(27, plan.maxStacks());
        assertTrue(FreightPlan.between(Map.of(at(0, 0), ""), Map.of(at(2_049, 0), ""), none).isEmpty());
    }

    @Test
    void theSendersLineDecides() {
        assertTrue(FreightPlan.joins("", "Ore"));
        assertTrue(FreightPlan.joins("ORE", "ore"));
        assertFalse(FreightPlan.joins("Ore", ""));
        RailGraph graph = new RailGraph();
        lay(graph, 1, 99, 0);
        assertTrue(FreightPlan.between(Map.of(at(0, 0), "Ore"), Map.of(at(100, 0), "Food"), track(graph)).isEmpty(),
                "track between two lines joins nothing");
    }
}
