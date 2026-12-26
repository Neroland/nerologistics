package za.co.neroland.nerologistics.map;

import java.util.Collection;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * Where {@link NeroLogisticsMapLayers} reads its data: the in-memory port and station registries, the
 * in-transit queue and the delivery drones already loaded around the viewer. The provider owns every
 * visibility decision, so the rules can be tested against a seeded fake. Every method answers an empty
 * collection when {@code server} is {@code null} or the dimension is not loaded. Never loads a chunk.
 */
public interface NeroLogisticsMapSource {

    /**
     * One route under way: from its origin block to its destination block, in the same dimension.
     *
     * @param corners the corners of the track it follows, in order; empty for a straight route
     * @param stalled whether it stands at broken track
     */
    record Route(BlockPos from, BlockPos to, List<BlockPos> corners, boolean stalled) {

        public Route(BlockPos from, BlockPos to) {
            this(from, to, List.of(), false);
        }
    }

    /** Drone-port positions registered in {@code dimension}. */
    Collection<BlockPos> dronePorts(@Nullable MinecraftServer server, ResourceKey<Level> dimension);

    /** Train-station positions registered in {@code dimension}. */
    Collection<BlockPos> trainStations(@Nullable MinecraftServer server, ResourceKey<Level> dimension);

    /**
     * Train hauls in transit inside {@code dimension}: in-transit manifests whose origin is a registered train
     * station and whose destination is in the same dimension (Core 1.27.0 lines).
     */
    Collection<Route> trainHauls(@Nullable MinecraftServer server, ResourceKey<Level> dimension);

    /**
     * Drone runs under way: home and target of every dispatched delivery drone already loaded within
     * {@code radius} blocks of {@code centre} in {@code dimension} (Core 1.27.0 lines).
     */
    Collection<Route> droneRuns(@Nullable MinecraftServer server, ResourceKey<Level> dimension, BlockPos centre,
            int radius);
}
