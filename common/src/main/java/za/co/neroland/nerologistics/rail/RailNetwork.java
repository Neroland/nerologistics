package za.co.neroland.nerologistics.rail;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

/**
 * The saved track map kept in step with the world. Track blocks report every change here; whatever slips past them
 * (a tool that places blocks silently, another mod's contraption) is put right when a route is asked for, when a
 * train passes or when a Track Gauge looks. Never loads a chunk. Server thread only.
 */
public final class RailNetwork {

    /** Times a route is looked for again after the world disagreed with the map. */
    private static final int REPAIRS = 8;
    /** Ticks between refreshes of the recovery copy. */
    private static final int REFRESH_TICKS = 1_200;

    private RailNetwork() {
    }

    /** The track shape of a block state, or {@code null} for anything that is not track. */
    @Nullable
    public static TrackShape shapeOf(BlockState state) {
        if (state.getBlock() instanceof FreightTrackBlock) {
            return state.getValue(FreightTrackBlock.SHAPE);
        }
        return state.getBlock() instanceof TrackJunctionBlock ? TrackShape.CROSS : null;
    }

    public static RailGraph graph(ServerLevel level) {
        return RailData.get(level).graph();
    }

    /** A piece of track was laid or reshaped. */
    public static void laid(ServerLevel level, BlockPos pos, TrackShape shape) {
        RailData data = RailData.get(level);
        if (data.graph().put(pos, shape)) {
            data.setDirty();
            TrainHauls.trackChanged(level, pos);
        }
    }

    /** A piece of track is gone. */
    public static void lifted(ServerLevel level, BlockPos pos) {
        RailData data = RailData.get(level);
        if (data.graph().remove(pos)) {
            data.setDirty();
            TrainHauls.trackChanged(level, pos);
        }
    }

    /**
     * Compares the map with the world at {@code pos}, when that chunk is loaded, and corrects the map. True when the
     * two agreed or nothing could be checked.
     */
    public static boolean check(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            return true;
        }
        TrackShape real = shapeOf(chunk.getBlockState(pos));
        if (real == graph(level).at(pos)) {
            return true;
        }
        if (real == null) {
            lifted(level, pos);
        } else {
            laid(level, pos, real);
        }
        return false;
    }

    /** The track beside a station: the pieces touching one of its four sides, at its own height. */
    public static List<BlockPos> beside(ServerLevel level, BlockPos station) {
        List<BlockPos> out = new ArrayList<>(4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = station.relative(side);
            check(level, pos);
            if (graph(level).at(pos) != null) {
                out.add(pos);
            }
        }
        return out;
    }

    /** The shortest route between two sets of track pieces, checked against every loaded chunk, or {@code null}. */
    @Nullable
    public static TrackRoute route(ServerLevel level, Collection<BlockPos> starts, Collection<BlockPos> goals) {
        for (int attempt = 0; attempt < REPAIRS; attempt++) {
            List<BlockPos> path = graph(level).route(starts, goals, RailGraph.MAX_ROUTE);
            if (path == null) {
                return null;
            }
            boolean agreed = true;
            for (BlockPos pos : path) {
                agreed &= check(level, pos);
            }
            if (agreed) {
                return TrackRoute.of(path);
            }
        }
        return null;
    }

    /**
     * Walks the track from {@code start} through loaded chunks and writes every piece it finds into the map, so a
     * line that was placed silently joins it. Returns how many pieces were missing or wrong.
     */
    public static int survey(ServerLevel level, BlockPos start) {
        TrackView world = pos -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk == null ? null : shapeOf(chunk.getBlockState(pos));
        };
        int fixed = check(level, start) ? 0 : 1;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
        seen.add(start);
        frontier.add(start);
        while (!frontier.isEmpty() && seen.size() <= RailGraph.MAX_ROUTE) {
            BlockPos here = frontier.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos there = world.next(here, side);
                if (there != null && seen.add(there)) {
                    fixed += check(level, there) ? 0 : 1;
                    frontier.add(there);
                }
            }
        }
        return fixed;
    }

    /** Once per server tick. */
    public static void tick(MinecraftServer server) {
        if (server.overworld().getGameTime() % REFRESH_TICKS != 0L) {
            return;
        }
        for (ResourceKey<Level> dimension : RailData.open()) {
            ServerLevel level = server.getLevel(dimension);
            if (level != null) {
                RailData.refresh(level);
            }
        }
    }
}
