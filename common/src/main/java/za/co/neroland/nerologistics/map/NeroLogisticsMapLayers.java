package za.co.neroland.nerologistics.map;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerologistics.NeroLogisticsCommon;

/**
 * NeroLogistics' layers for Neroland Core's map API (NeroMaps and the companion app draw them; NeroLogistics
 * draws nothing). NeroLogistics records no owner for anything, so both layers are PROXIMITY: drone ports and
 * train stations within 64 blocks of the online viewer's own position, in the viewer's dimension. No name,
 * mode or drone count is attached (a port's name is free text a player typed). Networks, drive bays and rocket
 * flights are deliberately not layers: a drive bay is where a base keeps its storage, and a flight points at
 * a distant destination pad.
 *
 * <p>Flow lines (Core 1.27.0): a train haul in transit is a directed line on the train-station layer, from its
 * load station to its unload station; a drone run under way is a directed line on the drone-port layer, from
 * the drone's home port or hub to its target. Both are {@link MapFlow#FLOWING}, because NeroLogistics only holds a
 * route while something moves along it; a Freight Train standing at broken track is {@link MapFlow#STALLED}. A line is drawn only when BOTH ends are within
 * {@link #NEAR} blocks of the online viewer, so it never points at anything farther away than a marker would
 * show. A haul on Freight Track follows the corners of its track, as long as all of them are in reach; every other
 * haul and every drone run is a straight line.
 */
public final class NeroLogisticsMapLayers implements MapLayerProvider {

    public static final Identifier DRONE_PORTS = id("drone_ports");
    public static final Identifier TRAIN_STATIONS = id("train_stations");

    /** Proximity radius for player-built things (rule G4). */
    static final int NEAR = MapLayerInfo.BUILT_PROXIMITY;

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.proximityBuilt(DRONE_PORTS, "map.layer.nerologistics.drone_ports", id("drone_port")),
            MapLayerInfo.proximityBuilt(TRAIN_STATIONS, "map.layer.nerologistics.train_stations",
                    id("train_station")));

    private final NeroLogisticsMapSource source;

    public NeroLogisticsMapLayers() {
        this(new ServerMapSource());
    }

    /** For tests: the same rules over a seeded source. */
    public NeroLogisticsMapLayers(NeroLogisticsMapSource source) {
        this.source = source;
    }

    /** Registers the provider with Core. A failure is logged and never takes the mod down. */
    public static void register() {
        try {
            MapLayerRegistry.register(new NeroLogisticsMapLayers());
        } catch (RuntimeException e) {
            NeroLogisticsCommon.LOGGER.warn("[NeroLogistics] map layers not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroLogisticsCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (!viewer.online() || !viewer.dimension().map(dimension::equals).orElse(false)) {
            return; // proximity only: nothing offline or for another dimension
        }
        emit(viewer, dimension, this.source.dronePorts(viewer.server(), dimension), DRONE_PORTS, "port.",
                "map.marker.nerologistics.drone_port", sink);
        emit(viewer, dimension, this.source.trainStations(viewer.server(), dimension), TRAIN_STATIONS,
                "station.", "map.marker.nerologistics.train_station", sink);
        BlockPos at = viewer.position().orElse(null);
        if (at == null) {
            return;
        }
        lines(viewer, dimension, this.source.trainHauls(viewer.server(), dimension), TRAIN_STATIONS, "haul.",
                "map.line.nerologistics.train_haul", sink);
        lines(viewer, dimension, this.source.droneRuns(viewer.server(), dimension, at, NEAR), DRONE_PORTS,
                "run.", "map.line.nerologistics.drone_run", sink);
    }

    /** One line per distinct route whose two ends are both in reach; several drones on one run draw once. */
    private static void lines(MapViewer viewer, ResourceKey<Level> dimension,
            Collection<NeroLogisticsMapSource.Route> routes, Identifier layer, String prefix, String labelKey,
            MapLayerSink sink) {
        Set<String> drawn = new LinkedHashSet<>();
        for (NeroLogisticsMapSource.Route route : routes) {
            if (sink.isFull(layer)) {
                return;
            }
            if (!lineShown(viewer, dimension, route)) {
                continue;
            }
            String id = lineId(prefix, route);
            if (drawn.add(id)) {
                boolean near = route.corners().stream().allMatch(at -> inReach(viewer, dimension, at));
                sink.line(line(id, layer, dimension, near ? route
                        : new NeroLogisticsMapSource.Route(route.from(), route.to(), List.of(), route.stalled()),
                        labelKey));
            }
        }
    }

    /**
     * Whether a route is drawn for {@code viewer}: both its ends are in reach ({@link #inReach}) and it is not a
     * route from a block to itself. Pure.
     */
    static boolean lineShown(MapViewer viewer, ResourceKey<Level> dimension, NeroLogisticsMapSource.Route route) {
        return route != null && !route.from().equals(route.to()) && inReach(viewer, dimension, route.from())
                && inReach(viewer, dimension, route.to());
    }

    /** A route's stable id: {@code <prefix><from x.y.z>/<to x.y.z>}. Positions only, never a person. Pure. */
    static String lineId(String prefix, NeroLogisticsMapSource.Route route) {
        BlockPos f = route.from();
        BlockPos t = route.to();
        return prefix + f.getX() + "." + f.getY() + "." + f.getZ() + "/" + t.getX() + "." + t.getY() + "." + t.getZ();
    }

    /** The points of a route's line: its ends and, evenly thinned to what a line can hold, its corners. Pure. */
    static List<BlockPos> points(NeroLogisticsMapSource.Route route) {
        List<BlockPos> corners = route.corners();
        int room = MapLine.MAX_POINTS - 2;
        int kept = Math.min(room, corners.size());
        List<BlockPos> out = new ArrayList<>(kept + 2);
        out.add(route.from());
        for (int i = 0; i < kept; i++) {
            BlockPos corner = corners.get(kept < 2 ? 0 : (int) ((long) i * (corners.size() - 1) / (kept - 1)));
            BlockPos last = out.get(out.size() - 1);
            if (corner.getX() != last.getX() || corner.getZ() != last.getZ()) {
                out.add(corner);
            }
        }
        out.add(route.to());
        return out;
    }

    static MapLine line(String id, Identifier layer, ResourceKey<Level> dimension,
            NeroLogisticsMapSource.Route route, String labelKey) {
        MapLine.Builder line = MapLine.builder(id, layer, dimension)
                .directed(true)
                .flow(route.stalled() ? MapFlow.STALLED : MapFlow.FLOWING)
                .label(MapLabel.translatable(labelKey));
        for (BlockPos point : points(route)) {
            line.point(point.getX(), point.getZ());
        }
        return line.build();
    }

    private static void emit(MapViewer viewer, ResourceKey<Level> dimension, Collection<BlockPos> positions,
            Identifier layer, String prefix, String labelKey, MapLayerSink sink) {
        for (BlockPos pos : positions) {
            if (sink.isFull(layer)) {
                return;
            }
            if (inReach(viewer, dimension, pos)) {
                sink.marker(MapMarker.builder(prefix + pos.getX() + "." + pos.getY() + "." + pos.getZ(), layer,
                        dimension, pos).label(MapLabel.translatable(labelKey)).build());
            }
        }
    }

    /**
     * The map's form of the link module's reach rule (kept in step by a parity test): the viewer is online, in
     * {@code dimension}, and {@code pos} is within {@link #NEAR} blocks of the viewer's server position.
     */
    public static boolean inReach(MapViewer viewer, ResourceKey<Level> dimension, BlockPos pos) {
        return viewer.within(dimension, pos.getX(), pos.getZ(), NEAR);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, path);
    }
}
