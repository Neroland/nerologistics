package za.co.neroland.nerologistics.ship;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import za.co.neroland.nerologistics.rail.TrainRun;

/**
 * An in-transit shipment (rocket cargo or train haul): its payload, the source and destination
 * endpoints (dimension + block position), and the departure/arrival game ticks. Held durably in
 * {@link ShipmentState} for the transit duration — no chunks are kept loaded meanwhile, and a
 * shipment in flight survives a server restart (arrival ticks are absolute overworld game time,
 * which persists, so timers resume exactly where they left off).
 *
 * <p>POPIA/GDPR: a manifest stores payload, dimensions, positions and ticks only — never a player
 * name or UUID.
 *
 * @param run the Freight Train that carries it along the track, or empty for everything else
 */
public record CargoManifest(List<ItemStack> items, ResourceKey<Level> fromDim, BlockPos fromPos,
        ResourceKey<Level> destDim, BlockPos destPos, long departureTick, long arrivalTick, Optional<TrainRun> run) {

    /** Codec for durable persistence via {@link ShipmentState}; item components ride along. */
    public static final Codec<CargoManifest> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items").forGetter(CargoManifest::items),
            Level.RESOURCE_KEY_CODEC.fieldOf("from_dim").forGetter(CargoManifest::fromDim),
            BlockPos.CODEC.fieldOf("from_pos").forGetter(CargoManifest::fromPos),
            Level.RESOURCE_KEY_CODEC.fieldOf("dest_dim").forGetter(CargoManifest::destDim),
            BlockPos.CODEC.fieldOf("dest_pos").forGetter(CargoManifest::destPos),
            Codec.LONG.fieldOf("departure").forGetter(CargoManifest::departureTick),
            Codec.LONG.fieldOf("arrival").forGetter(CargoManifest::arrivalTick),
            TrainRun.CODEC.optionalFieldOf("train").forGetter(CargoManifest::run)
    ).apply(inst, CargoManifest::new));

    /** The same shipment on a changed timetable. */
    public CargoManifest withRun(TrainRun next, long arrival) {
        return new CargoManifest(this.items, this.fromDim, this.fromPos, this.destDim, this.destPos,
                this.departureTick, arrival, Optional.of(next));
    }
}
