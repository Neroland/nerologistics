package za.co.neroland.nerologistics.freight;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.rail.TrackView;
import za.co.neroland.nerologistics.rail.TrainRun;
import za.co.neroland.nerologistics.ship.CargoManifest;

/**
 * The saved books of colony freight: where every Train Station stands, the goods in care and the trips under way. World
 * data only: positions, line names, goods and times, never a player.
 */
public final class FreightDesk extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "colony_freight");

    public static final SavedDataType<FreightDesk> TYPE = SavedDataCompat.type(ID, FreightDesk::new, codec());

    @Nullable
    private static FreightDesk cached;
    @Nullable
    private static MinecraftServer cachedFor;

    private final Map<GlobalPos, String> stations = new LinkedHashMap<>();
    private final Map<Long, Trip> trips = new LinkedHashMap<>();
    private final FreightHold hold;
    /** The trips as the trains, the map and the app read them; rebuilt after a change. */
    @Nullable
    private List<CargoManifest> hauls;

    public FreightDesk() {
        this(List.of(), new FreightHold(), List.of());
    }

    private FreightDesk(List<Station> stations, FreightHold hold, List<Trip> trips) {
        stations.forEach(station -> this.stations.put(station.at(), station.line()));
        this.hold = hold;
        trips.forEach(trip -> this.trips.put(trip.number(), trip));
        this.trips.keySet().removeIf(number -> !moving(hold.get(number)));
        for (FreightHold.Shipment shipment : hold.shipments()) {
            // Goods whose trip can't be read any more go home instead of waiting for a train that never comes.
            if (!shipment.state().collectable() && !this.trips.containsKey(shipment.number())) {
                hold.turnBack(shipment.number());
            }
        }
        hold.onChange(this::changed);
    }

    /** The guarded load, which also keeps Core's recovery copy fresh. */
    public static FreightDesk get(MinecraftServer server) {
        FreightDesk desk = SavedDataRecovery.get(server.overworld(), TYPE, FreightDesk::new, ID.toString());
        cached = desk;
        cachedFor = server;
        return desk;
    }

    /** The desk already open for this server, for paths that run every tick. */
    public static FreightDesk cached(MinecraftServer server) {
        FreightDesk desk = cached;
        return desk != null && cachedFor == server ? desk : get(server);
    }

    /** Forget the open desk (server-stopped reset). */
    public static void clearCache() {
        cached = null;
        cachedFor = null;
    }

    private void changed() {
        this.hauls = null;
        setDirty();
    }

    private static boolean moving(@Nullable FreightHold.Shipment shipment) {
        return shipment != null && shipment.state() == FreightState.MOVING;
    }

    // --- stations -------------------------------------------------------------

    /** A station stands at {@code pos} on {@code line}. */
    public void station(ResourceKey<Level> dimension, BlockPos pos, String line) {
        GlobalPos at = GlobalPos.of(dimension, pos.immutable());
        if (!line.equals(this.stations.put(at, line))) {
            setDirty();
        }
    }

    /** The station at {@code pos} is gone. */
    public void stationGone(ResourceKey<Level> dimension, BlockPos pos) {
        if (this.stations.remove(GlobalPos.of(dimension, pos.immutable())) != null) {
            setDirty();
        }
    }

    public boolean stands(GlobalPos station) {
        return this.stations.containsKey(station);
    }

    /** The stations inside {@code place}, with their lines. */
    Map<BlockPos, String> stationsIn(FreightPlace place) {
        Map<BlockPos, String> out = new LinkedHashMap<>();
        this.stations.forEach((at, line) -> {
            if (place.contains(at.dimension(), at.pos())) {
                out.put(at.pos(), line);
            }
        });
        return out;
    }

    // --- freight --------------------------------------------------------------

    /** How many loads are on their way from or to the station at {@code pos}. */
    public int underWay(ResourceKey<Level> dimension, BlockPos pos) {
        return (int) hauls().stream().filter(haul -> haul.fromDim().equals(dimension)
                && (haul.fromPos().equals(pos) || haul.destPos().equals(pos))).count();
    }

    FreightHold hold() {
        return this.hold;
    }

    /** Takes {@code goods} and sends them off at once; empty when the hold refuses them. */
    OptionalLong depart(FreightPlace from, FreightPlace to, List<ItemStack> goods, FreightPlan plan, long runId,
            long now) {
        OptionalLong number = this.hold.accept(from, to, goods, "");
        if (number.isPresent()) {
            long ticks = plan.ticks();
            this.hold.depart(number.getAsLong(), now, now + ticks, "");
            this.trips.put(number.getAsLong(), new Trip(number.getAsLong(), plan.from(), plan.to(),
                    plan.route().map(route -> TrainRun.depart(runId, route, now, ticks))));
            changed();
        }
        return number;
    }

    /**
     * Ends every trip whose time has come: at the destination when both stations still stand, else back where it began.
     *
     * @return the stations a train ran in at
     */
    List<GlobalPos> settle(long now, Predicate<GlobalPos> standing) {
        List<GlobalPos> reached = new ArrayList<>();
        for (Trip trip : List.copyOf(this.trips.values())) {
            FreightHold.Shipment shipment = this.hold.get(trip.number());
            if (moving(shipment) && shipment.arrives() > now) {
                continue;
            }
            this.trips.remove(trip.number());
            if (moving(shipment)) {
                GlobalPos from = GlobalPos.of(shipment.from().dimension(), trip.from());
                GlobalPos to = GlobalPos.of(shipment.to().dimension(), trip.to());
                boolean gone = !standing.test(from);
                gone |= !standing.test(to);
                if (gone) {
                    this.hold.turnBack(trip.number());
                } else {
                    this.hold.arrive(trip.number());
                    reached.add(to);
                }
            }
            changed();
        }
        return reached;
    }

    /** Track changed at {@code pos}: every trip that still has it ahead looks at its way again. */
    public void trackChanged(ResourceKey<Level> dimension, BlockPos pos, TrackView track, long now, long wait,
            long slowTicksPerBlock) {
        for (Trip trip : List.copyOf(this.trips.values())) {
            FreightHold.Shipment shipment = this.hold.get(trip.number());
            TrainRun run = trip.run().orElse(null);
            if (run == null || shipment == null || !shipment.to().dimension().equals(dimension)
                    || run.route().indexOf(pos) < 0) {
                continue;
            }
            TrainRun next = run.recheck(track, now, wait);
            if (next != run) {
                this.trips.put(trip.number(), new Trip(trip.number(), trip.from(), trip.to(), Optional.of(next)));
                this.hold.delay(trip.number(), next.arrival(wait, slowTicksPerBlock));
                changed();
            }
        }
    }

    /** The freight under way, in the shape of ordinary hauls. A picture only: the goods stay in the hold. */
    public List<CargoManifest> hauls() {
        List<CargoManifest> out = this.hauls;
        if (out == null) {
            out = new ArrayList<>();
            for (Trip trip : this.trips.values()) {
                FreightHold.Shipment shipment = this.hold.get(trip.number());
                if (moving(shipment)) {
                    out.add(new CargoManifest(shipment.goods(), shipment.from().dimension(), trip.from(),
                            shipment.to().dimension(), trip.to(), shipment.departed(), shipment.arrives(),
                            trip.run()));
                }
            }
            out = List.copyOf(out);
            this.hauls = out;
        }
        return out;
    }

    // --- persistence ----------------------------------------------------------

    /** One station: where it stands and its line. */
    private record Station(GlobalPos at, String line) {

        static final Codec<Station> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                GlobalPos.CODEC.fieldOf("at").forGetter(Station::at),
                Codec.STRING.optionalFieldOf("line", "").forGetter(Station::line)
        ).apply(inst, Station::new));
    }

    /** One trip: the two stations it uses and, on track, its train. */
    private record Trip(long number, BlockPos from, BlockPos to, Optional<TrainRun> run) {

        static final Codec<Trip> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.LONG.fieldOf("number").forGetter(Trip::number),
                BlockPos.CODEC.fieldOf("from").forGetter(Trip::from),
                BlockPos.CODEC.fieldOf("to").forGetter(Trip::to),
                TrainRun.CODEC.optionalFieldOf("train").forGetter(Trip::run)
        ).apply(inst, Trip::new));
    }

    static Codec<FreightDesk> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                Station.CODEC.listOf().optionalFieldOf("stations", List.of()).forGetter(desk -> desk.stations
                        .entrySet().stream().map(entry -> new Station(entry.getKey(), entry.getValue())).toList()),
                FreightHold.CODEC.fieldOf("hold").forGetter(desk -> desk.hold),
                Trip.CODEC.listOf().optionalFieldOf("trips", List.of())
                        .forGetter(desk -> List.copyOf(desk.trips.values()))
        ).apply(inst, FreightDesk::new));
    }
}
