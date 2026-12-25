package za.co.neroland.nerologistics.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.craft.CraftNetwork;
import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.craft.CraftPlan;
import za.co.neroland.nerologistics.network.CraftingStatePayload.Amount;
import za.co.neroland.nerologistics.storage.ItemKey;

/**
 * Server to client: the answer to a preview or a start. A long plan sends its first steps and how many there
 * are in all.
 *
 * @param started whether the order was queued
 */
public record CraftingPlanPayload(int containerId, ItemKey target, int amount, CraftNetwork.Result result,
        boolean started, int totalSteps, List<StepLine> steps, List<Amount> missing) implements CustomPacketPayload {

    private static final int MAX_LINES = 64;
    private static final CraftNetwork.Result[] RESULTS = CraftNetwork.Result.values();

    /** One step: what comes out in all, and what goes in for that. */
    public record StepLine(Amount output, List<Amount> inputs) {
    }

    //? if >=1.20.5 {
    public static final Type<CraftingPlanPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_plan"));
    //?} else {
    /*public static final Type<CraftingPlanPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "crafting_plan"), CraftingPlanPayload.class);
    *///?}

    public static final StreamCodec<RegistryFriendlyByteBuf, CraftingPlanPayload> STREAM_CODEC =
            StreamCodec.of(CraftingPlanPayload::write, CraftingPlanPayload::read);

    public static CraftingPlanPayload of(int containerId, ItemKey target, int amount, CraftNetwork.Request request,
            boolean started) {
        CraftPlan<ItemKey, CraftPattern> plan = request.plan();
        List<StepLine> steps = new ArrayList<>();
        List<Amount> missing = new ArrayList<>();
        int total = 0;
        if (plan != null && !plan.tooLarge()) {
            total = plan.steps().size();
            for (CraftPlan.Step<CraftPattern> step : plan.steps().subList(0, Math.min(total, MAX_LINES))) {
                List<Amount> inputs = new ArrayList<>();
                step.recipe().inputs().forEach((item, count) -> inputs.add(new Amount(item, count * step.runs())));
                steps.add(new StepLine(new Amount(step.recipe().output(), step.recipe().outputCount() * step.runs()),
                        inputs));
            }
            for (Map.Entry<ItemKey, Long> entry : plan.missing().entrySet()) {
                if (missing.size() < MAX_LINES) {
                    missing.add(new Amount(entry.getKey(), entry.getValue()));
                }
            }
        }
        return new CraftingPlanPayload(containerId, target, amount, request.result(), started, total, steps, missing);
    }

    private static void write(RegistryFriendlyByteBuf buf, CraftingPlanPayload payload) {
        buf.writeVarInt(payload.containerId);
        CraftingStatePayload.writeItem(buf, payload.target);
        buf.writeVarInt(payload.amount);
        buf.writeByte(payload.result.ordinal());
        buf.writeBoolean(payload.started);
        buf.writeVarInt(payload.totalSteps);
        buf.writeVarInt(payload.steps.size());
        for (StepLine step : payload.steps) {
            Amount.write(buf, step.output);
            Amount.writeAll(buf, step.inputs);
        }
        Amount.writeAll(buf, payload.missing);
    }

    private static CraftingPlanPayload read(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        ItemKey target = CraftingStatePayload.readItem(buf);
        int amount = buf.readVarInt();
        CraftNetwork.Result result = RESULTS[Math.min(buf.readUnsignedByte(), RESULTS.length - 1)];
        boolean started = buf.readBoolean();
        int total = buf.readVarInt();
        int count = buf.readVarInt();
        List<StepLine> steps = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            steps.add(new StepLine(Amount.read(buf), Amount.readAll(buf)));
        }
        return new CraftingPlanPayload(containerId, target, amount, result, started, total, steps,
                Amount.readAll(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
