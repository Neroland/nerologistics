package za.co.neroland.nerologistics.map;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.entity.DeliveryDroneEntity;
import za.co.neroland.nerologistics.network.DronePortRegistry;
import za.co.neroland.nerologistics.network.TrainStationRegistry;
import za.co.neroland.nerologistics.rail.TrainRun;
import za.co.neroland.nerologistics.ship.CargoManifest;
import za.co.neroland.nerologistics.ship.ShipmentState;

/**
 * The live source: the per-dimension registries the ports and stations keep while loaded, the durable
 * in-transit queue (already in memory) and the delivery drones already loaded near the viewer.
 */
final class ServerMapSource implements NeroLogisticsMapSource {

    @Override
    public Collection<BlockPos> dronePorts(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
        ServerLevel level = server == null ? null : server.getLevel(dimension);
        return level == null ? List.of() : DronePortRegistry.membersOf(level);
    }

    @Override
    public Collection<BlockPos> trainStations(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
        ServerLevel level = server == null ? null : server.getLevel(dimension);
        return level == null ? List.of() : TrainStationRegistry.membersOf(level);
    }

    @Override
    public Collection<Route> trainHauls(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
        ServerLevel level = server == null ? null : server.getLevel(dimension);
        if (level == null) {
            return List.of();
        }
        Set<BlockPos> stations = new HashSet<>(TrainStationRegistry.membersOf(level));
        if (stations.isEmpty()) {
            return List.of();
        }
        long now = server.overworld().getGameTime();
        int wait = NeroLogisticsConfig.trainWaitTicks();
        List<Route> out = new ArrayList<>();
        for (CargoManifest manifest : ShipmentState.cached(server).snapshot()) {
            if (dimension.equals(manifest.fromDim()) && dimension.equals(manifest.destDim())
                    && stations.contains(manifest.fromPos())) {
                out.add(manifest.run().map(run -> new Route(manifest.fromPos(), manifest.destPos(),
                        run.route().corners(), run.phase(now, wait) == TrainRun.Phase.WAITING))
                        .orElseGet(() -> new Route(manifest.fromPos(), manifest.destPos())));
            }
        }
        return out;
    }

    @Override
    public Collection<Route> droneRuns(@Nullable MinecraftServer server, ResourceKey<Level> dimension,
            BlockPos centre, int radius) {
        ServerLevel level = server == null ? null : server.getLevel(dimension);
        if (level == null) {
            return List.of();
        }
        List<Route> out = new ArrayList<>();
        // Loaded entities only: an entity query never loads a chunk.
        for (DeliveryDroneEntity drone : level.getEntitiesOfClass(DeliveryDroneEntity.class,
                new AABB(centre).inflate(radius))) {
            if (drone.isDispatched()) {
                out.add(new Route(drone.homePos(), drone.targetPos()));
            }
        }
        return out;
    }
}
