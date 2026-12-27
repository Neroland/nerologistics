package za.co.neroland.nerologistics.freight;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrainTimes;

/**
 * Which two stations a load of colony freight uses, and how long it takes. The rules are those of an ordinary haul: the
 * sending station's line decides, track wins over no track, the shortest way wins. A station's load or unload mode is
 * for its own buffer, which freight never touches, so either mode will do. Pure.
 *
 * @param route the way along the track, or empty for a haul without track
 */
record FreightPlan(BlockPos from, BlockPos to, Optional<TrackRoute> route) {

    /** The track as the planner sees it. */
    interface Track {
        /** The pieces of track that touch a station. */
        List<BlockPos> beside(BlockPos station);

        /** The shortest way from any start to any goal, or null. */
        @Nullable
        TrackRoute route(Collection<BlockPos> starts, Collection<BlockPos> goals);
    }

    long ticks() {
        return this.route.map(TrainTimes::byTrack).orElseGet(() -> TrainTimes.withoutTrack(this.from, this.to));
    }

    int maxStacks() {
        return this.route.isPresent() ? NeroLogisticsConfig.trackedBulkPerTrip()
                : NeroLogisticsConfig.trainBulkPerTrip();
    }

    /** Whether a station on line {@code asked} sends to one on line {@code offered}. */
    static boolean joins(String asked, String offered) {
        return asked.isEmpty() || asked.equalsIgnoreCase(offered);
    }

    /**
     * @param senders   the stations at the start, with their lines
     * @param receivers the stations at the end, with their lines
     */
    static Optional<FreightPlan> between(Map<BlockPos, String> senders, Map<BlockPos, String> receivers, Track track) {
        FreightPlan tracked = byTrack(senders, receivers, track);
        return Optional.ofNullable(tracked != null ? tracked : withoutTrack(senders, receivers));
    }

    @Nullable
    private static FreightPlan byTrack(Map<BlockPos, String> senders, Map<BlockPos, String> receivers, Track track) {
        // One search for each line, however many stations are on it.
        Map<String, Map<BlockPos, BlockPos>> starts = new HashMap<>();
        senders.forEach((station, line) -> {
            for (BlockPos piece : track.beside(station)) {
                starts.computeIfAbsent(line.toLowerCase(Locale.ROOT), key -> new HashMap<>())
                        .putIfAbsent(piece, station);
            }
        });
        FreightPlan best = null;
        for (Map.Entry<String, Map<BlockPos, BlockPos>> entry : starts.entrySet()) {
            Map<BlockPos, BlockPos> ends = new HashMap<>();
            receivers.forEach((station, line) -> {
                if (joins(entry.getKey(), line)) {
                    track.beside(station).forEach(piece -> ends.putIfAbsent(piece, station));
                }
            });
            TrackRoute route = ends.isEmpty() ? null : track.route(entry.getValue().keySet(), ends.keySet());
            if (route != null && (best == null || route.length() < best.route.orElseThrow().length())) {
                best = new FreightPlan(entry.getValue().get(route.block(0)), ends.get(route.block(route.end())),
                        Optional.of(route));
            }
        }
        return best;
    }

    @Nullable
    private static FreightPlan withoutTrack(Map<BlockPos, String> senders, Map<BlockPos, String> receivers) {
        FreightPlan best = null;
        for (Map.Entry<BlockPos, String> from : senders.entrySet()) {
            for (Map.Entry<BlockPos, String> to : receivers.entrySet()) {
                if (joins(from.getValue(), to.getValue()) && TrainTimes.inRange(from.getKey(), to.getKey())
                        && (best == null || from.getKey().distSqr(to.getKey()) < best.from.distSqr(best.to))) {
                    best = new FreightPlan(from.getKey(), to.getKey(), Optional.empty());
                }
            }
        }
        return best;
    }
}
