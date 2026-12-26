package za.co.neroland.nerologistics.rail;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerologistics.registry.ModBlocks;

/** Freight Track: one magnetic rail that turns and climbs by itself to meet the track around it. */
public class FreightTrackBlock extends TrackBlock {

    public static final EnumProperty<TrackShape> SHAPE =
            EnumProperty.create("shape", TrackShape.class, shape -> shape != TrackShape.CROSS);

    public static final MapCodec<FreightTrackBlock> CODEC = BlockCodecs.simple(FreightTrackBlock::new);

    private static final VoxelShape FOOT = box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape NORTH = Shapes.or(FOOT, box(0, 3, 0, 16, 11, 8));
    private static final VoxelShape SOUTH = Shapes.or(FOOT, box(0, 3, 8, 16, 11, 16));
    private static final VoxelShape EAST = Shapes.or(FOOT, box(8, 3, 0, 16, 11, 16));
    private static final VoxelShape WEST = Shapes.or(FOOT, box(0, 3, 0, 8, 11, 16));

    public FreightTrackBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SHAPE, TrackShape.NORTH_SOUTH));
    }

    protected MapCodec<FreightTrackBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SHAPE);
    }

    @Override
    protected BlockState laid(Level level, BlockPos pos, Direction facing) {
        return shaped(level, pos, facing);
    }

    /** The piece of Freight Track that a player looking along {@code facing} lays at {@code pos}. */
    public static BlockState shaped(Level level, BlockPos pos, Direction facing) {
        return ModBlocks.FREIGHT_TRACK.get().defaultBlockState().setValue(SHAPE,
                TrackLayout.choose(at -> RailNetwork.shapeOf(level.getBlockState(at)), pos, facing));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SHAPE, state.getValue(SHAPE).rotate(rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SHAPE, state.getValue(SHAPE).mirror(mirror));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(SHAPE)) {
            case ASCENDING_NORTH -> NORTH;
            case ASCENDING_SOUTH -> SOUTH;
            case ASCENDING_EAST -> EAST;
            case ASCENDING_WEST -> WEST;
            default -> FOOT;
        };
    }
}
