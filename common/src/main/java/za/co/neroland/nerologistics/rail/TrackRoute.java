package za.co.neroland.nerologistics.rail;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * A way along the track from one station to another, as the corners between straight runs (level or climbing).
 * Block {@code 0} lies beside the station the train leaves. Pure.
 */
public final class TrackRoute {

    public static final Codec<TrackRoute> CODEC =
            BlockPos.CODEC.listOf().xmap(TrackRoute::new, TrackRoute::corners);

    /** Height of the rail's top above the bottom of its block. */
    private static final double RAIL_TOP = 3.0D / 16.0D;

    private final List<BlockPos> corners;
    /** The index of every corner along the route. */
    private final int[] at;

    /** A route through {@code corners}; use {@link #of} for a list of every block. */
    public TrackRoute(List<BlockPos> corners) {
        this.corners = List.copyOf(corners);
        this.at = new int[this.corners.size()];
        for (int i = 1; i < this.at.length; i++) {
            this.at[i] = this.at[i - 1] + blocks(this.corners.get(i - 1), this.corners.get(i));
        }
    }

    /** The middle of a level piece of track at {@code pos}, on top of the rail. */
    public static Vec3 onRail(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0D, RAIL_TOP, 0.0D);
    }

    /** The route over every block of {@code path}, in order. */
    public static TrackRoute of(List<BlockPos> path) {
        List<BlockPos> corners = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            BlockPos here = path.get(i).immutable();
            boolean inside = i > 0 && i < path.size() - 1
                    && here.subtract(path.get(i - 1)).equals(path.get(i + 1).subtract(here));
            if (!inside) {
                corners.add(here);
            }
        }
        return new TrackRoute(corners);
    }

    private static int blocks(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
    }

    public List<BlockPos> corners() {
        return this.corners;
    }

    /** How many blocks of track the route covers. */
    public int length() {
        return this.at.length == 0 ? 0 : this.at[this.at.length - 1] + 1;
    }

    /** The index of the last block. */
    public int end() {
        return Math.max(0, length() - 1);
    }

    /** The block at {@code index}, clamped to the route. */
    public BlockPos block(int index) {
        int i = Math.max(0, Math.min(index, end()));
        int leg = leg(i);
        BlockPos from = this.corners.get(leg);
        if (leg == this.corners.size() - 1) {
            return from;
        }
        BlockPos to = this.corners.get(leg + 1);
        int done = i - this.at[leg];
        return from.offset(Integer.signum(to.getX() - from.getX()) * done,
                Integer.signum(to.getY() - from.getY()) * done, Integer.signum(to.getZ() - from.getZ()) * done);
    }

    private int leg(int index) {
        int low = 0;
        int high = this.at.length - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (this.at[mid] <= index) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    /** The index of {@code pos}, or -1 when the route does not cross it. */
    public int indexOf(BlockPos pos) {
        for (int leg = 0; leg < this.corners.size(); leg++) {
            BlockPos from = this.corners.get(leg);
            if (from.equals(pos)) {
                return this.at[leg];
            }
            if (leg + 1 < this.corners.size()) {
                int index = this.at[leg] + blocks(from, pos);
                if (index < this.at[leg + 1] && block(index).equals(pos)) {
                    return index;
                }
            }
        }
        return -1;
    }

    /** Whether the block at {@code index} is a slope: the lower one of two that differ in height. */
    private boolean slope(int index) {
        int y = block(index).getY();
        return index > 0 && block(index - 1).getY() > y || index < end() && block(index + 1).getY() > y;
    }

    private Vec3 middle(int index) {
        BlockPos pos = block(index);
        return new Vec3(pos.getX() + 0.5D, pos.getY() + RAIL_TOP + (slope(index) ? 0.5D : 0.0D), pos.getZ() + 0.5D);
    }

    /** The edge a train crosses between the blocks at {@code index} and {@code index + 1}. */
    private Vec3 edge(int index) {
        BlockPos a = block(index);
        BlockPos b = block(index + 1);
        return new Vec3((a.getX() + b.getX()) / 2.0D + 0.5D, Math.max(a.getY(), b.getY()) + RAIL_TOP,
                (a.getZ() + b.getZ()) / 2.0D + 0.5D);
    }

    /**
     * Where a train stands after {@code distance} blocks: on the top of the rail, following slopes and cutting curves
     * smoothly. Whole numbers are the middles of blocks.
     */
    public Vec3 point(double distance) {
        double d = Math.max(0.0D, Math.min(distance, end()));
        int index = (int) Math.floor(d + 0.5D);
        double part = d + 0.5D - index; // 0 at the edge it came in by, 1 at the edge it leaves by
        Vec3 in = index > 0 ? edge(index - 1) : middle(index);
        Vec3 mid = middle(index);
        Vec3 out = index < end() ? edge(index) : middle(index);
        if (index == 0 || index == end()) {
            return part < 0.5D ? in.lerp(mid, part * 2.0D) : mid.lerp(out, part * 2.0D - 1.0D);
        }
        // A curve pulled towards the middle: a straight line on a straight piece, an arc on a corner.
        return in.lerp(mid, part).lerp(mid.lerp(out, part), part);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TrackRoute route && route.corners.equals(this.corners);
    }

    @Override
    public int hashCode() {
        return this.corners.hashCode();
    }

    @Override
    public String toString() {
        return "TrackRoute[" + length() + " blocks, " + this.corners.size() + " corners]";
    }
}
