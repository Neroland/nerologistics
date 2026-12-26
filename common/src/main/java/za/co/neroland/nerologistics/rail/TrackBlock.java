package za.co.neroland.nerologistics.rail;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/**
 * What Freight Track and the Track Junction share: they lie on solid ground, can lie under water, have no block
 * entity, and report every change to the saved track map ({@link RailNetwork}).
 */
public abstract class TrackBlock extends Block implements SimpleWaterloggedBlock {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape FLAT = box(0, 0, 0, 16, 3, 16);

    protected TrackBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    /** The state for a new piece, before water. */
    protected abstract BlockState laid(Level level, BlockPos pos, Direction facing);

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level instanceof ServerLevel serverLevel && RailNetwork.graph(serverLevel).isFull()) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("block.nerologistics.freight_track.full",
                        RailGraph.MAX_TRACK));
            }
            return null;
        }
        boolean wet = level.getFluidState(pos).getType() == Fluids.WATER;
        return laid(level, pos, context.getHorizontalDirection()).setValue(WATERLOGGED, wet);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        TrackShape shape = RailNetwork.shapeOf(state);
        if (!(level instanceof ServerLevel serverLevel) || shape == null) {
            return;
        }
        RailNetwork.laid(serverLevel, pos, shape);
        if (!oldState.is(state.getBlock())) {
            bendNeighbours(serverLevel, pos, shape);
        }
    }

    /** Turns the loose ends this piece points at, so they point back. */
    private static void bendNeighbours(ServerLevel level, BlockPos pos, TrackShape shape) {
        TrackView world = at -> RailNetwork.shapeOf(level.getBlockState(at));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!shape.opens(side) || world.next(pos, side) != null) {
                continue;
            }
            Direction back = side.getOpposite();
            BlockPos beside = pos.relative(side);
            if (shape.climbs(side)) {
                bend(level, world, beside.above(), back, false);
            } else if (!bend(level, world, beside, back, false)) {
                bend(level, world, beside.below(), back, true);
            }
        }
    }

    private static boolean bend(ServerLevel level, TrackView world, BlockPos pos, Direction side, boolean climbs) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof FreightTrackBlock)) {
            return false;
        }
        TrackShape shape = TrackLayout.bent(world, pos, side, climbs);
        if (shape == null) {
            return false;
        }
        level.setBlock(pos, state.setValue(FreightTrackBlock.SHAPE, shape), Block.UPDATE_ALL);
        return true;
    }

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (RailNetwork.shapeOf(level.getBlockState(pos)) == null) {
            RailNetwork.lifted(level, pos);
        }
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerLevel serverLevel && RailNetwork.shapeOf(newState) == null) {
            RailNetwork.lifted(serverLevel, pos);
        }
    }
    *///?}

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportRigidBlock(level, pos.below());
    }

    //? if >=1.21.2 {
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level,
            net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }
    //?} else {
    /*@Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
            net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }
    *///?}

    @Override
    protected FluidState getFluidState(BlockState state) {
        //? if >=26.4 {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
        //?} else {
        /*return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        *///?}
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FLAT;
    }
}
