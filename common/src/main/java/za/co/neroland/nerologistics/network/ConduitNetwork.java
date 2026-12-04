package za.co.neroland.nerologistics.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.energy.EnergyRate;
import za.co.neroland.nerolandcore.fluid.NeroFluidStorage;
import za.co.neroland.nerologistics.compat.NerospaceCompat;
import za.co.neroland.nerolandcore.sideconfig.SideMode;

import za.co.neroland.nerologistics.conduit.AbstractConduitBlockEntity;
import za.co.neroland.nerologistics.conduit.NetworkControllerBlockEntity;
import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.dashboard.LogisticsMetrics;
import za.co.neroland.nerologistics.storage.NetworkStorageIndex;
import za.co.neroland.nerologistics.storage.StorageNode;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * One connected component of same-medium conduits in a single dimension. Holds its member
 * positions and a lazily-cached endpoint list (faces touching external inventories). Transport
 * runs at most once per game tick, round-based, bounded by a per-tick throughput budget. Conduits
 * buffer nothing — a tick moves resources straight from source endpoints to sink endpoints.
 */
public final class ConduitNetwork {

    private final NetworkMedium medium;
    private final Set<BlockPos> members = new HashSet<>();
    private List<ConduitEndpoint> endpoints;
    private long lastTickGame = -1L;
    private EnergyRate energyMoved;

    public double energyRate(long tick) {
        return this.energyMoved == null ? 0 : this.energyMoved.perTick(tick);
    }

    /** Lazily-created digital storage index for this network (see {@link #storageIndex()}). */
    private NetworkStorageIndex storageIndex;

    /** Single controller managing this network (lazily resolved with the endpoint cache); null = none. */
    private BlockPos controllerPos;
    /** True when more than one distinct controller touches this network (neither manages it). */
    private boolean controllerConflict;

    public ConduitNetwork(NetworkMedium medium) {
        this.medium = medium;
    }

    public NetworkMedium medium() {
        return this.medium;
    }

    public Set<BlockPos> members() {
        return this.members;
    }

    public int size() {
        return this.members.size();
    }

    public boolean contains(BlockPos pos) {
        return this.members.contains(pos);
    }

    public void add(BlockPos pos) {
        this.members.add(pos.immutable());
        invalidate();
    }

    public void remove(BlockPos pos) {
        this.members.remove(pos);
        invalidate();
    }

    /** Drop the cached endpoint list; recomputed on next access. */
    public void invalidate() {
        this.endpoints = null;
        if (this.storageIndex != null) {
            this.storageIndex.invalidateStructure();
        }
    }

    /**
     * The digital storage index aggregating this network's drive bays and read-through
     * inventories/tanks (lazily created; dies with this network object on merge/split and is
     * rebuilt on first query of the successor network). Server-side only.
     */
    public NetworkStorageIndex storageIndex() {
        if (this.storageIndex == null) {
            this.storageIndex = new NetworkStorageIndex(this);
        }
        return this.storageIndex;
    }

    /** Number of external interaction points (faces touching non-conduit blocks). For the dashboard. */
    public int endpointCount(Level level) {
        return endpoints(level).size();
    }

    /**
     * The cached endpoint list (faces touching external blocks), recomputed lazily after
     * {@link #invalidate()}. Public so network machines (buffer, auto-crafter, request terminal) reuse
     * this cache instead of re-walking {@code members()}×6 with {@code getBlockEntity} per neighbor.
     * Callers must not mutate the returned list.
     */
    public List<ConduitEndpoint> endpoints(Level level) {
        if (this.endpoints != null) {
            return this.endpoints;
        }
        List<ConduitEndpoint> list = new ArrayList<>();
        BlockPos foundController = null;
        boolean conflict = false;
        for (BlockPos pos : this.members) {
            AbstractConduitBlockEntity be = conduitBe(level, pos);
            if (be == null) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = pos.relative(dir);
                if (this.members.contains(neighbor)) {
                    continue; // conduit-to-conduit link is graph connectivity, not an endpoint
                }
                // A controller attached to any conduit of this network manages it (one per network).
                if (level.getBlockEntity(neighbor) instanceof NetworkControllerBlockEntity) {
                    if (foundController == null) {
                        foundController = neighbor.immutable();
                    } else if (!foundController.equals(neighbor)) {
                        conflict = true;
                    }
                }
                SideMode mode = be.faceMode(dir);
                ConduitEndpoint ep = new ConduitEndpoint(pos, dir, mode);
                if (ep.isSource() || ep.isSink()) {
                    list.add(ep);
                }
            }
        }
        this.controllerPos = conflict ? null : foundController;
        this.controllerConflict = conflict;
        this.endpoints = list;
        return list;
    }

    /** Position of the single controller managing this network, or {@code null} (none, or in conflict). */
    public BlockPos controllerPos() {
        return this.controllerPos;
    }

    /** Whether two or more controllers touch this network — neither one manages it. */
    public boolean controllerConflict() {
        return this.controllerConflict;
    }

    /** Force controller/endpoint resolution (cheap; reuses the endpoint cache). */
    public void refreshControllers(Level level) {
        endpoints(level);
    }

    /**
     * Throughput multiplier from the managing controller ({@code >= 1.0}). Base {@code 1.0} when there
     * is no controller, the controllers conflict, or the controller is unpowered — so a network without
     * a controller still works at the configured base budget (zero-config standalone posture).
     */
    public double capacityMultiplier(Level level) {
        endpoints(level);
        if (this.controllerPos == null || this.controllerConflict) {
            return 1.0;
        }
        return level.getBlockEntity(this.controllerPos) instanceof NetworkControllerBlockEntity controller
                ? Math.max(1.0, controller.capacityMultiplier())
                : 1.0;
    }

    /** Idempotent per game tick: only the first member to call this each tick does the work. */
    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now == this.lastTickGame) {
            return;
        }
        this.lastTickGame = now;

        List<ConduitEndpoint> eps = endpoints(level);
        if (eps.isEmpty()) {
            return;
        }
        double mult = capacityMultiplier(level);
        switch (this.medium) {
            case ITEM -> tickItems(level, eps, mult);
            case FLUID -> tickFluids(level, eps, mult);
            case ENERGY -> tickEnergy(level, eps, mult);
        }
    }

    /** Scale a base per-tick budget by the controller multiplier, clamped to a sane positive range. */
    private static int scale(int base, double mult) {
        long scaled = Math.round(base * mult);
        return (int) Math.max(1L, Math.min(scaled, Integer.MAX_VALUE));
    }

    private static long scale(long base, double mult) {
        double scaled = Math.round(base * mult);
        return (long) Math.max(1.0, Math.min(scaled, Long.MAX_VALUE));
    }

    private void tickItems(Level level, List<ConduitEndpoint> eps, double mult) {
        int budget = scale(NeroLogisticsConfig.itemTransferPerTick(), mult);
        final int startBudget = budget;
        List<ConduitEndpoint> sinks = sinks(eps);
        if (sinks.isEmpty()) {
            return;
        }
        // Ping-pong guard: with every face defaulting to IO, inventory A could feed B and B feed A
        // back in the same pass. Any inventory that received an item this tick is excluded as a
        // source for the remainder of the pass; round-robin source order is otherwise unchanged.
        Set<BlockPos> receivedThisTick = new HashSet<>();
        List<ConduitEndpoint> storageSinks = storageSinks(level, sinks);
        for (ConduitEndpoint src : eps) {
            if (budget <= 0) {
                break;
            }
            if (!src.isSource() || receivedThisTick.contains(src.neighborPos())) {
                continue;
            }
            Container from = InventoryTransfer.containerAt(level, src.neighborPos());
            AbstractConduitBlockEntity srcBe = conduitBe(level, src.conduitPos());
            if (from == null || srcBe == null) {
                continue;
            }
            Direction fromSide = src.neighborSide();
            // The container sinks this source could feed, resolved once per source rather than once per slot.
            // A sink found to be another window onto this source's own goods is dropped for the rest of the pass.
            List<ConduitEndpoint> containerSinks = new ArrayList<>();
            for (ConduitEndpoint sink : sinks) {
                if (!sink.neighborPos().equals(src.neighborPos())
                        && InventoryTransfer.containerAt(level, sink.neighborPos()) != null) {
                    containerSinks.add(sink);
                }
            }
            if (containerSinks.isEmpty() && (src.mode() != SideMode.INPUT || storageSinks.isEmpty())) {
                continue; // nowhere this source's items could go
            }
            int slot = -1;
            while (budget > 0 && (slot = InventoryTransfer.firstExtractableSlot(from, fromSide, slot)) >= 0) {
                if (containerSinks.isEmpty() && (src.mode() != SideMode.INPUT || storageSinks.isEmpty())) {
                    break; // every container sink turned out to share this source's goods
                }
                ItemStack stack = from.getItem(slot);
                if (stack.isEmpty() || !srcBe.itemPasses(src.face(), stack)) {
                    continue;
                }
                int want = Math.min(stack.getCount(), budget);
                int movedTotal = 0;
                // Drive-bay cells first (highest priority first), but only for faces explicitly set to
                // INPUT: default IO faces would otherwise drain every chest on the line into the cells.
                if (src.mode() == SideMode.INPUT) {
                    for (ConduitEndpoint sink : storageSinks) {
                        if (budget <= 0 || movedTotal >= want) {
                            break;
                        }
                        StorageNode node = storageNodeAt(level, sink.neighborPos());
                        AbstractConduitBlockEntity sinkBe = conduitBe(level, sink.conduitPos());
                        if (node == null || sinkBe == null || !sinkBe.itemPasses(sink.face(), stack)) {
                            continue;
                        }
                        int inserted = (int) node.insertItem(stack, want - movedTotal, false);
                        movedTotal += inserted;
                        budget -= inserted;
                    }
                }
                for (int i = 0; i < containerSinks.size(); i++) {
                    if (budget <= 0 || movedTotal >= want) {
                        break;
                    }
                    ConduitEndpoint sink = containerSinks.get(i);
                    Container to = InventoryTransfer.containerAt(level, sink.neighborPos());
                    if (to != null && InventoryTransfer.sharesStack(to, slot, stack)) {
                        // Another window onto the same goods (e.g. two doors onto one shared store): moving
                        // the stack "into" it would only reshuffle slots, and would repeat every tick.
                        containerSinks.remove(i--);
                        continue;
                    }
                    AbstractConduitBlockEntity sinkBe = conduitBe(level, sink.conduitPos());
                    if (to == null || sinkBe == null || !sinkBe.itemPasses(sink.face(), stack)) {
                        continue;
                    }
                    int inserted = InventoryTransfer.insert(to, sink.neighborSide(), stack, want - movedTotal);
                    if (inserted > 0) {
                        receivedThisTick.add(sink.neighborPos());
                    }
                    movedTotal += inserted;
                    budget -= inserted;
                }
                if (movedTotal > 0) {
                    stack.shrink(movedTotal);
                    from.setChanged();
                }
            }
        }
        LogisticsMetrics.recordItems(level, (long) startBudget - budget);
    }

    private void tickEnergy(Level level, List<ConduitEndpoint> eps, double mult) {
        long budget = scale((long) NeroLogisticsConfig.energyTransferPerTick(), mult);
        final long startBudget = budget;
        List<ConduitEndpoint> sinks = sinks(eps);
        if (sinks.isEmpty()) {
            return;
        }
        // Same ping-pong guard as the item pass: storages that received energy this tick are not
        // drained again as sources within the same pass.
        Set<BlockPos> receivedThisTick = new HashSet<>();
        for (ConduitEndpoint src : eps) {
            if (budget <= 0) {
                break;
            }
            if (!src.isSource() || receivedThisTick.contains(src.neighborPos())) {
                continue;
            }
            NeroEnergyStorage from = NerospaceCompat.energy(level, src.neighborPos(), src.neighborSide(), false);
            if (from == null || !from.canExtract()) {
                continue;
            }
            for (ConduitEndpoint sink : sinks) {
                if (budget <= 0) {
                    break;
                }
                if (sink.neighborPos().equals(src.neighborPos())) {
                    continue;
                }
                NeroEnergyStorage to = NerospaceCompat.energy(level, sink.neighborPos(), sink.neighborSide(), true);
                if (to == null) {
                    continue;
                }
                long canExtract = from.extract(budget, true);
                if (canExtract <= 0) {
                    break;
                }
                long accepted = to.insert(canExtract, true);
                if (accepted <= 0) {
                    continue;
                }
                long moved = to.insert(accepted, false);
                from.extract(moved, false);
                if (moved > 0) {
                    receivedThisTick.add(sink.neighborPos());
                }
                budget -= moved;
            }
        }
        long moved = startBudget - budget;
        if (moved > 0) {
            if (this.energyMoved == null) {
                this.energyMoved = new EnergyRate();
            }
            this.energyMoved.record(level.getGameTime(), moved);
            LogisticsMetrics.recordEnergy(level, moved);
        }
    }

    private void tickFluids(Level level, List<ConduitEndpoint> eps, double mult) {
        long budget = scale((long) NeroLogisticsConfig.fluidTransferPerTick(), mult);
        final long startBudget = budget;
        List<ConduitEndpoint> sinks = sinks(eps);
        if (sinks.isEmpty()) {
            return;
        }
        // Same ping-pong guard as the item pass: tanks that received fluid this tick are not drained
        // again as sources within the same pass.
        Set<BlockPos> receivedThisTick = new HashSet<>();
        List<ConduitEndpoint> storageSinks = storageSinks(level, sinks);
        for (ConduitEndpoint src : eps) {
            if (budget <= 0) {
                break;
            }
            if (!src.isSource() || receivedThisTick.contains(src.neighborPos())) {
                continue;
            }
            NeroFluidStorage from = NerospaceCompat.fluid(level, src.neighborPos(), src.neighborSide(), false);
            AbstractConduitBlockEntity srcBe = conduitBe(level, src.conduitPos());
            if (from == null || srcBe == null) {
                continue;
            }
            Fluid fluid = from.getFluid();
            if (fluid == Fluids.EMPTY || from.getAmount() <= 0 || !srcBe.fluidPasses(src.face(), fluid)) {
                continue;
            }
            // Drive-bay fluid cells first, INPUT faces only (same rule as the item pass).
            if (src.mode() == SideMode.INPUT) {
                for (ConduitEndpoint sink : storageSinks) {
                    if (budget <= 0) {
                        break;
                    }
                    StorageNode node = storageNodeAt(level, sink.neighborPos());
                    AbstractConduitBlockEntity sinkBe = conduitBe(level, sink.conduitPos());
                    if (node == null || sinkBe == null || !sinkBe.fluidPasses(sink.face(), fluid)) {
                        continue;
                    }
                    long drainSim = from.drain(budget, true);
                    if (drainSim <= 0) {
                        break;
                    }
                    long fillSim = node.insertFluid(fluid, drainSim, true);
                    if (fillSim <= 0) {
                        continue;
                    }
                    long drained = from.drain(fillSim, false);
                    node.insertFluid(fluid, drained, false);
                    budget -= drained;
                }
            }
            for (ConduitEndpoint sink : sinks) {
                if (budget <= 0) {
                    break;
                }
                if (sink.neighborPos().equals(src.neighborPos())) {
                    continue;
                }
                NeroFluidStorage to = NerospaceCompat.fluid(level, sink.neighborPos(), sink.neighborSide(), true);
                AbstractConduitBlockEntity sinkBe = conduitBe(level, sink.conduitPos());
                if (to == null || sinkBe == null || !sinkBe.fluidPasses(sink.face(), fluid)) {
                    continue;
                }
                long drainSim = from.drain(budget, true);
                if (drainSim <= 0) {
                    break;
                }
                long fillSim = to.fill(fluid, drainSim, true);
                if (fillSim <= 0) {
                    continue;
                }
                long filled = to.fill(fluid, fillSim, false);
                long drained = from.drain(filled, false);
                if (filled > 0) {
                    receivedThisTick.add(sink.neighborPos());
                }
                budget -= drained;
            }
        }
        LogisticsMetrics.recordFluid(level, startBudget - budget);
    }

    private static List<ConduitEndpoint> sinks(List<ConduitEndpoint> eps) {
        List<ConduitEndpoint> sinks = new ArrayList<>();
        for (ConduitEndpoint ep : eps) {
            if (ep.isSink()) {
                sinks.add(ep);
            }
        }
        return sinks;
    }

    /**
     * The sink endpoints whose neighbour is an active drive bay (any {@link StorageNode}), highest
     * storage priority first, one entry per node. Duct transport otherwise only reaches vanilla
     * containers and Core fluid storages, which a drive bay deliberately is not.
     */
    private static List<ConduitEndpoint> storageSinks(Level level, List<ConduitEndpoint> sinks) {
        List<ConduitEndpoint> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (ConduitEndpoint sink : sinks) {
            if (storageNodeAt(level, sink.neighborPos()) != null && seen.add(sink.neighborPos())) {
                out.add(sink);
            }
        }
        if (out.size() > 1) {
            out.sort(Comparator.comparingInt((ConduitEndpoint ep) -> {
                StorageNode node = storageNodeAt(level, ep.neighborPos());
                return node == null ? Integer.MIN_VALUE : node.storagePriority();
            }).reversed());
        }
        return out;
    }

    private static StorageNode storageNodeAt(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof StorageNode node && node.storageNodeActive() ? node : null;
    }

    private static AbstractConduitBlockEntity conduitBe(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof AbstractConduitBlockEntity conduit ? conduit : null;
    }
}
