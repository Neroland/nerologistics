package za.co.neroland.nerologistics.command;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
//? if >=1.20.5 {
import net.minecraft.network.chat.ComponentSerialization;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.sideconfig.SideMode;
import za.co.neroland.nerolandcore.storage.CreativeItemStoreBlockEntity;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.conduit.AbstractConduitBlockEntity;
import za.co.neroland.nerologistics.conduit.AutoCrafterBlockEntity;
import za.co.neroland.nerologistics.conduit.LogisticsProcessorBlockEntity;
import za.co.neroland.nerologistics.conduit.MachineLinkBlock;
import za.co.neroland.nerologistics.conduit.MachineLinkBlockEntity;
import za.co.neroland.nerologistics.conduit.RocketCargoPortBlockEntity;
import za.co.neroland.nerologistics.conduit.TrainStationBlockEntity;
import za.co.neroland.nerologistics.craft.ShowcaseCards;
import za.co.neroland.nerologistics.dashboard.LogisticsMetrics;
import za.co.neroland.nerologistics.dashboard.ShippingReport;
import za.co.neroland.nerologistics.entity.DeliveryDroneEntity;
import za.co.neroland.nerologistics.entity.FreightTrainEntity;
import za.co.neroland.nerologistics.rail.FreightTrackBlock;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.registry.ModBlocks;
import za.co.neroland.nerologistics.registry.ModEntities;
import za.co.neroland.nerologistics.registry.ModItems;
import za.co.neroland.nerologistics.storage.DriveBayBlockEntity;
import za.co.neroland.nerologistics.storage.StorageCellItem;
import za.co.neroland.nerologistics.world.AttributionOptOutState;

/**
 * {@code /nerologistics gallery} — builds a creative-only showcase of every NeroLogistics block in
 * front of the player, each with a one-line usage hint under its name, plus <b>live</b> demo lines
 * for every network (energy, items, fluid, the digital storage network and the logistics processor)
 * that actually move resources (powered by Neroland Core's creative source/sink blocks).
 * {@code /nerologistics gallery clear} removes it again. {@code /nerologistics shipping} prints the
 * shipping report for the player's surroundings; {@code /nerologistics privacy optout|optin} sets the
 * caller's own attribution opt-out.
 * Mirrors {@code /nerospace gallery}. Registered per loader via the loader command-registration event.
 */
public final class NeroLogisticsCommands {

    /** Every NeroLogistics block, in display order (redesign blocks first, then the legacy line-up). */
    private static final String[] SHOWCASE = {
            // Stage 7–16 redesign
            "network_controller", "network_module",
            "universal_duct", "item_storage",
            "drive_bay", "storage_terminal", "logistics_processor",
            "auto_crafter", "buffer",
            "drone_port", "train_station", "freight_track", "track_junction",
            // Legacy (Stage 1–5)
            "item_duct", "fluid_duct", "energy_cable",
            "wireless_cargo_terminal", "storage_request_terminal", "train_cargo_interface",
            "drone_hub", "rocket_cargo_port", "logistics_dashboard",
            // Crafting on request
            "pattern_encoder", "machine_link"
    };

    /** One-line "how to use it" hint per {@link #SHOWCASE} entry (same order). */
    private static final String[] SHOWCASE_USAGE = {
            "Governs a network — stack Network Modules beside it for capacity",
            "Place beside a Controller — each module raises throughput",
            "One conduit for items + fluids — Configurator sets per-face modes",
            "54-slot warehouse — the network (and storage index) reads it",
            "Holds 6 storage cells — the network's digital storage",
            "Search, sort and pull anything on the network — put it on a duct",
            "Rules: stock / export / ship — right-click an action for a port condition or alarm",
            "Ghost a 3×3 recipe — crafts from network stock, needs energy",
            "Keep-stocked or passive cache — set a target level in its GUI",
            "Name it, add Drone items — flies cargo to the matching port",
            "Hauls in bulk to the nearest unload station — lay Freight Track between them for trains",
            "Laid track turns and climbs by itself — touch a Train Station's side to join it",
            "Joins track on all four sides — trains take the shortest way",
            "Item-only conduit (legacy) — 9-slot whitelist per duct",
            "Fluid-only conduit (legacy)",
            "Moves Neroland Energy between machines",
            "Batched wireless item transfer on a named channel",
            "Pulls filtered items into its buffer (legacy request flow)",
            "Passive chest bridge for Create-style trains",
            "Links docked drones to wireless channels",
            "Click: destination + status · Configurator: lane, sneak: schedule",
            "Live stats + shipping report (also /nerologistics shipping)",
            "Lay out a recipe, write it on a Blank Pattern Card",
            "Clamp it on any machine, add cards — orders run the machine"
    };

    /**
     * The non-block item components (namespace:path), shown in floating item frames alongside the block row.
     * The Configurator is Neroland Core's shared one.
     */
    private static final String[] ITEM_SHOWCASE = {
            "nerologistics:drone", "nerologistics:hyperspeed_card", "nerolandcore:configurator",
            "nerologistics:wireless_terminal", "nerologistics:item_cell_64k", "nerologistics:fluid_cell_128b",
            "nerologistics:blank_pattern_card", "nerologistics:pattern_card", "nerologistics:track_gauge"
    };

    /** One-line usage hint per {@link #ITEM_SHOWCASE} entry (same order). */
    private static final String[] ITEM_SHOWCASE_USAGE = {
            "Load into a Drone Port — each drone is a parallel lane",
            "Drone Port upgrade — instant, unrendered transfer",
            "Core's wrench: duct face modes · cargo port lane (sneak: schedule)",
            "Sneak-click a Controller to bind, then use anywhere in range",
            "Item storage for the Drive Bay — sneak-use to partition/prioritise",
            "Fluid storage for the Drive Bay",
            "Goes into a Pattern Encoder",
            "One recipe for a Pattern Crafter or a Machine Link",
            "Use it on a Train Station — shows the route's length, or where the track is broken"
    };

    /** Blocks between adjacent displays (5 empty blocks of breathing room → a 6-block stride). */
    private static final int SPACING = 6;

    /** Depth (+Z) of the gallery floor/clear region — covers all demo rows. */
    private static final int DEPTH = 52;

    private NeroLogisticsCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                // No requires(...): Minecraft 26.4 accepts only permission checks there; every
                // subcommand refuses a non-player itself.
                Commands.literal("nerologistics")
                        .then(Commands.literal("shipping")
                                .executes(ctx -> runSafely(ctx.getSource(), "shipping",
                                        () -> shipping(ctx.getSource()))))
                        .then(Commands.literal("privacy")
                                .executes(ctx -> runSafely(ctx.getSource(), "privacy",
                                        () -> privacy(ctx.getSource(), null)))
                                .then(Commands.literal("optout")
                                        .executes(ctx -> runSafely(ctx.getSource(), "privacy optout",
                                                () -> privacy(ctx.getSource(), Boolean.TRUE))))
                                .then(Commands.literal("optin")
                                        .executes(ctx -> runSafely(ctx.getSource(), "privacy optin",
                                                () -> privacy(ctx.getSource(), Boolean.FALSE)))))
                        .then(Commands.literal("gallery")
                                .executes(ctx -> runSafely(ctx.getSource(), "gallery",
                                        () -> buildGallery(ctx.getSource())))
                                .then(Commands.literal("clear")
                                        .executes(ctx -> runSafely(ctx.getSource(), "gallery clear",
                                                () -> clearGallery(ctx.getSource()))))));
    }

    // ---------------------------------------------------------------------------------------------

    /**
     * {@code /nerologistics shipping} — the dashboard's shipping section around the player (in-transit
     * shipments with state + ETA, nearby ports' last refusal, recently crated cargo). Proximity-scoped
     * (128 blocks, own dimension), aggregate data only; any player may run it.
     */
    private static int shipping(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Run this as a player."));
            return 0;
        }
        player.sendSystemMessage(Component.translatable("nerologistics.ship.report.header"));
        //? if >=1.21.6 {
        ShippingReport.send(player.level(), player.blockPosition(), player);
        //?} else {
        /*ShippingReport.send(player.serverLevel(), player.blockPosition(), player);
        *///?}
        return 1;
    }

    /**
     * {@code /nerologistics privacy [optout|optin]} — the caller's own attribution setting (never anyone
     * else's). Opting out drops their attribution record and loaded ports' owner UUID at once; their
     * shipments keep counting in the aggregates. No argument reports the current state.
     */
    private static int privacy(CommandSourceStack source, Boolean optOut) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Run this as a player."));
            return 0;
        }
        AttributionOptOutState state = AttributionOptOutState.get(source.getServer());
        if (optOut != null) {
            state.setOptedOut(player.getUUID(), optOut);
            if (optOut) {
                LogisticsMetrics.forgetAttribution(player.getUUID());
                RocketCargoPortBlockEntity.optOutAttribution(player.getUUID());
            }
        }
        boolean out = state.isOptedOut(player.getUUID());
        player.sendSystemMessage(Component.translatable(out ? "nerologistics.privacy.opted_out"
                : "nerologistics.privacy.opted_in"));
        player.sendSystemMessage(Component.translatable(NeroLogisticsConfig.perPlayerThroughputAttribution()
                ? "nerologistics.privacy.server_on" : "nerologistics.privacy.server_off"));
        return 1;
    }

    private static int buildGallery(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Run this as a player."));
            return 0;
        }
        if (!player.getAbilities().instabuild) {
            source.sendFailure(Component.literal("The NeroLogistics gallery is creative-only."));
            return 0;
        }
        //? if >=1.21.6 {
        ServerLevel level = player.level();
        //?} else {
        /*ServerLevel level = player.serverLevel();
        *///?}
        BlockPos origin = player.blockPosition();
        int bx = origin.getX() + 2;
        int bz = origin.getZ() + 2;
        int fy = origin.getY();

        int spanX = SPACING * (SHOWCASE.length - 1); // width of the showcase row
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
        for (int gx = -1; gx <= spanX + 1; gx++) {
            for (int gz = -1; gz <= DEPTH; gz++) {
                level.setBlockAndUpdate(new BlockPos(bx + gx, fy, bz + gz), floor);
            }
        }

        // --- Showcase row: one of every block, floating, ~5 blocks apart, with name + usage hint ---
        for (int i = 0; i < SHOWCASE.length; i++) {
            int x = bx + i * SPACING;
            level.setBlockAndUpdate(new BlockPos(x, fy + 2, bz), ourBlock(SHOWCASE[i]).defaultBlockState());
            hologram(level, x + 0.5, fy + 3.4, bz + 0.5,
                    Component.translatable("block.nerologistics." + SHOWCASE[i]), SHOWCASE_USAGE[i]);
        }

        // --- Item components: floating item frames on plinths, a short row in front of the blocks ---
        for (int i = 0; i < ITEM_SHOWCASE.length; i++) {
            int x = bx + i * SPACING;
            String id = ITEM_SHOWCASE[i];
            int colon = id.indexOf(':');
            String namespace = id.substring(0, colon);
            String path = id.substring(colon + 1);
            itemDisplay(level, new BlockPos(x, fy + 1, bz + 2), namespace, path,
                    Component.translatable("item." + namespace + "." + path),
                    ITEM_SHOWCASE_USAGE[i]);
        }

        // --- Live demo lines, each on its own row 5 blocks apart along +Z ---
        // ENERGY (automatic): creative_battery -> energy_cable x3 -> battery (right-click the battery).
        demoLine(level, bx, fy, bz + 4, "creative_battery", "energy_cable", "battery");
        label(level, new BlockPos(bx, fy + 3, bz + 4), Component.literal("Energy — live (read the battery)"));

        // ITEMS (automatic — source preloaded with cobblestone).
        BlockPos itemSrc = demoLine(level, bx, fy, bz + 9, "creative_item_store", "item_duct", "item_store");
        preloadItemStore(level, itemSrc, new ItemStack(Items.COBBLESTONE));
        label(level, new BlockPos(bx, fy + 3, bz + 9), Component.literal("Items — live"));

        // FLUID (one-click: right-click the creative tank with a water bucket).
        demoLine(level, bx, fy, bz + 14, "creative_fluid_tank", "fluid_duct", "fluid_tank");
        label(level, new BlockPos(bx, fy + 3, bz + 14),
                Component.literal("Fluid — right-click source with a water bucket"));

        // REQUEST TERMINAL (legacy — pulls filtered items into its buffer).
        BlockPos stoSrc = new BlockPos(bx, fy + 1, bz + 19);
        level.setBlockAndUpdate(stoSrc, coreBlock("creative_item_store").defaultBlockState());
        preloadItemStore(level, stoSrc, new ItemStack(Items.IRON_INGOT));
        level.setBlockAndUpdate(new BlockPos(bx + 1, fy + 1, bz + 19), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, fy + 1, bz + 19), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, fy + 1, bz + 20),
                ModBlocks.STORAGE_REQUEST_TERMINAL.get().defaultBlockState());
        label(level, new BlockPos(bx, fy + 3, bz + 19),
                Component.literal("Request Terminal (legacy) — pulls filtered items into its buffer"));

        // STORAGE NETWORK (live — a Drive Bay with a preloaded cell plus a Storage Terminal).
        BlockPos netSrc = new BlockPos(bx, fy + 1, bz + 24);
        level.setBlockAndUpdate(netSrc, coreBlock("creative_item_store").defaultBlockState());
        preloadItemStore(level, netSrc, new ItemStack(Items.GOLD_INGOT));
        level.setBlockAndUpdate(new BlockPos(bx + 1, fy + 1, bz + 24), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, fy + 1, bz + 24), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 3, fy + 1, bz + 24), ModBlocks.DRIVE_BAY.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, fy + 1, bz + 25),
                ModBlocks.STORAGE_TERMINAL.get().defaultBlockState());
        if (level.getBlockEntity(new BlockPos(bx + 3, fy + 1, bz + 24)) instanceof DriveBayBlockEntity drive) {
            drive.bays().setItem(0, new ItemStack(ModItems.ITEM_CELL_8K.get()));
        }
        label(level, new BlockPos(bx, fy + 3, bz + 24),
                Component.literal("Storage network — cells live in the Drive Bay; right-click the Storage Terminal"));

        // LOGISTICS PROCESSOR (open it to add rules — the chest is its adjacent target).
        BlockPos ruleSrc = new BlockPos(bx, fy + 1, bz + 29);
        level.setBlockAndUpdate(ruleSrc, coreBlock("creative_item_store").defaultBlockState());
        preloadItemStore(level, ruleSrc, new ItemStack(Items.BREAD));
        level.setBlockAndUpdate(new BlockPos(bx + 1, fy + 1, bz + 29), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, fy + 1, bz + 29), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 3, fy + 1, bz + 29),
                ModBlocks.LOGISTICS_PROCESSOR.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 3, fy + 1, bz + 30), Blocks.CHEST.defaultBlockState());
        label(level, new BlockPos(bx, fy + 3, bz + 29),
                Component.literal("Logistics Processor — open it, ghost bread, pick Keep Stocked: it fills the chest"));

        // ROCKET SHIPPING (live — a fed, powered Rocket Cargo Port with no destination yet, so it refuses to
        // launch; a Logistics Processor on the same duct carries an alarm rule ("port stalled", no item) that
        // lights the lamp. Right-click the port to pick a destination and read its status; the dashboard
        // shows the shipping report.)
        buildShippingDemo(level, bx, fy, bz + 34);

        // CRAFTING ON REQUEST (open the Storage Terminal's Craft tab and order a hopper).
        buildCraftingDemo(level, bx, fy, bz + 39);

        // FREIGHT TRAINS (live — a loop of track with a hill and a junction between two stations).
        buildTrainDemo(level, bx, fy, bz + 44);

        source.sendSuccess(() -> Component.literal(
                "Built the NeroLogistics gallery: every block with a usage hint under its name, the item "
                + "components, and live lines for each network — Energy, Items, Fluid (right-click the "
                + "source with a water bucket), the legacy Request Terminal, the Storage network "
                + "(Drive Bay + Storage Terminal), the Logistics Processor, Rocket shipping (a stalled "
                + "cargo port with a processor stall alarm — right-click the port to pick a destination), "
                + "Crafting on request (order a hopper on the terminal's Craft tab) and Freight trains "
                + "(break the track to see a train wait). "
                + "Try /nerologistics shipping and /nerologistics privacy."), false);
        return 1;
    }

    /**
     * The rocket-shipping row at {@code z}: creative item store → item duct ×2 → Rocket Cargo Port ← energy
     * cable ← creative battery, a Logistics Processor on the second duct with rule 1 set to an alarm
     * ("port stalled", no item) and a redstone lamp on it, plus a Logistics Dashboard. The port starts
     * with no destination, so its first attempt is refused and the lamp lights within a few seconds.
     */
    private static void buildShippingDemo(ServerLevel level, int bx, int fy, int z) {
        int y = fy + 1;
        BlockPos store = new BlockPos(bx, y, z);
        level.setBlockAndUpdate(store, coreBlock("creative_item_store").defaultBlockState());
        preloadItemStore(level, store, new ItemStack(Items.COBBLESTONE));
        level.setBlockAndUpdate(new BlockPos(bx + 1, y, z), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, y, z), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 3, y, z), ModBlocks.ROCKET_CARGO_PORT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 4, y, z), ModBlocks.ENERGY_CABLE.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 5, y, z), coreBlock("creative_battery").defaultBlockState());
        BlockPos processor = new BlockPos(bx + 2, y, z + 1);
        level.setBlockAndUpdate(processor, ModBlocks.LOGISTICS_PROCESSOR.get().defaultBlockState());
        if (level.getBlockEntity(processor) instanceof LogisticsProcessorBlockEntity rules) {
            rules.setRuleGate(0, LogisticsProcessorBlockEntity.RuleGate.PORT_STALLED); // alarm-only rule
        }
        level.setBlockAndUpdate(new BlockPos(bx + 2, y, z + 2), Blocks.REDSTONE_LAMP.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 7, y, z), ModBlocks.LOGISTICS_DASHBOARD.get().defaultBlockState());
        // One-way line: pull from the store, push into the port (IO faces would shuttle cargo back out of
        // the port and it would never hold any), and leave the processor's face alone.
        if (level.getBlockEntity(new BlockPos(bx + 1, y, z)) instanceof AbstractConduitBlockEntity in) {
            in.setFaceMode(Direction.WEST, SideMode.INPUT);
        }
        if (level.getBlockEntity(new BlockPos(bx + 2, y, z)) instanceof AbstractConduitBlockEntity out) {
            out.setFaceMode(Direction.EAST, SideMode.OUTPUT);
            out.setFaceMode(Direction.SOUTH, SideMode.DISABLED);
        }
        label(level, new BlockPos(bx, fy + 3, z), Component.literal(
                "Rocket shipping — right-click the port: destination + status; the lamp is a processor stall alarm"));
        label(level, new BlockPos(bx + 7, fy + 2, z), Component.literal(
                "Dashboard: stats + shipping report"));
        label(level, new BlockPos(bx + 3, fy + 3, z + 2), Component.literal(
                "With Nerospace: put the port beside a Cargo Pad with a docked, fuelled Cargo Rocket"));
    }

    /**
     * The crafting row at {@code z}: eight item ducts with a stocked Drive Bay at the end, and behind them a
     * powered Network Controller, a Storage Terminal, a powered Pattern Crafter with cards, and a Machine Link
     * holding a furnace.
     */
    private static void buildCraftingDemo(ServerLevel level, int bx, int fy, int z) {
        int y = fy + 1;
        for (int x = 0; x < 8; x++) {
            level.setBlockAndUpdate(new BlockPos(bx + x, y, z), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        }
        BlockPos bay = new BlockPos(bx + 8, y, z);
        level.setBlockAndUpdate(bay, ModBlocks.DRIVE_BAY.get().defaultBlockState());
        if (level.getBlockEntity(bay) instanceof DriveBayBlockEntity drive) {
            ItemStack cell = new ItemStack(ModItems.ITEM_CELL_64K.get());
            StorageCellItem.insertItem(cell, new ItemStack(Items.OAK_LOG), 2_048L, false);
            StorageCellItem.insertItem(cell, new ItemStack(Items.RAW_IRON), 2_048L, false);
            StorageCellItem.insertItem(cell, new ItemStack(Items.COAL), 512L, false);
            drive.bays().setItem(0, cell);
        }
        level.setBlockAndUpdate(new BlockPos(bx, y, z + 1), ModBlocks.NETWORK_CONTROLLER.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx, y, z + 2), coreBlock("creative_battery").defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(bx + 2, y, z + 1),
                ModBlocks.STORAGE_TERMINAL.get().defaultBlockState());

        BlockPos crafterPos = new BlockPos(bx + 4, y, z + 1);
        level.setBlockAndUpdate(crafterPos, ModBlocks.AUTO_CRAFTER.get().defaultBlockState());
        level.setBlockAndUpdate(crafterPos.south(), coreBlock("creative_battery").defaultBlockState());
        if (level.getBlockEntity(crafterPos) instanceof AutoCrafterBlockEntity crafter) {
            ShowcaseCards.load(level, crafter);
        }
        if (level.getBlockEntity(crafterPos.north()) instanceof AbstractConduitBlockEntity duct) {
            duct.setFaceMode(Direction.SOUTH, SideMode.INPUT);
        }

        BlockPos linkPos = new BlockPos(bx + 6, y, z + 1);
        level.setBlockAndUpdate(linkPos.south(), Blocks.FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        level.setBlockAndUpdate(linkPos, ModBlocks.MACHINE_LINK.get().defaultBlockState()
                .setValue(MachineLinkBlock.FACING, Direction.SOUTH));
        if (level.getBlockEntity(linkPos) instanceof MachineLinkBlockEntity link) {
            ShowcaseCards.load(link);
        }
        label(level, new BlockPos(bx, fy + 3, z), Component.literal(
                "Crafting on request — open the Storage Terminal, pick the Craft tab and order a hopper"));
    }

    /**
     * The train row at {@code z}: an endless store feeds a load station, and Freight Track leads over a hill, round two
     * curves and back past a junction to an unload station that empties into a Trash Can.
     */
    private static void buildTrainDemo(ServerLevel level, int bx, int fy, int z) {
        int y = fy + 1;
        BlockPos store = new BlockPos(bx, y, z);
        level.setBlockAndUpdate(store, coreBlock("creative_item_store").defaultBlockState());
        preloadItemStore(level, store, new ItemStack(Items.RAW_COPPER));
        level.setBlockAndUpdate(store.east(), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        station(level, store.east(2), false);
        if (level.getBlockEntity(store.east()) instanceof AbstractConduitBlockEntity in) {
            in.setFaceMode(Direction.WEST, SideMode.INPUT);
            in.setFaceMode(Direction.EAST, SideMode.OUTPUT);
        }

        int far = bx + 28;
        int back = z + 6;
        for (int x = bx + 3; x < far; x++) {
            int climb = Math.max(0, 3 - Math.abs(x - (bx + 14)) / 2);
            for (int i = 0; i < climb; i++) {
                level.setBlockAndUpdate(new BlockPos(x, y + i, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        for (int x = bx + 3; x < far; x++) {
            int climb = Math.max(0, 3 - Math.abs(x - (bx + 14)) / 2);
            track(level, new BlockPos(x, y + climb, z), Direction.EAST);
        }
        for (int gz = z; gz < back; gz++) {
            track(level, new BlockPos(far, y, gz), Direction.SOUTH);
        }
        for (int x = far; x > bx + 2; x--) {
            if (x == bx + 20) {
                level.setBlockAndUpdate(new BlockPos(x, y, back), ModBlocks.TRACK_JUNCTION.get().defaultBlockState());
            } else {
                track(level, new BlockPos(x, y, back), Direction.WEST);
            }
        }
        // A siding with a train standing on it.
        for (int gz = back - 1; gz > z + 1; gz--) {
            track(level, new BlockPos(bx + 20, y, gz), Direction.NORTH);
        }
        for (int i = 0; i < 3; i++) {
            FreightTrainEntity vehicle = new FreightTrainEntity(ModEntities.FREIGHT_TRAIN.get(), level);
            if (i == 0) {
                vehicle.asLocomotive();
            } else {
                vehicle.asCar(FreightTrainEntity.MAX_CRATES / i);
            }
            vehicle.follow(TrackRoute.onRail(new BlockPos(bx + 20, y, z + 2)).add(0.0D, 0.0D, i * 1.25D),
                    new Vec3(0.0D, 0.0D, -1.0D), false);
            vehicle.standStill();
            level.addFreshEntity(vehicle);
        }

        BlockPos unload = new BlockPos(bx + 2, y, back);
        station(level, unload, true);
        level.setBlockAndUpdate(unload.west(), ModBlocks.ITEM_DUCT.get().defaultBlockState());
        level.setBlockAndUpdate(unload.west(2), coreBlock("trash_can").defaultBlockState());
        if (level.getBlockEntity(unload.west()) instanceof AbstractConduitBlockEntity out) {
            out.setFaceMode(Direction.EAST, SideMode.INPUT);
            out.setFaceMode(Direction.WEST, SideMode.OUTPUT);
        }
        label(level, new BlockPos(bx + 2, fy + 3, z), Component.literal(
                "Freight trains — break the track ahead of one and lay it again: it waits, then goes on"));
    }

    private static void station(ServerLevel level, BlockPos pos, boolean unload) {
        level.setBlockAndUpdate(pos, ModBlocks.TRAIN_STATION.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof TrainStationBlockEntity station) {
            station.setLine("Gallery");
            if (unload) {
                station.cycleMode();
            }
        }
    }

    /** Lays one piece of track the way a player looking along {@code facing} would. */
    private static void track(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, FreightTrackBlock.shaped(level, pos, facing));
    }

    /** A source → conduit ×3 → sink line at y+1 starting at (x, z), returning the source position. */
    private static BlockPos demoLine(ServerLevel level, int x, int fy, int z, String source, String conduit,
            String sink) {
        BlockPos src = new BlockPos(x, fy + 1, z);
        level.setBlockAndUpdate(src, coreBlock(source).defaultBlockState());
        for (int i = 1; i <= 3; i++) {
            level.setBlockAndUpdate(new BlockPos(x + i, fy + 1, z), ourBlock(conduit).defaultBlockState());
        }
        level.setBlockAndUpdate(new BlockPos(x + 4, fy + 1, z), coreBlock(sink).defaultBlockState());
        return src;
    }

    private static void preloadItemStore(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof CreativeItemStoreBlockEntity store) {
            store.setSource(stack);
        }
    }

    /** A plinth with a floating (frameless) item frame on top showing {@code namespace:path}, plus a label. */
    private static void itemDisplay(ServerLevel level, BlockPos plinth, String namespace, String path,
            Component name, String usage) {
        level.setBlockAndUpdate(plinth, Blocks.SMOOTH_STONE.defaultBlockState());
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(namespace, path));
        ItemFrame frame = new ItemFrame(level, plinth.above(), Direction.UP);
        frame.setInvisible(true);
        //? if >=26.3 {
        frame.setPermanentlyInvulnerable(true);
        //?} else {
        /*frame.setInvulnerable(true);
        *///?}
        frame.setItem(new ItemStack(item));
        level.addFreshEntity(frame);
        hologram(level, plinth.getX() + 0.5, plinth.getY() + 2.2, plinth.getZ() + 0.5, name, usage);
    }

    private static int clearGallery(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Run this as a player."));
            return 0;
        }
        if (!player.getAbilities().instabuild) {
            source.sendFailure(Component.literal("The NeroLogistics gallery is creative-only."));
            return 0;
        }
        //? if >=1.21.6 {
        ServerLevel level = player.level();
        //?} else {
        /*ServerLevel level = player.serverLevel();
        *///?}
        BlockPos origin = player.blockPosition();
        int bx = origin.getX() + 2;
        int bz = origin.getZ() + 2;
        int fy = origin.getY();
        int spanX = SPACING * (SHOWCASE.length - 1);
        AABB box = new AABB(bx - 1, fy, bz - 1, bx + spanX + 2, fy + 4, bz + DEPTH + 1);

        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, box)) {
            stand.discard(); // legacy galleries built before the text_display switch
        }
        for (Display.TextDisplay display : level.getEntitiesOfClass(Display.TextDisplay.class, box)) {
            display.discard();
        }
        for (ItemFrame frame : level.getEntitiesOfClass(ItemFrame.class, box)) {
            frame.discard();
        }
        for (DeliveryDroneEntity drone : level.getEntitiesOfClass(DeliveryDroneEntity.class, box.inflate(64))) {
            drone.discard();
        }
        for (FreightTrainEntity vehicle : level.getEntitiesOfClass(FreightTrainEntity.class, box.inflate(4))) {
            vehicle.discard();
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        int cleared = 0;
        for (int gx = -1; gx <= spanX + 1; gx++) {
            for (int gy = 4; gy >= 0; gy--) { // from the top, so track is not left without its ground
                for (int gz = -1; gz <= DEPTH; gz++) {
                    BlockPos pos = new BlockPos(bx + gx, fy + gy, bz + gz);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlockAndUpdate(pos, air);
                        cleared++;
                    }
                }
            }
        }
        int total = cleared;
        source.sendSuccess(() -> Component.literal("Cleared the NeroLogistics gallery (" + total + " blocks)."),
                false);
        return 1;
    }

    // ---------------------------------------------------------------------------------------------

    private static void label(ServerLevel level, BlockPos pos, Component name) {
        hologram(level, pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5, name, null);
    }

    /**
     * One {@code minecraft:text_display} hologram (billboard {@code center}) carrying the name and,
     * when given, a gray usage line below it. A single cached-quad display entity per exhibit is
     * drastically cheaper to render than the armor-stand name tags used previously: every visible
     * name tag is a full LivingEntity plus a two-pass (normal + seethrough) per-frame text draw,
     * and ~60 of them tanked the client to 12 FPS (GPU idle, render thread CPU-bound). TextDisplay
     * setters are private in 26.x, so the entity is built via its NBT load path.
     */
    private static void hologram(ServerLevel level, double x, double y, double z,
            Component name, String usage) {
        Component text = usage == null ? name
                : Component.empty().append(name)
                        .append(Component.literal("\n"))
                        .append(Component.literal(usage).withStyle(ChatFormatting.GRAY));
        CompoundTag tag = new CompoundTag();
        //? if >=1.20.5 {
        ComponentSerialization.CODEC
                .encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), text)
                .result().ifPresent(encoded -> tag.put("text", encoded));
        //?} else {
        /*tag.putString("text", Component.Serializer.toJson(text));
        *///?}
        tag.putString("billboard", "center");
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(
                Identifier.fromNamespaceAndPath("minecraft", "text_display"));
        //? if >=1.21.10 {
        Entity display = EntityType.loadEntityRecursive(type, tag, level, EntitySpawnReason.COMMAND,
                entity -> {
        //?}
        //? if >=1.21.2 && <1.21.10 {
        /*// Before 1.21.10 the entity type travels in the tag's "id".
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        Entity display = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.COMMAND,
                entity -> {
        *///?}
        //? if <1.21.2 {
        /*tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        Entity display = EntityType.loadEntityRecursive(tag, level,
                entity -> {
        *///?}
                    entity.setPos(x, y, z);
                    return entity;
                });
        if (display != null) {
            level.addFreshEntity(display);
        }
    }

    private static Block ourBlock(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, name));
    }

    private static Block coreBlock(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("nerolandcore", name));
    }

    private static int runSafely(CommandSourceStack source, String name, CommandBody body) {
        try {
            return body.run();
        } catch (RuntimeException ex) {
            NeroLogisticsCommon.LOGGER.error("[NeroLogistics] /nerologistics {} failed", name, ex);
            source.sendFailure(Component.literal("NeroLogistics " + name + " failed; see latest.log."));
            return 0;
        }
    }

    @FunctionalInterface
    private interface CommandBody {
        int run();
    }
}
