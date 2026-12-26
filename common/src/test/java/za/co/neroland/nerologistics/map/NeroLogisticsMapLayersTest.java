package za.co.neroland.nerologistics.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerologistics.map.NeroLogisticsMapSource.Route;

/** Core's map-layer conformance fixture over NeroLogistics' two proximity layers, markers and flow lines. */
class NeroLogisticsMapLayersTest {

    static final ResourceKey<Level> OVERWORLD =
            ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("minecraft", "overworld"));
    static final ResourceKey<Level> NETHER =
            ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("minecraft", "the_nether"));
    static final UUID VIEWER = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-0000000000c3");

    /** Seeded registries; handed over unfiltered so the provider has to do the filtering. */
    static final class Seeded implements NeroLogisticsMapSource {
        final List<BlockPos> ports = new ArrayList<>();
        final List<BlockPos> stations = new ArrayList<>();
        final List<Route> hauls = new ArrayList<>();
        final List<Route> runs = new ArrayList<>();

        @Override
        public Collection<BlockPos> dronePorts(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
            return OVERWORLD.equals(dimension) ? ports : List.of();
        }

        @Override
        public Collection<BlockPos> trainStations(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
            return OVERWORLD.equals(dimension) ? stations : List.of();
        }

        @Override
        public Collection<Route> trainHauls(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
            return OVERWORLD.equals(dimension) ? hauls : List.of();
        }

        @Override
        public Collection<Route> droneRuns(@Nullable MinecraftServer server, ResourceKey<Level> dimension,
                BlockPos centre, int radius) {
            return OVERWORLD.equals(dimension) ? runs : List.of(); // unfiltered: the provider must filter
        }
    }

    static Route route(int fx, int fz, int tx, int tz) {
        return new Route(new BlockPos(fx, 64, fz), new BlockPos(tx, 64, tz));
    }

    static Seeded seeded() {
        Seeded s = new Seeded();
        s.ports.add(new BlockPos(20, 70, 10));
        s.ports.add(new BlockPos(-40, 64, 30));
        s.ports.add(new BlockPos(70, 64, 0));     // beyond 64 blocks
        s.stations.add(new BlockPos(0, 64, -50));
        s.stations.add(new BlockPos(3_000, 64, 0));
        s.hauls.add(route(0, -50, 10, -30));      // both ends near: drawn
        s.hauls.add(route(0, -50, 3_000, 0));     // far end out of reach: not drawn
        s.runs.add(route(20, 10, -40, 30));       // two drones on one run: drawn once
        s.runs.add(route(20, 10, -40, 30));
        s.runs.add(route(20, 10, 70, 0));         // target beyond 64 blocks: not drawn
        return s;
    }

    static MapViewer at(UUID who, int x, int z) {
        return MapViewer.forTest(who, null, OVERWORLD, new BlockPos(x, 64, z));
    }

    @Test
    void conforms() {
        MapLayerConformance.create(new NeroLogisticsMapLayers(seeded()))
                .viewers(at(VIEWER, 0, 0), at(STRANGER, 4, 0))
                .dimensions(OVERWORLD, NETHER)
                .bounds(MapBounds.around(0, 0, 512))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .expectEntitledSees(NeroLogisticsMapLayers.DRONE_PORTS, 3)
                .expectEntitledSees(NeroLogisticsMapLayers.TRAIN_STATIONS, 2)
                .verify();
    }

    @Test
    void reachIsMeasuredFromTheViewerNotTheBounds() {
        MapViewer viewer = at(VIEWER, 0, 0);
        assertEquals(true, NeroLogisticsMapLayers.inReach(viewer, OVERWORLD, new BlockPos(0, 64, -50)));
        assertEquals(false, NeroLogisticsMapLayers.inReach(viewer, OVERWORLD, new BlockPos(3_000, 64, 0)),
                "a station 3 000 blocks away is out of reach however the map is panned");
        assertEquals(false, NeroLogisticsMapLayers.inReach(viewer, OVERWORLD, new BlockPos(70, 64, 0)));
    }

    @Test
    void routesUnderWayAreDirectedFlowingLinesWithBothEndsInReach() {
        MapLayerRegistry.register(new NeroLogisticsMapLayers(seeded()));
        MapQueryResult r = MapLayerRegistry.query("nerologistics", at(VIEWER, 0, 0), OVERWORLD,
                MapBounds.around(0, 0, 4_096));
        List<String> ids = new ArrayList<>();
        for (MapLine line : r.lines()) {
            ids.add(line.layer().getPath() + "/" + line.id());
            assertTrue(line.directed(), "a haul or run goes from its origin to its destination");
            assertEquals(MapFlow.FLOWING, line.flow(), "a route is only held while something moves along it");
            assertEquals(2, line.points());
        }
        assertEquals(List.of("train_stations/haul.0.64.-50/10.64.-30", "drone_ports/run.20.64.10/-40.64.30"), ids,
                "one line per distinct route; a route with a far end is not drawn");
        MapLine haul = r.lines().get(0);
        assertEquals(List.of(0, -50, 10, -30), List.of(haul.x(0), haul.z(0), haul.x(1), haul.z(1)));

        MapQueryResult offline = MapLayerRegistry.query("nerologistics",
                MapViewer.forTest(VIEWER, null, null, null), OVERWORLD, MapBounds.around(0, 0, 4_096));
        assertEquals(List.of(), offline.lines(), "nothing while offline");
        MapQueryResult far = MapLayerRegistry.query("nerologistics", at(VIEWER, 2_000, 2_000), OVERWORLD,
                MapBounds.around(0, 0, 4_096));
        assertEquals(List.of(), far.lines(), "reach is measured from the viewer, not the map bounds");
    }

    @Test
    void lineRule() {
        MapViewer viewer = at(VIEWER, 0, 0);
        assertTrue(NeroLogisticsMapLayers.lineShown(viewer, OVERWORLD, route(0, -50, 10, -30)));
        assertFalse(NeroLogisticsMapLayers.lineShown(viewer, OVERWORLD, route(0, -50, 3_000, 0)),
                "the far end would point past the proximity radius");
        assertFalse(NeroLogisticsMapLayers.lineShown(viewer, OVERWORLD, route(3_000, 0, 0, -50)),
                "the origin too");
        assertFalse(NeroLogisticsMapLayers.lineShown(viewer, NETHER, route(0, -50, 10, -30)),
                "another dimension");
        assertFalse(NeroLogisticsMapLayers.lineShown(viewer, OVERWORLD, route(5, 5, 5, 5)), "a route to itself");
        assertFalse(NeroLogisticsMapLayers.lineShown(MapViewer.forTest(VIEWER, null, null, null), OVERWORLD,
                route(0, -50, 10, -30)), "an offline viewer");
        assertFalse(NeroLogisticsMapLayers.lineShown(viewer, OVERWORLD, null));
        assertEquals("haul.0.64.-50/10.64.-30", NeroLogisticsMapLayers.lineId("haul.", route(0, -50, 10, -30)));
    }

    @Test
    void aTrainOnTrackIsDrawnAlongItsCornersAndStallsAtABreak() {
        BlockPos from = new BlockPos(0, 64, -50);
        BlockPos to = new BlockPos(10, 64, -30);
        List<BlockPos> corners = List.of(new BlockPos(1, 64, -50), new BlockPos(10, 64, -50), new BlockPos(10, 64, -31));
        assertEquals(List.of(from, corners.get(0), corners.get(1), corners.get(2), to),
                NeroLogisticsMapLayers.points(new Route(from, to, corners, false)));
        assertEquals(List.of(from, to), NeroLogisticsMapLayers.points(new Route(from, to)));
        List<BlockPos> many = new ArrayList<>();
        for (int i = 0; i < 3 * MapLine.MAX_POINTS; i++) {
            many.add(new BlockPos(i / 2, 64, (i + 1) / 2));
        }
        List<BlockPos> thinned = NeroLogisticsMapLayers.points(new Route(from, to, many, false));
        assertEquals(MapLine.MAX_POINTS, thinned.size());
        assertEquals(many.get(many.size() - 1), thinned.get(thinned.size() - 2), "both ends are kept");

        assertEquals(MapFlow.FLOWING, NeroLogisticsMapLayers.line("a", NeroLogisticsMapLayers.TRAIN_STATIONS, OVERWORLD,
                new Route(from, to, corners, false), "x").flow());
        assertEquals(MapFlow.STALLED, NeroLogisticsMapLayers.line("a", NeroLogisticsMapLayers.TRAIN_STATIONS, OVERWORLD,
                new Route(from, to, corners, true), "x").flow());
    }

    @Test
    void trackThatLeavesTheReachIsDrawnStraight() {
        Seeded s = new Seeded();
        s.hauls.add(new Route(new BlockPos(0, 64, -50), new BlockPos(10, 64, -30),
                List.of(new BlockPos(0, 64, -40), new BlockPos(500, 64, -40)), false));
        List<MapLine> lines = new ArrayList<>();
        NeroLogisticsMapLayers layers = new NeroLogisticsMapLayers(s);
        MapLayerRegistry.register(layers);
        lines.addAll(MapLayerRegistry.query("nerologistics", at(VIEWER, 0, 0), OVERWORLD,
                MapBounds.around(0, 0, 4_096)).lines());
        assertEquals(1, lines.size());
        assertEquals(2, lines.get(0).points(), "no corner past the proximity radius is given away");
    }
}
