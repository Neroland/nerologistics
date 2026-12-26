package za.co.neroland.nerologistics.demo;

//? if >=26.3 {
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;
import za.co.neroland.nerolandcore.sideconfig.SideMode;
import za.co.neroland.nerolandcore.storage.CreativeItemStoreBlockEntity;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.conduit.AutoCrafterBlockEntity;
import za.co.neroland.nerologistics.conduit.DronePortBlockEntity;
import za.co.neroland.nerologistics.conduit.ItemStorageBlockEntity;
import za.co.neroland.nerologistics.conduit.MachineLinkBlock;
import za.co.neroland.nerologistics.conduit.MachineLinkBlockEntity;
import za.co.neroland.nerologistics.conduit.PatternEncoderBlockEntity;
import za.co.neroland.nerologistics.conduit.TrainStationBlockEntity;
import za.co.neroland.nerologistics.conduit.UniversalDuctBlockEntity;
import za.co.neroland.nerologistics.craft.ShowcaseCards;
import za.co.neroland.nerologistics.rail.FreightTrackBlock;
import za.co.neroland.nerologistics.registry.ModBlocks;
import za.co.neroland.nerologistics.registry.ModItems;
import za.co.neroland.nerologistics.storage.DriveBayBlockEntity;
import za.co.neroland.nerologistics.storage.StorageCellItem;

// NeroLogistics' exhibit in a Neroland Core Nero Mods Demo world: one small supply chain around the path. South west:
// three drone pads, each fed by an endless item store. North west: the storage network that takes in what the drones
// bring. North east: a workshop that crafts delivered ingots into blocks and flies them to storage. South east: ducts
// that sort mixed goods into chests. East: a railway around the path with two lines. Fixed offsets only, and nothing about a player is read or stored.
public final class NeroLogisticsDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(47, 17);

    // The north stops face south across the path (z 7 to 9), the south stops face north.
    private static final int NORTH_WALL = 1;
    private static final int NORTH_DUCT = 2;
    private static final int NORTH_FRONT = 3;
    private static final int SOUTH_FRONT = 12;

    // Export ports only fly to an import port of the same name.
    private static final String TO_STORAGE = "Storage";
    private static final String TO_WORKSHOP = "Workshop";

    private static final int RAIL_NORTH = 3;
    private static final int RAIL_SOUTH = 14;
    private static final int RAIL_EAST = 43;
    private static final int JUNCTION = 34;

    private static final Item[] STOCK = {
            Items.RAW_IRON, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.LAPIS_LAZULI, Items.QUARTZ,
            Items.COAL, Items.AMETHYST_SHARD, Items.OAK_LOG, Items.GLASS, Items.STONE, Items.OBSIDIAN,
            Items.WHEAT, Items.CARROT, Items.POTATO, Items.BREAD, Items.APPLE, Items.ENDER_PEARL,
            Items.BLAZE_ROD, Items.SLIME_BALL, Items.GLOWSTONE_DUST, Items.STRING, Items.LEATHER, Items.PAPER};

    public static void register() {
        try {
            DemoRegistry.register(new NeroLogisticsDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroLogisticsCommon.LOGGER.warn("[NeroLogistics] demo module not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroLogisticsCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerologistics.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "textures/item/drone.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerologistics.guide.1"),
                Component.translatable("demo.nerologistics.guide.2"),
                Component.translatable("demo.nerologistics.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        storage(ctx);
        workshop(ctx);
        dronePads(ctx);
        sorting(ctx);
        railway(ctx);
    }

    // A wall of drive bays, a powered controller with its modules, and a terminal, on one duct network. The port on
    // the mast takes in drone deliveries and the ducts carry them to the bays.
    private static void storage(DemoBuildContext ctx) {
        fill(ctx, 1, 0, NORTH_WALL, 12, 0, NORTH_FRONT + 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        fill(ctx, 4, 1, NORTH_WALL, 11, 3, NORTH_WALL, Blocks.DEEPSLATE_TILES.defaultBlockState());
        fill(ctx, 4, 1, NORTH_DUCT, 11, 3, NORTH_DUCT, duct());
        fill(ctx, 2, 1, NORTH_DUCT, 3, 1, NORTH_DUCT, duct());
        fill(ctx, 2, 2, NORTH_DUCT, 2, 4, NORTH_DUCT, duct());
        importPort(ctx, 2, 5, NORTH_DUCT, TO_STORAGE);

        int bay = 0;
        for (int y = 1; y <= 3; y++) {
            for (int x = 4; x <= 6; x++) {
                driveBay(ctx, x, y, bay++);
            }
        }
        fill(ctx, 8, 1, NORTH_FRONT, 9, 3, NORTH_FRONT, facing(ModBlocks.NETWORK_MODULE.get(), Direction.SOUTH));
        ctx.set(ctx.at(8, 1, NORTH_FRONT), facing(ModBlocks.NETWORK_CONTROLLER.get(), Direction.SOUTH));
        battery(ctx, 8, 0, NORTH_FRONT);
        driveBay(ctx, 11, 1, bay++);
        ctx.set(ctx.at(11, 2, NORTH_FRONT), facing(ModBlocks.STORAGE_TERMINAL.get(), Direction.SOUTH));
        driveBay(ctx, 11, 3, bay);
        sign(ctx, "storage", 5, 5, NORTH_FRONT);
        crafting(ctx);
    }

    // Crafting on request, on the same ducts: a Pattern Crafter with cards, a Machine Link holding a furnace, and the
    // encoder that writes the cards. The terminal's Craft tab orders a hopper from raw iron, coal and logs.
    private static void crafting(DemoBuildContext ctx) {
        ctx.set(ctx.at(7, 1, NORTH_FRONT), facing(ModBlocks.AUTO_CRAFTER.get(), Direction.SOUTH));
        battery(ctx, 7, 0, NORTH_FRONT);
        ductFace(ctx, 7, 1, NORTH_DUCT, Direction.SOUTH, SideMode.INPUT);
        if (ctx.level().getBlockEntity(ctx.at(7, 1, NORTH_FRONT)) instanceof AutoCrafterBlockEntity crafter) {
            ShowcaseCards.load(ctx.level(), crafter);
        }

        // The link reaches down to the furnace; the duct behind the furnace leaves it alone.
        ductFace(ctx, 10, 1, NORTH_DUCT, Direction.SOUTH, SideMode.DISABLED);
        ctx.set(ctx.at(10, 1, NORTH_FRONT), facing(Blocks.FURNACE, Direction.SOUTH));
        ctx.set(ctx.at(10, 2, NORTH_FRONT), ModBlocks.MACHINE_LINK.get().defaultBlockState()
                .setValue(MachineLinkBlock.FACING, Direction.DOWN));
        if (ctx.level().getBlockEntity(ctx.at(10, 2, NORTH_FRONT)) instanceof MachineLinkBlockEntity link) {
            ShowcaseCards.load(link);
        }

        ctx.set(ctx.at(12, 1, NORTH_FRONT), facing(ModBlocks.PATTERN_ENCODER.get(), Direction.SOUTH));
        if (ctx.level().getBlockEntity(ctx.at(12, 1, NORTH_FRONT)) instanceof PatternEncoderBlockEntity encoder) {
            encoder.cards().setItem(0, new ItemStack(ModItems.BLANK_PATTERN_CARD.get(), 16));
        }
        sign(ctx, "crafting", 11, 5, NORTH_FRONT);
    }

    // Ingots land on the west mast, the Pattern Crafter turns nine into a block, and the blocks fill the chest and then
    // leave from the east mast.
    private static void workshop(DemoBuildContext ctx) {
        fill(ctx, 14, 0, NORTH_WALL, 23, 0, NORTH_FRONT + 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        fill(ctx, 15, 1, NORTH_WALL, 22, 2, NORTH_WALL, Blocks.DEEPSLATE_TILES.defaultBlockState());
        ctx.set(ctx.at(22, 3, NORTH_WALL), Blocks.DEEPSLATE_TILES.defaultBlockState());
        fill(ctx, 15, 1, NORTH_DUCT, 22, 1, NORTH_DUCT, duct());
        fill(ctx, 15, 2, NORTH_DUCT, 15, 4, NORTH_DUCT, duct());
        fill(ctx, 22, 2, NORTH_DUCT, 22, 3, NORTH_DUCT, duct());
        importPort(ctx, 15, 5, NORTH_DUCT, TO_WORKSHOP);

        ctx.set(ctx.at(17, 1, NORTH_FRONT), facing(ModBlocks.ITEM_STORAGE.get(), Direction.SOUTH));
        ductFace(ctx, 17, 1, NORTH_DUCT, Direction.SOUTH, SideMode.OUTPUT, Items.IRON_INGOT);

        ctx.set(ctx.at(18, 1, NORTH_FRONT), facing(ModBlocks.AUTO_CRAFTER.get(), Direction.SOUTH));
        battery(ctx, 18, 0, NORTH_FRONT);
        ductFace(ctx, 18, 1, NORTH_DUCT, Direction.SOUTH, SideMode.INPUT);
        if (ctx.level().getBlockEntity(ctx.at(18, 1, NORTH_FRONT)) instanceof AutoCrafterBlockEntity crafter) {
            for (int slot = 0; slot < AutoCrafterBlockEntity.OUTPUT_INDEX; slot++) {
                crafter.pattern().setItem(slot, new ItemStack(Items.IRON_INGOT));
            }
            crafter.pattern().setItem(AutoCrafterBlockEntity.OUTPUT_INDEX, new ItemStack(Items.IRON_BLOCK));
            crafter.setChanged();
        }

        ctx.set(ctx.at(19, 1, NORTH_FRONT), facing(ModBlocks.ITEM_STORAGE.get(), Direction.SOUTH));
        ductFace(ctx, 19, 1, NORTH_DUCT, Direction.SOUTH, SideMode.OUTPUT, Items.IRON_BLOCK);

        exportPort(ctx, 22, 4, NORTH_DUCT, TO_STORAGE);
        battery(ctx, 22, 4, NORTH_WALL);
        ductFace(ctx, 22, 3, NORTH_DUCT, Direction.UP, SideMode.OUTPUT, Items.IRON_BLOCK);
        sign(ctx, "workshop", 18, 4, NORTH_FRONT);
    }

    // Three pads, each an endless item store, a duct and an export port on a battery.
    private static void dronePads(DemoBuildContext ctx) {
        fill(ctx, 2, 0, SOUTH_FRONT - 1, 12, 0, SOUTH_FRONT + 3, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        dronePad(ctx, 4, Items.COPPER_INGOT, TO_STORAGE);
        dronePad(ctx, 7, Items.REDSTONE, TO_STORAGE);
        dronePad(ctx, 10, Items.IRON_INGOT, TO_WORKSHOP);
        sign(ctx, "drones", 7, 4, SOUTH_FRONT + 1);
    }

    private static void dronePad(DemoBuildContext ctx, int x, Item cargo, String destination) {
        fill(ctx, x, 1, SOUTH_FRONT + 1, x, 1, SOUTH_FRONT + 2, Blocks.DEEPSLATE_TILES.defaultBlockState());
        battery(ctx, x, 1, SOUTH_FRONT);
        exportPort(ctx, x, 2, SOUTH_FRONT, destination);
        ctx.set(ctx.at(x, 2, SOUTH_FRONT + 1), duct());
        source(ctx, x, 2, SOUTH_FRONT + 2, cargo);
        ductFace(ctx, x, 2, SOUTH_FRONT + 1, Direction.SOUTH, SideMode.INPUT);
        ductFace(ctx, x, 2, SOUTH_FRONT + 1, Direction.NORTH, SideMode.OUTPUT);
    }

    // Six goods share one duct line; a filtered duct over each chest lets only its own two goods down.
    private static void sorting(DemoBuildContext ctx) {
        fill(ctx, 14, 0, SOUTH_FRONT - 1, 22, 0, SOUTH_FRONT + 2, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        fill(ctx, 15, 1, SOUTH_FRONT + 1, 21, 3, SOUTH_FRONT + 1, Blocks.DEEPSLATE_TILES.defaultBlockState());
        fill(ctx, 15, 3, SOUTH_FRONT, 21, 3, SOUTH_FRONT, duct());
        Item[] goods = {Items.WHEAT, Items.GOLD_INGOT, Items.DIAMOND, Items.CARROT, Items.COPPER_INGOT, Items.EMERALD};
        int[] columns = {15, 16, 17, 19, 20, 21};
        for (int i = 0; i < goods.length; i++) {
            source(ctx, columns[i], 3, SOUTH_FRONT + 1, goods[i]);
            ductFace(ctx, columns[i], 3, SOUTH_FRONT, Direction.SOUTH, SideMode.INPUT);
        }
        sortedChest(ctx, 15, Items.WHEAT, Items.CARROT);
        sortedChest(ctx, 18, Items.GOLD_INGOT, Items.COPPER_INGOT);
        sortedChest(ctx, 21, Items.DIAMOND, Items.EMERALD);
        sign(ctx, "sorting", 18, 5, SOUTH_FRONT);
    }

    private static void sortedChest(DemoBuildContext ctx, int x, Item... allowed) {
        BlockPos pos = ctx.at(x, 1, SOUTH_FRONT);
        ctx.set(pos, facing(ModBlocks.ITEM_STORAGE.get(), Direction.NORTH));
        // Half full to begin with, one row of each good in turn; the ducts bring the rest.
        if (ctx.level().getBlockEntity(pos) instanceof ItemStorageBlockEntity chest) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                Item good = allowed[slot / 9 % allowed.length];
                chest.setItem(slot, new ItemStack(good, 32));
            }
        }
        ctx.set(ctx.at(x, 2, SOUTH_FRONT), duct());
        ductFace(ctx, x, 2, SOUTH_FRONT, Direction.DOWN, SideMode.OUTPUT, allowed);
    }

    // Two lines on one railway. Ore leaves the north west station, climbs a hill, crosses the path and ends south west.
    // Timber joins on the east side and leaves the main track at a junction for its own station beside the path.
    private static void railway(DemoBuildContext ctx) {
        BlockState bed = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        fill(ctx, 26, 0, NORTH_WALL, 45, 0, RAIL_NORTH + 1, bed);
        fill(ctx, 26, 0, RAIL_SOUTH - 1, 45, 0, RAIL_SOUTH + 1, bed);

        for (int x = 28; x < RAIL_EAST; x++) {
            int height = Math.max(0, 3 - Math.abs(x - 35) / 2);
            fill(ctx, x, 1, RAIL_NORTH, x, height, RAIL_NORTH, Blocks.DEEPSLATE_TILES.defaultBlockState());
            track(ctx, x, 1 + height, RAIL_NORTH, Direction.EAST);
        }
        for (int z = RAIL_NORTH; z < RAIL_SOUTH; z++) {
            track(ctx, RAIL_EAST, 1, z, Direction.SOUTH);
        }
        for (int x = RAIL_EAST; x >= 28; x--) {
            if (x == JUNCTION) {
                ctx.set(ctx.at(x, 1, RAIL_SOUTH), ModBlocks.TRACK_JUNCTION.get().defaultBlockState());
            } else {
                track(ctx, x, 1, RAIL_SOUTH, Direction.WEST);
            }
        }
        track(ctx, JUNCTION, 1, RAIL_SOUTH - 1, Direction.NORTH);
        track(ctx, JUNCTION, 1, RAIL_SOUTH - 2, Direction.NORTH);

        loadStation(ctx, 27, RAIL_NORTH, Direction.NORTH, "Ore", Items.RAW_GOLD);
        unloadStation(ctx, 27, RAIL_SOUTH, Direction.SOUTH, "Ore");
        loadStation(ctx, RAIL_EAST + 1, RAIL_NORTH + 1, Direction.NORTH, "Timber", Items.SPRUCE_LOG);
        unloadStation(ctx, JUNCTION, RAIL_SOUTH - 3, Direction.NORTH, "Timber");
        sign(ctx, "trains", 30, 5, RAIL_NORTH + 1);
        sign(ctx, "junction", JUNCTION, 4, RAIL_SOUTH - 1);
    }

    private static void track(DemoBuildContext ctx, int x, int y, int z, Direction facing) {
        BlockPos pos = ctx.at(x, y, z);
        ctx.set(pos, FreightTrackBlock.shaped(ctx.level(), pos, facing));
    }

    private static TrainStationBlockEntity station(DemoBuildContext ctx, int x, int z, String line) {
        BlockPos pos = ctx.at(x, 1, z);
        ctx.set(pos, facing(ModBlocks.TRAIN_STATION.get(), Direction.SOUTH));
        if (ctx.level().getBlockEntity(pos) instanceof TrainStationBlockEntity station) {
            station.setLine(line);
            return station;
        }
        return null;
    }

    // A station fed from behind by a duct and an endless item store.
    private static void loadStation(DemoBuildContext ctx, int x, int z, Direction behind, String line, Item cargo) {
        station(ctx, x, z, line);
        int ductZ = z + behind.getStepZ();
        ctx.set(ctx.at(x, 1, ductZ), duct());
        source(ctx, x, 1, ductZ + behind.getStepZ(), cargo);
        ductFace(ctx, x, 1, ductZ, behind, SideMode.INPUT);
        ductFace(ctx, x, 1, ductZ, behind.getOpposite(), SideMode.OUTPUT);
    }

    // A station that a duct under the floor empties into a Trash Can, so trains keep coming for as long as you watch.
    private static void unloadStation(DemoBuildContext ctx, int x, int z, Direction away, String line) {
        TrainStationBlockEntity station = station(ctx, x, z, line);
        if (station != null) {
            station.cycleMode();
        }
        ctx.set(ctx.at(x, 0, z), duct());
        int canZ = z + away.getStepZ();
        ctx.set(ctx.at(x, 0, canZ), za.co.neroland.nerolandcore.registry.ModBlocks.TRASH_CAN.get().defaultBlockState());
        ductFace(ctx, x, 0, z, Direction.UP, SideMode.INPUT);
        ductFace(ctx, x, 0, z, away, SideMode.OUTPUT);
        ctx.set(ctx.at(x, 1, canZ), Blocks.DEEPSLATE_TILES.defaultBlockState());
    }

    // --- Parts -------------------------------------------------------------------------------------------------------

    private static BlockState duct() {
        return ModBlocks.UNIVERSAL_DUCT.get().defaultBlockState();
    }

    private static BlockState facing(Block block, Direction front) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, front) : state;
    }

    private static void fill(DemoBuildContext ctx, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    ctx.set(ctx.at(x, y, z), state);
                }
            }
        }
    }

    private static void battery(DemoBuildContext ctx, int x, int y, int z) {
        ctx.set(ctx.at(x, y, z),
                za.co.neroland.nerolandcore.registry.ModBlocks.CREATIVE_BATTERY.get().defaultBlockState());
    }

    private static void source(DemoBuildContext ctx, int x, int y, int z, Item item) {
        BlockPos pos = ctx.at(x, y, z);
        ctx.set(pos, za.co.neroland.nerolandcore.registry.ModBlocks.CREATIVE_ITEM_STORE.get().defaultBlockState());
        if (ctx.level().getBlockEntity(pos) instanceof CreativeItemStoreBlockEntity store) {
            store.setSource(new ItemStack(item));
        }
    }

    // One face of a duct: what it does there, and which items that duct lets through (none listed = all).
    private static void ductFace(DemoBuildContext ctx, int x, int y, int z, Direction face, SideMode mode,
            Item... allowed) {
        if (ctx.level().getBlockEntity(ctx.at(x, y, z)) instanceof UniversalDuctBlockEntity duct) {
            duct.setFaceMode(face, mode);
            for (int i = 0; i < allowed.length; i++) {
                duct.filter().setItem(i, new ItemStack(allowed[i]));
            }
            duct.setChanged();
        }
    }

    // An import port on top of a duct mast, emptied by the duct below it.
    private static void importPort(DemoBuildContext ctx, int x, int y, int z, String name) {
        BlockPos pos = ctx.at(x, y, z);
        ctx.set(pos, facing(ModBlocks.DRONE_PORT.get(), Direction.SOUTH));
        if (ctx.level().getBlockEntity(pos) instanceof DronePortBlockEntity port) {
            port.cycleMode();
            port.setPortName(name);
        }
        ductFace(ctx, x, y - 1, z, Direction.UP, SideMode.INPUT);
    }

    // An export port with one drone.
    private static void exportPort(DemoBuildContext ctx, int x, int y, int z, String destination) {
        BlockPos pos = ctx.at(x, y, z);
        ctx.set(pos, facing(ModBlocks.DRONE_PORT.get(), Direction.SOUTH));
        if (ctx.level().getBlockEntity(pos) instanceof DronePortBlockEntity port) {
            port.setPortName(destination);
            port.droneSlots().setItem(0, new ItemStack(ModItems.DRONE.get()));
            port.setChanged();
        }
    }

    // A bay of six large cells, three of them holding stock, so the terminal opens on a full list.
    private static void driveBay(DemoBuildContext ctx, int x, int y, int index) {
        BlockPos pos = ctx.at(x, y, NORTH_FRONT);
        ctx.set(pos, facing(ModBlocks.DRIVE_BAY.get(), Direction.SOUTH));
        if (ctx.level().getBlockEntity(pos) instanceof DriveBayBlockEntity bay) {
            for (int slot = 0; slot < bay.bays().getContainerSize(); slot++) {
                ItemStack cell = new ItemStack(ModItems.ITEM_CELL_512K.get());
                int stock = index * 3 + slot;
                if (slot < 3 && stock < STOCK.length) {
                    StorageCellItem.insertItem(cell, new ItemStack(STOCK[stock]), 12_000L + 3_000L * (stock * 7 % 24), false);
                }
                bay.bays().setItem(slot, cell);
            }
            bay.setChanged();
        }
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.nerologistics." + stop + ".title"),
                Component.translatable("demo.nerologistics." + stop + ".try")));
    }
}
//?}
