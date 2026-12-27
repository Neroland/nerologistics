package za.co.neroland.nerologistics.rail;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;

/** How long a haul takes. Station hauls and colony freight share these rules. */
public final class TrainTimes {

    /** The longest a haul without track may take. */
    private static final long LONGEST = 1_728_000L;

    private TrainTimes() {
    }

    /** How long a Freight Train takes for {@code route}. */
    public static long byTrack(TrackRoute route) {
        return Math.max(NeroLogisticsConfig.trainMinTransitTicks(),
                (long) route.end() * NeroLogisticsConfig.trackedTicksPerBlock());
    }

    /** How long a haul without track takes, in a straight line. */
    public static long withoutTrack(BlockPos from, BlockPos to) {
        double distance = Math.sqrt(from.distSqr(to));
        return Math.max(NeroLogisticsConfig.trainMinTransitTicks(),
                Math.min((long) (distance * NeroLogisticsConfig.trainTicksPerBlock()), LONGEST));
    }

    /** Whether a haul without track reaches from one station to the other. */
    public static boolean inRange(BlockPos from, BlockPos to) {
        double range = NeroLogisticsConfig.trainMaxRange();
        return from.distSqr(to) <= range * range;
    }
}
