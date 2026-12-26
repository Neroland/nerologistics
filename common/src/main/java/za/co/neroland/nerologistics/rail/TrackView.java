package za.co.neroland.nerologistics.rail;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

/** Something that knows which shape of track lies at a position: the saved map, the world, or a test. */
@FunctionalInterface
public interface TrackView {

    /** The track at {@code pos}, or {@code null} when there is none. */
    @Nullable
    TrackShape at(BlockPos pos);

    /**
     * The track a train reaches by leaving {@code pos} on {@code side}, or {@code null}. Two pieces are joined only
     * when each of them opens towards the other, at the same height or over one slope.
     */
    @Nullable
    default BlockPos next(BlockPos pos, Direction side) {
        TrackShape here = at(pos);
        if (here == null || !here.opens(side)) {
            return null;
        }
        Direction back = side.getOpposite();
        BlockPos beside = pos.relative(side);
        if (here.climbs(side)) {
            BlockPos above = beside.above();
            TrackShape there = at(above);
            return there != null && there.opens(back) && !there.climbs(back) ? above : null;
        }
        TrackShape level = at(beside);
        if (level != null) {
            return level.opens(back) && !level.climbs(back) ? beside : null;
        }
        BlockPos below = beside.below();
        TrackShape lower = at(below);
        return lower != null && lower.climbs(back) ? below : null;
    }

    /** Whether {@code a} and {@code b} are neighbouring pieces a train can run between. */
    default boolean joined(BlockPos a, BlockPos b) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (b.equals(next(a, side))) {
                return true;
            }
        }
        return false;
    }
}
