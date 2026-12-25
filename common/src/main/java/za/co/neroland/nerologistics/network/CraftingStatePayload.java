package za.co.neroland.nerologistics.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.storage.ItemKey;

/**
 * Server to client: what the network behind an open terminal can make, and its running orders. Sent when it
 * changes. Items and counts only, no player.
 */
public record CraftingStatePayload(int containerId, List<ItemKey> craftables, List<JobLine> jobs)
        implements CustomPacketPayload {

    /** The most craftable items one terminal lists. */
    public static final int MAX_CRAFTABLES = 1_024;
    /** Past this many bytes a long list ends early, so a packet never gets too large to arrive. */
    private static final int MAX_LIST_BYTES = 512 * 1_024;
    /** The most missing items listed per job. */
    public static final int MAX_MISSING = 6;

    /** One order; {@code waiting} means it has made no progress for a while. */
    public record JobLine(int id, ItemKey target, long amount, long done, long total, boolean waiting,
            List<Amount> missing) {
    }

    /** An item and how many of it. */
    public record Amount(ItemKey item, long count) {

        static void write(RegistryFriendlyByteBuf buf, Amount amount) {
            writeItem(buf, amount.item);
            buf.writeVarLong(amount.count);
        }

        static Amount read(RegistryFriendlyByteBuf buf) {
            return new Amount(readItem(buf), buf.readVarLong());
        }

        static void writeAll(RegistryFriendlyByteBuf buf, List<Amount> amounts) {
            buf.writeVarInt(amounts.size());
            amounts.forEach(amount -> write(buf, amount));
        }

        static List<Amount> readAll(RegistryFriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<Amount> amounts = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                amounts.add(read(buf));
            }
            return amounts;
        }
    }

    //? if >=1.20.5 {
    public static final Type<CraftingStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_state"));
    //?} else {
    /*public static final Type<CraftingStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_state"), CraftingStatePayload.class);
    *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, CraftingStatePayload> STREAM_CODEC =
            StreamCodec.of(CraftingStatePayload::write, CraftingStatePayload::read);

    static void writeItem(RegistryFriendlyByteBuf buf, ItemKey item) {
        ItemStack stack = item.prototype();
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
    }

    static ItemKey readItem(RegistryFriendlyByteBuf buf) {
        return ItemKey.of(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
    }

    /** Writes how many entries follow, as an int, and as many of {@code entries} as the byte limit allows. */
    static <T> void writeBounded(RegistryFriendlyByteBuf buf, List<T> entries, Consumer<T> writer) {
        int countAt = buf.writerIndex();
        buf.writeInt(0);
        int written = 0;
        for (T entry : entries) {
            if (buf.writerIndex() - countAt > MAX_LIST_BYTES) {
                break;
            }
            writer.accept(entry);
            written++;
        }
        buf.setInt(countAt, written);
    }

    private static void write(RegistryFriendlyByteBuf buf, CraftingStatePayload payload) {
        buf.writeVarInt(payload.containerId);
        writeBounded(buf, payload.craftables, item -> writeItem(buf, item));
        buf.writeVarInt(payload.jobs.size());
        for (JobLine job : payload.jobs) {
            buf.writeVarInt(job.id);
            writeItem(buf, job.target);
            buf.writeVarLong(job.amount);
            buf.writeVarLong(job.done);
            buf.writeVarLong(job.total);
            buf.writeBoolean(job.waiting);
            Amount.writeAll(buf, job.missing);
        }
    }

    private static CraftingStatePayload read(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int craftableCount = buf.readInt();
        List<ItemKey> craftables = new ArrayList<>();
        for (int i = 0; i < craftableCount; i++) {
            craftables.add(readItem(buf));
        }
        int jobCount = buf.readVarInt();
        List<JobLine> jobs = new ArrayList<>();
        for (int i = 0; i < jobCount; i++) {
            jobs.add(new JobLine(buf.readVarInt(), readItem(buf), buf.readVarLong(), buf.readVarLong(),
                    buf.readVarLong(), buf.readBoolean(), Amount.readAll(buf)));
        }
        return new CraftingStatePayload(containerId, craftables, jobs);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
