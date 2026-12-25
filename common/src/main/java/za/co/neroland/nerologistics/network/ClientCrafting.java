package za.co.neroland.nerologistics.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

/**
 * Client-side mailbox for the Craft tab, keyed by container id like {@link ClientStorageTerminal}: the
 * payload handlers stay free of client classes and the open screen collects its own.
 */
public final class ClientCrafting {

    private static final Map<Integer, CraftingStatePayload> STATES = new ConcurrentHashMap<>();
    private static final Map<Integer, CraftingPlanPayload> PLANS = new ConcurrentHashMap<>();

    private ClientCrafting() {
    }

    public static void accept(CraftingStatePayload payload) {
        STATES.put(payload.containerId(), payload);
    }

    public static void accept(CraftingPlanPayload payload) {
        PLANS.put(payload.containerId(), payload);
    }

    @Nullable
    public static CraftingStatePayload pollState(int containerId) {
        return STATES.remove(containerId);
    }

    @Nullable
    public static CraftingPlanPayload pollPlan(int containerId) {
        return PLANS.remove(containerId);
    }
}
