package za.co.neroland.nerologistics.rail;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.entity.FreightTrainEntity;
import za.co.neroland.nerologistics.freight.FreightDesk;
import za.co.neroland.nerologistics.registry.ModEntities;
import za.co.neroland.nerologistics.ship.CargoManifest;
import za.co.neroland.nerologistics.ship.ShipmentState;

/**
 * Keeps tracked hauls on time when their track changes, and draws the trains players are near. The cargo lives in the
 * shipment queue, or in the freight desk for colony freight, so nothing here can lose or copy an item. Never loads a
 * chunk. Server thread only.
 */
public final class TrainHauls {

    /** Trains are drawn while a player is this close. */
    private static final double SIGHT = 96.0D;
    /** Ticks between looks for players near a train. */
    private static final int LOOK_TICKS = 5;
    /** Blocks of track ahead of a drawn train that are compared with the world every tick. */
    private static final int LOOK_AHEAD = 4;
    /** Blocks between the middles of two vehicles. */
    private static final double SPACING = 1.25D;
    private static final int STACKS_PER_CAR = 18;
    private static final int STACKS_PER_CRATE = 3;

    /** Trains by run id: a rebuilt cache, dropped when the server stops. */
    private static final Map<Long, Train> TRAINS = new HashMap<>();

    private TrainHauls() {
    }

    /** Track was laid, bent or lifted at {@code pos}: every train still heading there looks at its way again. */
    static void trackChanged(ServerLevel level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        long now = server.overworld().getGameTime();
        int wait = NeroLogisticsConfig.trainWaitTicks();
        FreightDesk.cached(server).trackChanged(level.dimension(), pos, RailNetwork.graph(level), now, wait,
                NeroLogisticsConfig.trainTicksPerBlock());
        ShipmentState state = ShipmentState.cached(server);
        if (state.count() == 0) {
            return;
        }
        for (CargoManifest manifest : state.snapshot()) {
            TrainRun run = manifest.run().orElse(null);
            if (run == null || !manifest.destDim().equals(level.dimension()) || run.route().indexOf(pos) < 0) {
                continue;
            }
            TrainRun next = run.recheck(RailNetwork.graph(level), now, wait);
            if (next != run) {
                state.replace(manifest, manifest.withRun(next,
                        next.arrival(wait, NeroLogisticsConfig.trainTicksPerBlock())));
            }
        }
    }

    /** Every haul between stations and every load of colony freight under way. Read only. */
    public static List<CargoManifest> underWay(MinecraftServer server) {
        ShipmentState state = ShipmentState.cached(server);
        List<CargoManifest> freight = FreightDesk.cached(server).hauls();
        if (state.count() == 0) {
            return freight;
        }
        List<CargoManifest> own = state.snapshot();
        if (freight.isEmpty()) {
            return own;
        }
        List<CargoManifest> all = new ArrayList<>(own);
        all.addAll(freight);
        return all;
    }

    /** How many cargo cars {@code stacks} fill. */
    static int cars(int stacks) {
        return Math.max(1, (stacks + STACKS_PER_CAR - 1) / STACKS_PER_CAR);
    }

    /** The crates on car {@code car} (from 0) of a train that carries {@code stacks}. */
    static int crates(int stacks, int car) {
        int here = Math.max(0, Math.min(STACKS_PER_CAR, stacks - car * STACKS_PER_CAR));
        return (here + STACKS_PER_CRATE - 1) / STACKS_PER_CRATE;
    }

    /** Moves the trains that are drawn, and draws or removes them as players come and go. */
    public static void tick(MinecraftServer server) {
        List<CargoManifest> hauls = underWay(server);
        if (hauls.isEmpty() && TRAINS.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        int wait = NeroLogisticsConfig.trainWaitTicks();
        boolean look = now % LOOK_TICKS == 0L;
        Map<ResourceKey<Level>, Integer> drawn = new HashMap<>();
        for (Train train : TRAINS.values()) {
            train.seen = false;
            drawn.merge(train.dimension, 1, Integer::sum);
        }
        for (CargoManifest manifest : hauls) {
            TrainRun run = manifest.run().orElse(null);
            if (run == null || run.route().end() < 1) {
                continue;
            }
            ServerLevel level = server.getLevel(manifest.destDim());
            Train train = TRAINS.get(run.id());
            if (level == null || train == null && !look) {
                continue;
            }
            TrainRun.Phase phase = run.phase(now, wait);
            if (phase == TrainRun.Phase.BY_TIMER) {
                if (train != null) {
                    train.vanish(level);
                    TRAINS.remove(run.id());
                }
                continue;
            }
            double distance = run.distance(now);
            if (train == null) {
                int shown = drawn.getOrDefault(manifest.destDim(), 0);
                if (!NeroLogisticsConfig.showTrains() || shown >= NeroLogisticsConfig.maxVisibleTrains()
                        || !watched(level, run.route().point(distance))) {
                    continue;
                }
                train = new Train(manifest.destDim(), manifest.items().size());
                TRAINS.put(run.id(), train);
                drawn.merge(manifest.destDim(), 1, Integer::sum);
            } else if (look && (!NeroLogisticsConfig.showTrains() || !watched(level, run.route().point(distance)))) {
                train.discard();
                TRAINS.remove(run.id());
                continue;
            }
            train.seen = true;
            train.run = run;
            train.move(level, distance, phase == TrainRun.Phase.WAITING);
            int here = (int) distance;
            for (int i = here; i <= Math.min(here + LOOK_AHEAD, run.route().end()); i++) {
                RailNetwork.check(level, run.route().block(i));
            }
        }
        runIn(server, now);
    }

    /** Trains whose cargo has landed roll on until the last car is inside the station. */
    private static void runIn(MinecraftServer server, long now) {
        for (Iterator<Train> it = TRAINS.values().iterator(); it.hasNext();) {
            Train train = it.next();
            if (train.seen) {
                continue;
            }
            ServerLevel level = server.getLevel(train.dimension);
            TrainRun run = train.run;
            double distance = run == null ? 0.0D : run.distance(now);
            if (level == null || run == null || run.gap() >= 0
                    || distance - (train.vehicles.length - 1) * SPACING > run.route().end()) {
                train.discard();
                it.remove();
            } else {
                train.move(level, distance, false);
            }
        }
    }

    private static boolean watched(ServerLevel level, Vec3 point) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(point) <= SIGHT * SIGHT) {
                return true;
            }
        }
        return false;
    }

    /** Server stopped: the vehicles are never saved, so forgetting them is enough. */
    public static void clearAll() {
        TRAINS.clear();
    }

    /** The vehicles of one drawn train. */
    private static final class Train {

        private final ResourceKey<Level> dimension;
        private final int stacks;
        private final FreightTrainEntity[] vehicles;
        private TrainRun run;
        private boolean seen;

        Train(ResourceKey<Level> dimension, int stacks) {
            this.dimension = dimension;
            this.stacks = stacks;
            this.vehicles = new FreightTrainEntity[1 + cars(stacks)];
        }

        /** Each vehicle comes out of the first station, follows the track and goes into the last one. */
        void move(ServerLevel level, double distance, boolean waiting) {
            TrackRoute route = this.run.route();
            for (int i = 0; i < this.vehicles.length; i++) {
                double at = distance - i * SPACING;
                Vec3 point = route.point(at);
                FreightTrainEntity vehicle = this.vehicles[i];
                if (at < 0.0D || at > route.end() || !level.isPositionEntityTicking(BlockPos.containing(point))) {
                    if (vehicle != null) {
                        vehicle.discard();
                        this.vehicles[i] = null;
                    }
                    continue;
                }
                Vec3 heading = route.point(at + 0.4D).subtract(route.point(at - 0.4D));
                if (vehicle != null && !vehicle.isRemoved()) {
                    vehicle.follow(point, heading, waiting);
                    continue;
                }
                FreightTrainEntity fresh = new FreightTrainEntity(ModEntities.FREIGHT_TRAIN.get(), level);
                if (i == 0) {
                    fresh.asLocomotive();
                } else {
                    fresh.asCar(crates(this.stacks, i - 1));
                }
                fresh.follow(point, heading, waiting);
                this.vehicles[i] = fresh;
                level.addFreshEntity(fresh);
            }
        }

        void discard() {
            for (int i = 0; i < this.vehicles.length; i++) {
                if (this.vehicles[i] != null) {
                    this.vehicles[i].discard();
                    this.vehicles[i] = null;
                }
            }
        }

        /** The wait is over: the train leaves the track in a puff and its cargo goes on by timer. */
        void vanish(ServerLevel level) {
            for (FreightTrainEntity vehicle : this.vehicles) {
                if (vehicle != null) {
                    level.sendParticles(ParticleTypes.CLOUD, vehicle.getX(), vehicle.getY() + 0.5D, vehicle.getZ(), 8,
                            0.3D, 0.3D, 0.3D, 0.02D);
                }
            }
            discard();
        }
    }
}
