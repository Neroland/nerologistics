package za.co.neroland.nerologistics.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

/** Where the Track Gauge says a line is broken. */
class BrokenTrackTest {

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 64, z);
    }

    @Test
    void itPointsAtTheLooseEndNearestTheGoal() {
        RailGraph graph = new RailGraph();
        for (int x = 0; x < 20; x++) {
            graph.put(at(x, 0), TrackShape.EAST_WEST);
        }
        assertNull(graph.brokenAt(List.of(at(0, 0)), List.of(at(19, 0))));
        graph.remove(at(12, 0));
        assertEquals(at(11, 0), graph.brokenAt(List.of(at(0, 0)), List.of(at(19, 0))));
        // A dead-end branch farther from the goal is not the break.
        graph.put(at(5, 0), TrackShape.CROSS);
        graph.put(at(5, 1), TrackShape.NORTH_SOUTH);
        assertEquals(at(11, 0), graph.brokenAt(List.of(at(0, 0)), List.of(at(19, 0))));
    }
}
