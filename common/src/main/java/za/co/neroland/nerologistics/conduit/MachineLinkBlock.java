package za.co.neroland.nerologistics.conduit;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerologistics.menu.MenuOpener;
import za.co.neroland.nerologistics.registry.ModBlockEntities;

/** The Machine Link: a clamp whose jaws point at the machine it was placed against, on any of the six sides. */
public class MachineLinkBlock extends BaseEntityBlock {

    /** Where the jaws point: at the machine. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public static final MapCodec<MachineLinkBlock> CODEC = BlockCodecs.simple(MachineLinkBlock::new);

    /** Body (the duct side) and jaws (the machine side) for each direction the jaws point. */
    private static final Map<Direction, VoxelShape> SHAPES = shapes();

    public MachineLinkBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    private static Map<Direction, VoxelShape> shapes() {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.values()) {
            shapes.put(facing, Shapes.or(box(facing, 3, 7, 16), box(facing, 1, 0, 7)));
        }
        return shapes;
    }

    /** A square box {@code inset} from the sides, between two depths measured from the machine's face. */
    private static VoxelShape box(Direction facing, int inset, int from, int to) {
        double lo = inset;
        double hi = 16 - inset;
        return switch (facing) {
            case NORTH -> Block.box(lo, lo, from, hi, hi, to);
            case SOUTH -> Block.box(lo, lo, 16 - to, hi, hi, 16 - from);
            case WEST -> Block.box(from, lo, lo, to, hi, hi);
            case EAST -> Block.box(16 - to, lo, lo, 16 - from, hi, hi);
            case DOWN -> Block.box(lo, from, lo, hi, to, hi);
            case UP -> Block.box(lo, 16 - to, lo, hi, 16 - from, hi);
        };
    }

    protected MapCodec<MachineLinkBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineLinkBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof MenuProvider provider) {
            MenuOpener.open(serverPlayer, provider);
        }
        return InteractionResult.SUCCESS;
    }

    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MachineLinkBlockEntity link) {
            link.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    *///?}
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.MACHINE_LINK.get(),
                (lvl, pos, st, be) -> MachineLinkBlockEntity.serverTick(lvl, pos, st, be));
    }
}
