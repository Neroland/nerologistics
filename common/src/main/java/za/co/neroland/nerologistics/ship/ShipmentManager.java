package za.co.neroland.nerologistics.ship;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.conduit.TrainStationBlock;
import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.dashboard.LogisticsMetrics;
import za.co.neroland.nerologistics.freight.TrainFreight;
import za.co.neroland.nerologistics.quest.QuestHooks;
import za.co.neroland.nerologistics.link.NeroLogisticsLinkEvents;
import za.co.neroland.nerologistics.rail.RailNetwork;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrainHauls;
import za.co.neroland.nerologistics.rail.TrainRun;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * Tracks cargo ports (per dimension + channel) and in-transit shipments. A shipment is held in
 * {@link ShipmentState} (durable {@code SavedData} on the overworld) for its transit time, so a
 * shipment in flight <b>survives a server restart</b> and resumes its timer; on arrival the
 * destination chunk is force-loaded <em>only momentarily</em> to deposit the payload (dropping any
 * overflow), then released — so two dimensions are never kept loaded for the transit duration.
 * Driven once per tick from the loader server-tick hooks.
 *
 * <p>The port registry stays in memory: ports re-register themselves as their block entities tick
 * after a world load, and deliveries resolve the destination container by position, not by registry.
 */
public final class ShipmentManager {

    /**
     * Dimension → channel → registered port positions. Insertion-ordered sets: {@code registerPort} runs
     * on every port's first tick and {@code unregisterPort} on every removal, so membership is O(1) instead
     * of the old list's O(n) {@code contains}/{@code remove}; {@link #findPort} keeps first-registered order.
     */
    private static final Map<ResourceKey<Level>, Map<Integer, Set<BlockPos>>> PORTS = new HashMap<>();

    /** Ticks between full {@link ShipmentState#get} calls (which also refresh its recovery backup). */
    private static final int STATE_REFRESH_TICKS = 20;

    private ShipmentManager() {
    }

    private static Set<BlockPos> ports(ResourceKey<Level> dim, int channel) {
        return PORTS.computeIfAbsent(dim, k -> new HashMap<>()).computeIfAbsent(channel, c -> new LinkedHashSet<>());
    }

    public static void registerPort(Level level, BlockPos pos, int channel) {
        if (level.isClientSide()) {
            return;
        }
        ports(level.dimension(), channel).add(pos.immutable());
    }

    public static void unregisterPort(Level level, BlockPos pos, int channel) {
        if (level.isClientSide()) {
            return;
        }
        ports(level.dimension(), channel).remove(pos.immutable());
    }

    public static void rechannelPort(Level level, BlockPos pos, int oldChannel, int newChannel) {
        unregisterPort(level, pos, oldChannel);
        registerPort(level, pos, newChannel);
    }

    /**
     * Drop the in-memory port directory. Called from the server-stopped reset hook; ports lazily
     * re-register as their block entities tick after the next world load. In-transit shipments are
     * unaffected — they live in {@link ShipmentState} (durable SavedData), not here.
     */
    public static void clearAll() {
        PORTS.clear();
        ShipmentState.clearCache();
    }

    /** A destination port in {@code destDim} on {@code channel}, other than {@code exclude}, or null. */
    @Nullable
    public static BlockPos findPort(ResourceKey<Level> destDim, int channel, BlockPos exclude) {
        Map<Integer, Set<BlockPos>> byChannel = PORTS.get(destDim);
        if (byChannel == null) {
            return null;
        }
        Set<BlockPos> list = byChannel.get(channel);
        if (list == null) {
            return null;
        }
        for (BlockPos pos : list) {
            if (!pos.equals(exclude)) {
                return pos;
            }
        }
        return null;
    }

    /** Queue a shipment from {@code fromDim}/{@code fromPos}; it materialises after {@code transitTicks}. */
    public static void ship(MinecraftServer server, List<ItemStack> items, ResourceKey<Level> fromDim,
            BlockPos fromPos, ResourceKey<Level> destDim, BlockPos destPos, int transitTicks) {
        long now = server.overworld().getGameTime();
        ShipmentState.get(server).add(new CargoManifest(items, fromDim, fromPos.immutable(), destDim,
                destPos.immutable(), now, now + Math.max(1, transitTicks), Optional.empty()));
    }

    /** Queue a haul that a Freight Train carries along {@code route}, taking {@code ticks}. */
    public static void shipByTrack(ServerLevel level, List<ItemStack> items, BlockPos fromPos, BlockPos destPos,
            TrackRoute route, long ticks) {
        MinecraftServer server = level.getServer();
        long now = server.overworld().getGameTime();
        TrainRun run = TrainRun.depart(level.getRandom().nextLong(), route, now, ticks);
        ShipmentState.get(server).add(new CargoManifest(items, level.dimension(), fromPos.immutable(),
                level.dimension(), destPos.immutable(), now, run.endTick(), Optional.of(run)));
    }

    /** Number of shipments currently in transit (for the dashboard). */
    public static int pendingCount(MinecraftServer server) {
        return ShipmentState.cached(server).count();
    }

    /** Whether the in-transit queue is at its hard cap (ports must stop launching). */
    public static boolean atCapacity(MinecraftServer server) {
        return pendingCount(server) >= NeroLogisticsConfig.maxPendingShipments();
    }

    /** Deliver any shipments whose arrival tick has passed. Call once per server tick. */
    public static void tick(MinecraftServer server) {
        LogisticsMetrics.tick(server); // daily attribution retention prune
        QuestHooks.tick(server); // server handle for hook-gate perks + drain of early opens
        RouteProviders.tickAll(server); // Nerospace flight-event drain + reconciliation (no-op when idle)
        RailNetwork.tick(server);
        TrainHauls.tick(server);
        TrainFreight.tick(server);
        long now = server.overworld().getGameTime();
        // The per-tick path reads the instance cached for this server; the full guarded accessor (which
        // also keeps the recovery backup fresh) runs once a second. Empty queue = no further work.
        ShipmentState state = now % STATE_REFRESH_TICKS == 0L ? ShipmentState.get(server)
                : ShipmentState.cached(server);
        if (state.count() == 0) {
            return;
        }
        for (CargoManifest manifest : state.drainDue(m -> now >= m.arrivalTick())) {
            deliver(server, manifest);
        }
    }

    private static void deliver(MinecraftServer server, CargoManifest manifest) {
        ServerLevel level = server.getLevel(manifest.destDim());
        if (level == null) {
            return; // destination dimension unavailable (v1: payload is dropped from tracking)
        }
        BlockPos pos = manifest.destPos();
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        boolean forcedHere = false;
        try {
            // setChunkForced returns whether the forced set actually changed. If the chunk was
            // already force-loaded by something else (/forceload, a quarry, another mod), we must
            // not un-force it afterwards — only release what this delivery itself forced.
            forcedHere = level.setChunkForced(cx, cz, true); // momentary — only for this delivery
            Container dest = InventoryTransfer.containerAt(level, pos);
            for (ItemStack stack : manifest.items()) {
                if (stack.isEmpty()) {
                    continue;
                }
                int moved = dest != null ? InventoryTransfer.insert(dest, Direction.DOWN, stack, stack.getCount()) : 0;
                if (moved < stack.getCount()) {
                    ItemStack remainder = stack.copyWithCount(stack.getCount() - moved);
                    Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, remainder);
                }
            }
            LogisticsMetrics.recordShipmentDelivered(level);
            // Companion clients: "cargo landed". A manifest carries no owner, so this can only ever be
            // a broadcast — see NeroLogisticsLinkEvents for what that payload is allowed to contain.
            NeroLogisticsLinkEvents.shipmentArrived(manifest);
            TrainStationBlock.lowerArm(level, pos);
        } finally {
            if (forcedHere) {
                level.setChunkForced(cx, cz, false);
            }
        }
    }
}
