package za.co.neroland.nerologistics.registry;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.registry.RegistrationProvider.RegistryEntry;

/**
 * NeroLogistics' own dedicated creative tab, registered cross-loader via {@link RegistrationProvider}
 * (mirroring Nerotech/Nerospace — each mod gets its own tab rather than pouring into Core's shared one).
 */
public final class ModCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroLogisticsCommon.MOD_ID);

    public static final RegistryEntry<CreativeModeTab> NEROLOGISTICS = TABS.register("nerologistics",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerologistics"))
                    .icon(() -> {
                        ItemLike icon = resolve(ModItems.ITEM_DUCT_ITEM);
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> ModItems.creativeContents().forEach(entry -> {
                        ItemLike item = resolve(entry);
                        if (item != null) {
                            output.accept(item);
                        }
                    }))
                    .build());

    private ModCreativeTab() {
    }

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    /**
     * Resolves a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that
     * joins a server without NeroLogistics has every NeroLogistics id removed by registry sync, so
     * {@code RegistryObject.get()} throws when the tab is built. Skip the entry instead of crashing the creative
     * inventory.
     */
    private static @Nullable ItemLike resolve(Supplier<? extends ItemLike> entry) {
        try {
            return entry.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroLogisticsCommon.LOGGER.warn("[NeroLogistics] Skipping creative-tab entries that are not registered in"
                        + " this session (is the server running without NeroLogistics?)");
            }
            return null;
        }
    }

    public static void init() {
    }
}
