package za.co.neroland.nerologistics.rail;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

/**
 * The track of one dimension, kept in memory so a route can be found without loading a chunk. Saved as straight runs
 * ({@link #encode()}). Positions and shapes only: nothing about who laid a piece. Pure.
 */
public final class RailGraph implements TrackView {

    /** The most track one dimension remembers. */
    public static final int MAX_TRACK = 65_536;
    /** The longest route a train takes, in blocks of track. */
    public static final int MAX_ROUTE = 8_192;

    private static final byte NONE = -1;
    private static final long START = Long.MIN_VALUE;

    private final Long2ByteOpenHashMap track = new Long2ByteOpenHashMap();
    private int version;

    public RailGraph() {
        this.track.defaultReturnValue(NONE);
    }

    @Override
    @Nullable
    public TrackShape at(BlockPos pos) {
        return TrackShape.byOrdinal(this.track.get(pos.asLong()));
    }

    public int size() {
        return this.track.size();
    }

    public boolean isFull() {
        return this.track.size() >= MAX_TRACK;
    }

    /** Goes up by one on every change, so a found route can be kept until the track changes. */
    public int version() {
        return this.version;
    }

    /** Records a piece. False when nothing changed: already known, or the map is full. */
    public boolean put(BlockPos pos, TrackShape shape) {
        long key = pos.asLong();
        byte old = this.track.get(key);
        if (old == shape.ordinal() || old == NONE && isFull()) {
            return false;
        }
        this.track.put(key, (byte) shape.ordinal());
        this.version++;
        return true;
    }

    /** Forgets a piece. False when there was none. */
    public boolean remove(BlockPos pos) {
        if (this.track.remove(pos.asLong()) == NONE) {
            return false;
        }
        this.version++;
        return true;
    }

    /**
     * The shortest way from any of {@code starts} to any of {@code goals}, both included, or {@code null} when the
     * track does not join them within {@code maxLength} blocks.
     */
    @Nullable
    public List<BlockPos> route(Collection<BlockPos> starts, Collection<BlockPos> goals, int maxLength) {
        Set<BlockPos> wanted = new HashSet<>(goals);
        Long2LongOpenHashMap cameFrom = new Long2LongOpenHashMap();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
        for (BlockPos start : starts) {
            if (at(start) != null && !cameFrom.containsKey(start.asLong())) {
                cameFrom.put(start.asLong(), START);
                frontier.add(start.immutable());
            }
        }
        for (int length = 1; length <= maxLength && !frontier.isEmpty(); length++) {
            for (int left = frontier.size(); left > 0; left--) {
                BlockPos here = frontier.remove();
                if (wanted.contains(here)) {
                    return walkBack(cameFrom, here);
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos there = next(here, side);
                    if (there != null && !cameFrom.containsKey(there.asLong())) {
                        cameFrom.put(there.asLong(), here.asLong());
                        frontier.add(there);
                    }
                }
            }
        }
        return null;
    }

    private static List<BlockPos> walkBack(Long2LongOpenHashMap cameFrom, BlockPos end) {
        List<BlockPos> path = new ArrayList<>();
        for (long at = end.asLong(); at != START; at = cameFrom.get(at)) {
            path.add(BlockPos.of(at));
        }
        Collections.reverse(path);
        return path;
    }

    /** Every piece joined to one of {@code starts}, nearest first. */
    public List<BlockPos> reachable(Collection<BlockPos> starts) {
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos start : starts) {
            if (at(start) != null && seen.add(start)) {
                out.add(start);
            }
        }
        for (int i = 0; i < out.size(); i++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos there = next(out.get(i), side);
                if (there != null && seen.add(there)) {
                    out.add(there);
                }
            }
        }
        return out;
    }

    /**
     * Where a broken line ends: the loose end nearest to where it should go, or without one the nearest piece. Null
     * when the two sides are joined after all.
     */
    @Nullable
    public BlockPos brokenAt(Collection<BlockPos> starts, Collection<BlockPos> goals) {
        BlockPos best = null;
        boolean bestLoose = false;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : reachable(starts)) {
            if (goals.contains(pos)) {
                return null;
            }
            boolean loose = looseEnd(pos) && !starts.contains(pos);
            double distance = goals.stream().mapToDouble(pos::distSqr).min().orElse(0.0D);
            if (best == null || loose && !bestLoose || loose == bestLoose && distance < bestDistance) {
                best = pos;
                bestLoose = loose;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Whether the piece at {@code pos} has an open side that leads nowhere. A junction's spare sides do not count. */
    public boolean looseEnd(BlockPos pos) {
        TrackShape shape = at(pos);
        if (shape == null) {
            return false;
        }
        int joins = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (next(pos, side) != null) {
                joins++;
            }
        }
        return joins < 2;
    }

    // --- saving -------------------------------------------------------------

    /** The track as pairs of longs: where a run starts, then its shape (low byte) and its length. */
    public long[] encode() {
        long[] starts = this.track.keySet().toLongArray();
        Arrays.sort(starts);
        long[] out = new long[starts.length * 2];
        int used = 0;
        for (long start : starts) {
            byte shape = this.track.get(start);
            BlockPos step = step(shape);
            if (step != null && this.track.get(offset(start, step, -1)) == shape) {
                continue; // inside a run that starts elsewhere
            }
            long length = 1;
            if (step != null) {
                for (long at = offset(start, step, 1); this.track.get(at) == shape; at = offset(at, step, 1)) {
                    length++;
                }
            }
            out[used++] = start;
            out[used++] = length << 8 | shape;
        }
        return Arrays.copyOf(out, used);
    }

    /** Reads {@link #encode()} back. Anything unknown is skipped, and the size limit holds. */
    public static RailGraph decode(long[] runs) {
        RailGraph graph = new RailGraph();
        for (int i = 0; i + 1 < runs.length; i += 2) {
            int shape = (int) (runs[i + 1] & 0xFF);
            if (TrackShape.byOrdinal(shape) == null) {
                continue;
            }
            BlockPos step = step((byte) shape);
            long length = step == null ? 1 : runs[i + 1] >>> 8;
            long at = runs[i];
            for (long n = 0; n < length && !graph.isFull(); n++) {
                graph.track.put(at, (byte) shape);
                if (step != null) {
                    at = offset(at, step, 1);
                }
            }
        }
        return graph;
    }

    /** Which way a run of this shape continues, or {@code null} for a curve or a junction. */
    @Nullable
    private static BlockPos step(byte ordinal) {
        TrackShape shape = TrackShape.byOrdinal(ordinal);
        return shape == null ? null : switch (shape) {
            case NORTH_SOUTH -> new BlockPos(0, 0, 1);
            case EAST_WEST -> new BlockPos(1, 0, 0);
            case ASCENDING_NORTH -> new BlockPos(0, 1, -1);
            case ASCENDING_SOUTH -> new BlockPos(0, 1, 1);
            case ASCENDING_EAST -> new BlockPos(1, 1, 0);
            case ASCENDING_WEST -> new BlockPos(-1, 1, 0);
            default -> null;
        };
    }

    private static long offset(long pos, BlockPos step, int times) {
        return BlockPos.offset(pos, step.getX() * times, step.getY() * times, step.getZ() * times);
    }

    /** For tests: every piece. */
    Long2ByteMap pieces() {
        return this.track;
    }
}
