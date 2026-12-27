package za.co.neroland.nerologistics.conduit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.freight.FreightDesk;
import za.co.neroland.nerologistics.network.TrainStationRegistry;
import za.co.neroland.nerologistics.rail.RailNetwork;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrainTimes;
import za.co.neroland.nerologistics.registry.ModBlockEntities;
import za.co.neroland.nerologistics.ship.ShipmentManager;

/**
 * Train Station — the native, cheap, early-game bulk hauler. A 54-slot bulk buffer that a duct/hopper
 * loads or drains. Stations belong to a <b>line</b> (rename the station item in an anvil before placing);
 * a <b>load</b> station periodically hauls its whole buffer, in bulk, to a same-line <b>unload</b> station
 * in the same dimension, on a distance-based transit timer — slower than ducts, but big and free (no
 * energy). With no line name a load station ships to the nearest unload station (Auto).
 *
 * <p>The haul reuses {@link ShipmentManager}'s in-transit queue (already ticked every server tick), so the
 * payload sits in the durable shipment store for the transit time and is deposited into the unload station
 * on arrival — an in-flight haul survives a server restart. Sneak-click toggles load/unload. Right-click
 * opens a vanilla double-chest GUI (no custom menu/screen).
 *
 * <p><b>Track.</b> When Freight Track joins the station to an unload station on its line, a Freight Train carries the
 * haul along it: the whole buffer instead of half of it, twice as fast, and as far as the track goes. Without track
 * everything works as described above. <b>Create</b> trains remain supported via the
 * existing {@link TrainCargoInterfaceBlockEntity}.
 */
public class TrainStationBlockEntity extends AbstractTerminalBlockEntity implements MenuProvider {

    public enum Mode {
        LOAD,
        UNLOAD;

        /** What a station in this mode trades with. */
        public Mode other() {
            return this == LOAD ? UNLOAD : LOAD;
        }
    }

    public static final int SLOTS = 54;

    private Mode mode = Mode.LOAD;
    private String line = "";
    private boolean joined;

    // The last route found, kept until the track or the stations around it change.
    private int routeVersion = -1;
    private List<BlockPos> routeStarts = List.of();
    private Set<BlockPos> routeEnds = Set.of();
    @Nullable
    private TrackRoute route;

    public TrainStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAIN_STATION.get(), pos, state, SLOTS, 0, 0);
    }

    public Mode mode() {
        return this.mode;
    }

    public Mode cycleMode() {
        this.mode = this.mode == Mode.LOAD ? Mode.UNLOAD : Mode.LOAD;
        setChanged();
        return this.mode;
    }

    public String line() {
        return this.line;
    }

    public void setLine(String line) {
        this.line = line == null ? "" : line;
        setChanged();
        if (this.joined && this.level instanceof ServerLevel serverLevel) {
            FreightDesk.cached(serverLevel.getServer()).station(serverLevel.dimension(), this.worldPosition, this.line);
        }
    }

    @Override
    public Component getDisplayName() {
        return this.line.isEmpty()
                ? Component.translatable("block.nerologistics.train_station")
                : Component.literal(this.line);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return ChestMenu.sixRows(id, playerInventory, this);
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?}
        output.putInt("Mode", this.mode.ordinal());
        output.putString("Line", this.line);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?}
        int ordinal = input.getIntOr("Mode", Mode.LOAD.ordinal());
        Mode[] modes = Mode.values();
        this.mode = ordinal >= 0 && ordinal < modes.length ? modes[ordinal] : Mode.LOAD;
        this.line = input.getStringOr("Line", "");
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide()) {
            TrainStationRegistry.onRemoved(this.level, this.worldPosition);
        }
    }

    //? if >=1.21.5 {
    /** The station is broken, not just unloaded: colony freight can't use it any more. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel serverLevel) {
            FreightDesk.cached(serverLevel.getServer()).stationGone(serverLevel.dimension(), pos);
        }
    }
    //?}

    public static void serverTick(Level level, BlockPos pos, BlockState state, TrainStationBlockEntity be) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!be.joined) {
            TrainStationRegistry.onPlaced(level, pos);
            FreightDesk.cached(serverLevel.getServer()).station(serverLevel.dimension(), pos, be.line);
            be.joined = true;
        }
        if (!NeroLogisticsConfig.enableTrains() || be.mode != Mode.LOAD) {
            return;
        }
        if (level.getGameTime() % NeroLogisticsConfig.trainStationIntervalTicks() != 0L) {
            return;
        }
        be.haul(serverLevel, pos);
    }

    private void haul(ServerLevel level, BlockPos pos) {
        if (this.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null || ShipmentManager.atCapacity(server)) {
            return;
        }
        List<TrainStationBlockEntity> stations = partners(level, Mode.UNLOAD);
        if (stations.isEmpty() || haulByTrack(level, pos, stations)) {
            return;
        }
        BlockPos dest = nearestInRange(pos, stations);
        if (dest == null) {
            return;
        }
        List<ItemStack> payload = collectPayload(NeroLogisticsConfig.trainBulkPerTrip());
        if (payload.isEmpty()) {
            return;
        }
        ShipmentManager.ship(server, payload, level.dimension(), pos, level.dimension(), dest,
                (int) TrainTimes.withoutTrack(pos, dest));
        TrainStationBlock.lowerArm(level, pos);
        setChanged();
    }

    /** Sends a Freight Train to the station with the shortest track, or answers false when no track joins one. */
    private boolean haulByTrack(ServerLevel level, BlockPos pos, List<TrainStationBlockEntity> stations) {
        List<BlockPos> starts = RailNetwork.beside(level, pos);
        if (starts.isEmpty()) {
            return false;
        }
        Map<BlockPos, BlockPos> ends = new HashMap<>();
        for (TrainStationBlockEntity station : stations) {
            for (BlockPos end : RailNetwork.beside(level, station.getBlockPos())) {
                ends.putIfAbsent(end, station.getBlockPos());
            }
        }
        if (ends.isEmpty()) {
            return false;
        }
        int version = RailNetwork.graph(level).version();
        if (version != this.routeVersion || !starts.equals(this.routeStarts) || !ends.keySet().equals(this.routeEnds)) {
            this.route = RailNetwork.route(level, starts, ends.keySet());
            this.routeVersion = RailNetwork.graph(level).version();
            this.routeStarts = starts;
            this.routeEnds = Set.copyOf(ends.keySet());
        }
        if (this.route == null) {
            return false;
        }
        List<ItemStack> payload = collectPayload(NeroLogisticsConfig.trackedBulkPerTrip());
        if (!payload.isEmpty()) {
            ShipmentManager.shipByTrack(level, payload, pos, ends.get(this.route.block(this.route.end())), this.route,
                    TrainTimes.byTrack(this.route));
            TrainStationBlock.lowerArm(level, pos);
            setChanged();
        }
        return true;
    }

    /** Take up to the per-trip bulk limit of non-empty stacks out of the buffer. */
    private List<ItemStack> collectPayload(int limit) {
        List<ItemStack> payload = new ArrayList<>();
        for (int i = 0; i < getContainerSize() && payload.size() < limit; i++) {
            ItemStack stack = getItem(i);
            if (!stack.isEmpty()) {
                payload.add(stack.copy());
                setItem(i, ItemStack.EMPTY);
            }
        }
        return payload;
    }

    /** The loaded stations this one trades with: those in {@code wanted} mode, on the same line when it has a name. */
    public List<TrainStationBlockEntity> partners(ServerLevel level, Mode wanted) {
        List<TrainStationBlockEntity> out = new ArrayList<>();
        for (BlockPos candidate : TrainStationRegistry.membersOf(level)) {
            if (candidate.equals(this.worldPosition)
                    || !(level.getBlockEntity(candidate) instanceof TrainStationBlockEntity station)
                    || station.mode != wanted) {
                continue;
            }
            // The load station decides: one without a name ships to any station.
            String asked = wanted == Mode.UNLOAD ? this.line : station.line;
            String offered = wanted == Mode.UNLOAD ? station.line : this.line;
            if (asked.isEmpty() || asked.equalsIgnoreCase(offered)) {
                out.add(station);
            }
        }
        return out;
    }

    @Nullable
    private static BlockPos nearestInRange(BlockPos pos, List<TrainStationBlockEntity> stations) {
        double best = Double.MAX_VALUE;
        BlockPos nearest = null;
        for (TrainStationBlockEntity station : stations) {
            double distance = pos.distSqr(station.getBlockPos());
            if (distance < best && TrainTimes.inRange(pos, station.getBlockPos())) {
                nearest = station.getBlockPos();
                best = distance;
            }
        }
        return nearest;
    }
}
