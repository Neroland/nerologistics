package za.co.neroland.nerologistics.conduit;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerologistics.item.TrackGaugeItem;
import za.co.neroland.nerologistics.menu.MenuOpener;
import za.co.neroland.nerologistics.registry.ModBlockEntities;

/**
 * Train Station block — right-click opens its bulk chest GUI; <b>sneak</b>-right-click toggles load/unload.
 * An anvil-renamed station item sets the station's line on placement (used for routing). A server ticker
 * drives load-station hauling, and the loading arm swings down whenever cargo leaves or arrives.
 */
public class TrainStationBlock extends OrientedDeviceBlock {

    public static final MapCodec<TrainStationBlock> CODEC = BlockCodecs.simple(TrainStationBlock::new);

    /** The loading arm is down: a train is being loaded or unloaded. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** How long the arm stays down. */
    private static final int ARM_TICKS = 40;

    public TrainStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    /** Lowers the station's arm for a moment. Does nothing where nobody could see it. */
    public static void lowerArm(ServerLevel level, BlockPos pos) {
        if (!level.isPositionEntityTicking(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof TrainStationBlock station) {
            level.setBlock(pos, state.setValue(ACTIVE, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, station, ARM_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) {
            level.setBlock(pos, state.setValue(ACTIVE, false), Block.UPDATE_CLIENTS);
        }
    }

    //? if <1.21.5 {
    /*// From 1.21.5 the block entity reports this itself.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            za.co.neroland.nerologistics.freight.FreightDesk.cached(serverLevel.getServer())
                    .stationGone(serverLevel.dimension(), pos);
        }
    }
    *///?}

    protected MapCodec<TrainStationBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainStationBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        //? if >=1.20.5 {
        Component custom = stack.get(DataComponents.CUSTOM_NAME);
        //?} else {
        /*Component custom = stack.hasCustomHoverName() ? stack.getHoverName() : null;
        *///?}
        if (custom != null && level.getBlockEntity(pos) instanceof TrainStationBlockEntity station) {
            station.setLine(custom.getString());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player.getMainHandItem().getItem() instanceof TrackGaugeItem) {
            return InteractionResult.PASS; // the gauge reads the station
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof TrainStationBlockEntity station) {
            if (player.isShiftKeyDown()) {
                TrainStationBlockEntity.Mode mode = station.cycleMode();
                serverPlayer.sendSystemMessage(Component.translatable(
                        "block.nerologistics.train_station.mode",
                        Component.translatable("block.nerologistics.train_station.mode." + mode.name().toLowerCase())));
            } else {
                MenuOpener.open(serverPlayer, station);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.TRAIN_STATION.get(),
                (lvl, pos, st, be) -> TrainStationBlockEntity.serverTick(lvl, pos, st, be));
    }
}
