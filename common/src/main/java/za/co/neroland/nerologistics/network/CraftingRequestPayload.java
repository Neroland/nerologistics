package za.co.neroland.nerologistics.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.menu.StorageTerminalMenu;

/**
 * Client to server: something done on the terminal's Craft tab. The server plans from its own storage and
 * cards, so the client only names an item, an amount or a job.
 *
 * @param containerId the open terminal's container id
 * @param action      what to do
 * @param item        the item to make (empty for {@link Action#CANCEL})
 * @param number      how many to make, or the job to cancel
 */
public record CraftingRequestPayload(int containerId, Action action, ItemStack item, int number)
        implements CustomPacketPayload {

    public enum Action {
        /** Work the order out and send the steps back. */
        PREVIEW,
        /** Queue the order. */
        START,
        /** Drop a queued order; what it already made stays in storage. */
        CANCEL;

        static final Action[] VALUES = values();
    }

    //? if >=1.20.5 {
    public static final Type<CraftingRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_request"));
    //?} else {
    /*public static final Type<CraftingRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_request"), CraftingRequestPayload.class);
    *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, CraftingRequestPayload> STREAM_CODEC =
            StreamCodec.of(CraftingRequestPayload::write, CraftingRequestPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, CraftingRequestPayload payload) {
        buf.writeVarInt(payload.containerId);
        buf.writeByte(payload.action.ordinal());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.item);
        buf.writeVarInt(payload.number);
    }

    private static CraftingRequestPayload read(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        Action action = Action.VALUES[Math.min(buf.readUnsignedByte(), Action.VALUES.length - 1)];
        ItemStack item = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        return new CraftingRequestPayload(containerId, action, item, buf.readVarInt());
    }

    /** Server side: only the sender's own open, still reachable terminal is acted on. */
    public static void handle(CraftingRequestPayload payload, ServerPlayer player) {
        if (player.containerMenu instanceof StorageTerminalMenu menu && menu.containerId == payload.containerId
                && menu.stillValid(player)) {
            menu.handleCrafting(payload);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
