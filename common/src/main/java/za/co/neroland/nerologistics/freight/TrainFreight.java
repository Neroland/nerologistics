package za.co.neroland.nerologistics.freight;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.freight.Freight;
import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightProvider;
import za.co.neroland.nerolandcore.freight.FreightQuote;
import za.co.neroland.nerolandcore.freight.FreightStatus;
import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.conduit.TrainStationBlock;
import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.rail.RailNetwork;
import za.co.neroland.nerologistics.rail.TrackRoute;

/**
 * Trains for Core's freight contract: goods for another mod, such as a colony's trade, go from a Train Station in one
 * place to one in another. They are kept in the {@link FreightDesk}, apart from every player's hauls, and never enter a
 * station's buffer. Like an ordinary haul a run costs nothing. No chunk is loaded. Server thread only.
 */
public final class TrainFreight implements FreightProvider {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "train");

    /** Ticks between full loads, which also refresh the recovery copy. */
    private static final int REFRESH_TICKS = 20;

    private static final TrainFreight LIVE = new TrainFreight(new LiveWorld());

    private final World world;

    TrainFreight(World world) {
        this.world = world;
    }

    /** What the provider needs from the game; tests bring their own. */
    interface World {
        FreightDesk desk(MinecraftServer server);

        long now(MinecraftServer server);

        long runId(MinecraftServer server);

        /** Whether the station is really there; true where the chunk is not loaded. */
        boolean stands(MinecraftServer server, GlobalPos station);

        FreightPlan.Track track(MinecraftServer server, ResourceKey<Level> dimension);

        /** Something was loaded or unloaded at the station. */
        void handled(MinecraftServer server, GlobalPos station);
    }

    public static void register() {
        Freight.register(LIVE);
    }

    /** Whether the server lets colony freight ride. Freight already under way always finishes its trip. */
    public static boolean open() {
        return NeroLogisticsConfig.enableTrains() && NeroLogisticsConfig.colonyFreight();
    }

    /** Ends the trips that are due. Once per server tick. */
    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now % REFRESH_TICKS == 0L) {
            FreightDesk.get(server);
        }
        LIVE.settle(server, now);
    }

    void settle(MinecraftServer server, long now) {
        FreightDesk desk = this.world.desk(server);
        if (!desk.hauls().isEmpty()) {
            desk.settle(now, station -> standing(server, desk, station))
                    .forEach(station -> this.world.handled(server, station));
        }
    }

    /** Compares the record with the world where that is loaded, and corrects it. */
    private boolean standing(MinecraftServer server, FreightDesk desk, GlobalPos station) {
        if (!desk.stands(station)) {
            return false;
        }
        if (this.world.stands(server, station)) {
            return true;
        }
        desk.stationGone(station.dimension(), station.pos());
        return false;
    }

    private Map<BlockPos, String> stations(MinecraftServer server, FreightDesk desk, FreightPlace place) {
        Map<BlockPos, String> found = desk.stationsIn(place);
        found.keySet().removeIf(pos -> !standing(server, desk, GlobalPos.of(place.dimension(), pos)));
        return found;
    }

    private Optional<FreightPlan> plan(MinecraftServer server, FreightPlace from, FreightPlace to) {
        // Trains stay in one dimension, and two places that share ground have nothing to send each other.
        if (!open() || !from.dimension().equals(to.dimension()) || from.overlaps(to)) {
            return Optional.empty();
        }
        FreightDesk desk = this.world.desk(server);
        if (desk.hauls().size() >= NeroLogisticsConfig.maxPendingShipments()
                || desk.hold().shipments().size() >= FreightHold.MAX_SHIPMENTS) {
            return Optional.empty();
        }
        Map<BlockPos, String> senders = stations(server, desk, from);
        Map<BlockPos, String> receivers = senders.isEmpty() ? Map.of() : stations(server, desk, to);
        return receivers.isEmpty() ? Optional.empty()
                : FreightPlan.between(senders, receivers, this.world.track(server, from.dimension()));
    }

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public String nameKey() {
        return "freight.nerologistics.train";
    }

    @Override
    public Optional<FreightQuote> quote(MinecraftServer server, FreightPlace from, FreightPlace to) {
        return plan(server, from, to).map(plan -> new FreightQuote(ID, plan.ticks(), plan.maxStacks()));
    }

    @Override
    public OptionalLong accept(MinecraftServer server, FreightPlace from, FreightPlace to, List<ItemStack> goods) {
        FreightPlan plan = plan(server, from, to).orElse(null);
        if (plan == null || goods.size() > plan.maxStacks()) {
            return OptionalLong.empty();
        }
        OptionalLong number = this.world.desk(server).depart(from, to, goods, plan, this.world.runId(server),
                this.world.now(server));
        if (number.isPresent()) {
            this.world.handled(server, GlobalPos.of(from.dimension(), plan.from()));
        }
        return number;
    }

    @Override
    public FreightStatus status(MinecraftServer server, long number) {
        return this.world.desk(server).hold().status(number);
    }

    @Override
    public List<ItemStack> collect(MinecraftServer server, long number) {
        return this.world.desk(server).hold().collect(number);
    }

    /** A train leaves as soon as it is loaded, so there is never anything to call back. */
    @Override
    public boolean recall(MinecraftServer server, long number) {
        return this.world.desk(server).hold().recall(number);
    }

    /** The running server. */
    private static final class LiveWorld implements World {

        @Override
        public FreightDesk desk(MinecraftServer server) {
            return FreightDesk.cached(server);
        }

        @Override
        public long now(MinecraftServer server) {
            return server.overworld().getGameTime();
        }

        @Override
        public long runId(MinecraftServer server) {
            return server.overworld().getRandom().nextLong();
        }

        @Override
        public boolean stands(MinecraftServer server, GlobalPos station) {
            ServerLevel level = server.getLevel(station.dimension());
            BlockPos pos = station.pos();
            LevelChunk chunk = level == null ? null
                    : level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk == null || chunk.getBlockState(pos).getBlock() instanceof TrainStationBlock;
        }

        @Override
        public FreightPlan.Track track(MinecraftServer server, ResourceKey<Level> dimension) {
            ServerLevel level = server.getLevel(dimension);
            return new FreightPlan.Track() {
                @Override
                public List<BlockPos> beside(BlockPos station) {
                    return level == null ? List.of() : RailNetwork.beside(level, station);
                }

                @Nullable
                @Override
                public TrackRoute route(Collection<BlockPos> starts, Collection<BlockPos> goals) {
                    return level == null ? null : RailNetwork.route(level, starts, goals);
                }
            };
        }

        @Override
        public void handled(MinecraftServer server, GlobalPos station) {
            ServerLevel level = server.getLevel(station.dimension());
            if (level != null) {
                TrainStationBlock.lowerArm(level, station.pos());
            }
        }
    }
}
