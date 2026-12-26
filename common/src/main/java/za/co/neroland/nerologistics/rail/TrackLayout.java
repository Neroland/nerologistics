package za.co.neroland.nerologistics.rail;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

/**
 * How track shapes itself: which way a new piece turns, and how a loose end beside it bends to meet it. A piece that
 * already joins two others is never bent. Pure; {@link FreightTrackBlock} applies it to the world.
 */
public final class TrackLayout {

    /** A way out of a new piece: a side, whether it climbs, and whether the track there already points here. */
    private record Exit(Direction side, boolean climbs, boolean ready) {
    }

    private TrackLayout() {
    }

    /** The shape for a new piece at {@code pos}, laid by someone looking along {@code facing}. */
    public static TrackShape choose(TrackView view, BlockPos pos, Direction facing) {
        List<Exit> exits = new ArrayList<>(4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Exit exit = exit(view, pos, side);
            if (exit != null) {
                exits.add(exit);
            }
        }
        TrackShape best = null;
        int bestScore = -1;
        for (int i = 0; i < exits.size(); i++) {
            Exit a = exits.get(i);
            for (int j = i + 1; j < exits.size(); j++) {
                Exit b = exits.get(j);
                TrackShape shape = TrackShape.joining(a.side(), a.climbs(), b.side(), b.climbs());
                if (shape == null) {
                    continue;
                }
                int score = (a.ready() ? 4 : 0) + (b.ready() ? 4 : 0) + (a.side() == b.side().getOpposite() ? 2 : 0)
                        + (a.side().getAxis() == facing.getAxis() ? 1 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = shape;
                }
            }
        }
        if (best != null) {
            return best;
        }
        Exit only = null;
        for (Exit exit : exits) {
            if (only == null || exit.ready() && !only.ready()
                    || exit.ready() == only.ready() && exit.side().getAxis() == facing.getAxis()) {
                only = exit;
            }
        }
        return only == null ? TrackShape.straight(facing, false) : TrackShape.straight(only.side(), only.climbs());
    }

    @Nullable
    private static Exit exit(TrackView view, BlockPos pos, Direction side) {
        BlockPos beside = pos.relative(side);
        Direction back = side.getOpposite();
        for (int rise = 0; rise <= 2; rise++) {
            // Level first, then a piece one block up, then one block down.
            BlockPos there = rise == 0 ? beside : rise == 1 ? beside.above() : beside.below();
            TrackShape shape = view.at(there);
            if (shape == null) {
                continue;
            }
            boolean mustClimb = rise == 2;
            if (shape.opens(back) && shape.climbs(back) == mustClimb) {
                return new Exit(side, rise == 1, true);
            }
            if (bent(view, there, back, mustClimb) != null) {
                return new Exit(side, rise == 1, false);
            }
        }
        return null;
    }

    /**
     * The shape the piece at {@code pos} takes to also open on {@code side} (climbing or level) without losing a join
     * it already has, or {@code null} when it cannot.
     */
    @Nullable
    public static TrackShape bent(TrackView view, BlockPos pos, Direction side, boolean climbs) {
        TrackShape shape = view.at(pos);
        if (shape == null || shape == TrackShape.CROSS) {
            return null;
        }
        Direction kept = null;
        for (Direction other : Direction.Plane.HORIZONTAL) {
            if (view.next(pos, other) == null) {
                continue;
            }
            if (kept != null) {
                return null; // both ends are in use
            }
            kept = other;
        }
        if (kept == null) {
            return TrackShape.straight(side, climbs);
        }
        return TrackShape.joining(kept, shape.climbs(kept), side, climbs);
    }
}
