package za.co.neroland.nerologistics.link;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.rail.TrainRun;
import za.co.neroland.nerologistics.ship.CargoManifest;
import za.co.neroland.nerologistics.ship.ShipmentState;

/**
 * The {@code trains} section: hauls under way on Freight Track from or to a train station in the requester's reach. It
 * gives lengths, amounts and times, never a position. Server thread only.
 */
final class NeroLogisticsLinkTrains {

    private static final int MAX_TRAINS = 64;

    private NeroLogisticsLinkTrains() {
    }

    static void snapshot(JsonObject root, MinecraftServer server, @Nullable NeroLogisticsLinkAccess.Reach reach) {
        JsonArray trains = new JsonArray();
        root.add("trains", trains);
        if (reach == null) {
            return;
        }
        long now = server.overworld().getGameTime();
        int wait = NeroLogisticsConfig.trainWaitTicks();
        for (CargoManifest manifest : ShipmentState.cached(server).snapshot()) {
            if (trains.size() >= MAX_TRAINS) {
                return;
            }
            if (manifest.run().isPresent() && manifest.destDim().equals(reach.level().dimension())
                    && (reach.covers(manifest.fromPos()) || reach.covers(manifest.destPos()))) {
                trains.add(row(manifest, manifest.run().get(), now, wait));
            }
        }
    }

    /** One train as the app sees it. Pure. */
    static JsonObject row(CargoManifest manifest, TrainRun run, long now, int wait) {
        TrainRun.Phase phase = run.phase(now, wait);
        long eta = Math.max(0L, manifest.arrivalTick() - now);
        JsonObject row = new JsonObject();
        row.addProperty("id", Long.toHexString(run.id()));
        row.addProperty("track_blocks", run.route().length());
        row.addProperty("progress", run.route().end() == 0 ? 1.0D
                : Math.min(1.0D, run.distance(now) / run.route().end()));
        row.addProperty("stacks", manifest.items().size());
        row.addProperty("items", manifest.items().stream().mapToInt(stack -> stack.getCount()).sum());
        row.addProperty("state", phase.name());
        row.addProperty("eta_ticks", eta);
        row.addProperty("eta_seconds", eta / 20L);
        return row;
    }
}
