package za.co.neroland.nerologistics.rail;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

/** Track Junction: a turntable that joins track on all four sides. A train takes the shortest way through. */
public class TrackJunctionBlock extends TrackBlock {

    public static final MapCodec<TrackJunctionBlock> CODEC = BlockCodecs.simple(TrackJunctionBlock::new);

    public TrackJunctionBlock(Properties properties) {
        super(properties);
    }

    protected MapCodec<TrackJunctionBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockState laid(Level level, BlockPos pos, Direction facing) {
        return defaultBlockState();
    }
}
