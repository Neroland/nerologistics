package za.co.neroland.nerologistics.registry;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.item.PatternCardItem;
import za.co.neroland.nerologistics.item.TrackGaugeItem;
import za.co.neroland.nerologistics.item.TrainStationItem;
import za.co.neroland.nerologistics.item.WirelessTerminalItem;
import za.co.neroland.nerologistics.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerologistics.storage.StorageCellItem;

/** NeroLogistics block-items, registered cross-loader via {@link RegistrationProvider}. */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroLogisticsCommon.MOD_ID);

    // --- Stage 7: network controller + module -------------------------------
    public static final RegistryEntry<BlockItem> NETWORK_CONTROLLER_ITEM =
            blockItem("network_controller", ModBlocks.NETWORK_CONTROLLER);
    public static final RegistryEntry<BlockItem> NETWORK_MODULE_ITEM =
            blockItem("network_module", ModBlocks.NETWORK_MODULE);

    // --- Stage 8: universal duct + native storage ---------------------------
    public static final RegistryEntry<BlockItem> UNIVERSAL_DUCT_ITEM =
            conduitItem("universal_duct", ModBlocks.UNIVERSAL_DUCT);
    public static final RegistryEntry<BlockItem> ITEM_STORAGE_ITEM =
            blockItem("item_storage", ModBlocks.ITEM_STORAGE);
    public static final RegistryEntry<BlockItem> AUTO_CRAFTER_ITEM =
            blockItem("auto_crafter", ModBlocks.AUTO_CRAFTER);
    public static final RegistryEntry<BlockItem> PATTERN_ENCODER_ITEM =
            blockItem("pattern_encoder", ModBlocks.PATTERN_ENCODER);
    public static final RegistryEntry<BlockItem> MACHINE_LINK_ITEM =
            blockItem("machine_link", ModBlocks.MACHINE_LINK);
    public static final RegistryEntry<Item> BLANK_PATTERN_CARD =
            ITEMS.register("blank_pattern_card", key -> new Item(new Item.Properties().setId(key)));
    /** Only a Pattern Encoder makes one; an empty one would be useless, so it is not in the creative tab. */
    public static final RegistryEntry<PatternCardItem> PATTERN_CARD =
            ITEMS.register("pattern_card", key -> new PatternCardItem(new Item.Properties().setId(key)));
    public static final RegistryEntry<BlockItem> BUFFER_ITEM =
            blockItem("buffer", ModBlocks.BUFFER);

    // --- Stage 14: digital storage network ----------------------------------
    public static final RegistryEntry<BlockItem> DRIVE_BAY_ITEM =
            blockItem("drive_bay", ModBlocks.DRIVE_BAY);
    public static final RegistryEntry<StorageCellItem> ITEM_CELL_1K =
            cell("item_cell_1k", StorageCellItem.Kind.ITEM, 0);
    public static final RegistryEntry<StorageCellItem> ITEM_CELL_8K =
            cell("item_cell_8k", StorageCellItem.Kind.ITEM, 1);
    public static final RegistryEntry<StorageCellItem> ITEM_CELL_64K =
            cell("item_cell_64k", StorageCellItem.Kind.ITEM, 2);
    public static final RegistryEntry<StorageCellItem> ITEM_CELL_512K =
            cell("item_cell_512k", StorageCellItem.Kind.ITEM, 3);
    public static final RegistryEntry<StorageCellItem> FLUID_CELL_16B =
            cell("fluid_cell_16b", StorageCellItem.Kind.FLUID, 0);
    public static final RegistryEntry<StorageCellItem> FLUID_CELL_128B =
            cell("fluid_cell_128b", StorageCellItem.Kind.FLUID, 1);
    public static final RegistryEntry<StorageCellItem> FLUID_CELL_1024B =
            cell("fluid_cell_1024b", StorageCellItem.Kind.FLUID, 2);
    public static final RegistryEntry<StorageCellItem> FLUID_CELL_8192B =
            cell("fluid_cell_8192b", StorageCellItem.Kind.FLUID, 3);

    // --- Stage 16: logistics processor ---------------------------------------
    public static final RegistryEntry<BlockItem> LOGISTICS_PROCESSOR_ITEM =
            blockItem("logistics_processor", ModBlocks.LOGISTICS_PROCESSOR);

    // --- Stage 15: storage terminal + wireless terminal ---------------------
    public static final RegistryEntry<BlockItem> STORAGE_TERMINAL_ITEM =
            blockItem("storage_terminal", ModBlocks.STORAGE_TERMINAL);
    public static final RegistryEntry<WirelessTerminalItem> WIRELESS_TERMINAL =
            ITEMS.register("wireless_terminal",
                    key -> new WirelessTerminalItem(new Item.Properties().setId(key).stacksTo(1)));

    // --- Stage 11: drone port + drones + upgrade cards ----------------------
    public static final RegistryEntry<BlockItem> DRONE_PORT_ITEM =
            blockItem("drone_port", ModBlocks.DRONE_PORT);
    public static final RegistryEntry<Item> DRONE =
            ITEMS.register("drone", key -> new Item(new Item.Properties().setId(key)));
    public static final RegistryEntry<Item> HYPERSPEED_CARD =
            ITEMS.register("hyperspeed_card", key -> new Item(new Item.Properties().setId(key)));

    // --- Stage 12: native trains --------------------------------------------
    public static final RegistryEntry<BlockItem> TRAIN_STATION_ITEM =
            ITEMS.register("train_station", key -> new TrainStationItem(ModBlocks.TRAIN_STATION.get(),
                    new Item.Properties().setId(key)));
    public static final RegistryEntry<BlockItem> FREIGHT_TRACK_ITEM =
            blockItem("freight_track", ModBlocks.FREIGHT_TRACK);
    public static final RegistryEntry<BlockItem> TRACK_JUNCTION_ITEM =
            blockItem("track_junction", ModBlocks.TRACK_JUNCTION);
    public static final RegistryEntry<TrackGaugeItem> TRACK_GAUGE =
            ITEMS.register("track_gauge", key -> new TrackGaugeItem(new Item.Properties().setId(key).stacksTo(1)));

    public static final RegistryEntry<BlockItem> ITEM_DUCT_ITEM = conduitItem("item_duct", ModBlocks.ITEM_DUCT);
    public static final RegistryEntry<BlockItem> FLUID_DUCT_ITEM = conduitItem("fluid_duct", ModBlocks.FLUID_DUCT);
    public static final RegistryEntry<BlockItem> ENERGY_CABLE_ITEM = conduitItem("energy_cable", ModBlocks.ENERGY_CABLE);

    // --- Stage 3 ------------------------------------------------------------
    public static final RegistryEntry<BlockItem> WIRELESS_CARGO_TERMINAL_ITEM =
            blockItem("wireless_cargo_terminal", ModBlocks.WIRELESS_CARGO_TERMINAL);
    public static final RegistryEntry<BlockItem> STORAGE_REQUEST_TERMINAL_ITEM =
            blockItem("storage_request_terminal", ModBlocks.STORAGE_REQUEST_TERMINAL);
    public static final RegistryEntry<BlockItem> TRAIN_CARGO_INTERFACE_ITEM =
            blockItem("train_cargo_interface", ModBlocks.TRAIN_CARGO_INTERFACE);
    public static final RegistryEntry<BlockItem> DRONE_HUB_ITEM =
            blockItem("drone_hub", ModBlocks.DRONE_HUB);

    // --- Stage 4 ------------------------------------------------------------
    public static final RegistryEntry<BlockItem> ROCKET_CARGO_PORT_ITEM =
            blockItem("rocket_cargo_port", ModBlocks.ROCKET_CARGO_PORT);

    // --- Stage 5 ------------------------------------------------------------
    public static final RegistryEntry<BlockItem> LOGISTICS_DASHBOARD_ITEM =
            blockItem("logistics_dashboard", ModBlocks.LOGISTICS_DASHBOARD);

    // The Configurator is Neroland Core's shared one (nerolandcore:configurator) since 0.14.0; Core converts
    // old nerologistics:configurator stacks on load.

    /** A conduit's block item: its tooltip says what it carries (see {@code item.ConduitBlockItem}). */
    private static RegistryEntry<BlockItem> conduitItem(String name, RegistryEntry<? extends Block> block) {
        return ITEMS.register(name, key -> new za.co.neroland.nerologistics.item.ConduitBlockItem(block.get(),
                new Item.Properties().setId(key), name));
    }

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        return ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }

    /** A storage cell: never stacks (its contents live on the individual stack's components). */
    private static RegistryEntry<StorageCellItem> cell(String name, StorageCellItem.Kind kind, int tier) {
        return ITEMS.register(name,
                key -> new StorageCellItem(new Item.Properties().setId(key).stacksTo(1), kind, tier));
    }

    /**
     * Every NeroLogistics item in display order, for {@link ModCreativeTab}. Entries stay unresolved: on Forge an entry
     * can be unbound in a session, so the tab resolves each one on its own.
     */
    public static List<RegistryEntry<? extends ItemLike>> creativeContents() {
        return List.of(NETWORK_CONTROLLER_ITEM, NETWORK_MODULE_ITEM,
                UNIVERSAL_DUCT_ITEM, ITEM_STORAGE_ITEM, AUTO_CRAFTER_ITEM, PATTERN_ENCODER_ITEM,
                MACHINE_LINK_ITEM, BLANK_PATTERN_CARD, BUFFER_ITEM,
                LOGISTICS_PROCESSOR_ITEM,
                DRIVE_BAY_ITEM, ITEM_CELL_1K, ITEM_CELL_8K, ITEM_CELL_64K, ITEM_CELL_512K,
                FLUID_CELL_16B, FLUID_CELL_128B, FLUID_CELL_1024B, FLUID_CELL_8192B,
                STORAGE_TERMINAL_ITEM, WIRELESS_TERMINAL,
                ITEM_DUCT_ITEM, FLUID_DUCT_ITEM, ENERGY_CABLE_ITEM,
                WIRELESS_CARGO_TERMINAL_ITEM, STORAGE_REQUEST_TERMINAL_ITEM,
                TRAIN_CARGO_INTERFACE_ITEM, TRAIN_STATION_ITEM, FREIGHT_TRACK_ITEM,
                TRACK_JUNCTION_ITEM, TRACK_GAUGE, DRONE_HUB_ITEM, ROCKET_CARGO_PORT_ITEM,
                DRONE_PORT_ITEM, DRONE, HYPERSPEED_CARD,
                LOGISTICS_DASHBOARD_ITEM);
    }

    private ModItems() {
    }

    public static void init() {
    }
}
