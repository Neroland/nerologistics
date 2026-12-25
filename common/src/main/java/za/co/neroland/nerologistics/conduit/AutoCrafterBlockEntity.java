package za.co.neroland.nerologistics.conduit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.config.NeroLogisticsConfig;
import za.co.neroland.nerologistics.craft.CardContainer;
import za.co.neroland.nerologistics.craft.CraftJob;
import za.co.neroland.nerologistics.craft.CraftNetwork;
import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.craft.CraftQueue;
import za.co.neroland.nerologistics.craft.PatternHost;
import za.co.neroland.nerologistics.craft.PatternLookup;
import za.co.neroland.nerologistics.menu.AutoCrafterMenu;
import za.co.neroland.nerologistics.network.ConduitEndpoint;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.registry.ModBlockEntities;
import za.co.neroland.nerologistics.storage.ItemKey;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * Pattern Crafter (id {@code auto_crafter}). It does two kinds of work on one interval, sharing one energy
 * price and one crafts-per-interval cap that scales with the managing {@link NetworkControllerBlockEntity}:
 * <ul>
 *   <li><b>Orders.</b> Up to nine punched Pattern Cards name crafting recipes. While an order on the network
 *       needs one of them, the crafter takes the exact inputs from network storage and puts the result back
 *       there. Orders go first.</li>
 *   <li><b>The standing order.</b> A ghost grid of nine inputs that has to be a real crafting recipe; the server
 *       looks up what it makes. It runs whenever exactly those inputs are in the inventories on the attached item
 *       network, into the crafter's output buffer (which ducts/hoppers then distribute).</li>
 * </ul>
 */
public class AutoCrafterBlockEntity extends AbstractTerminalBlockEntity implements MenuProvider, PatternHost {

    /** Pattern slots 0–8 = 3×3 inputs, slot 9 = the recipe's result, for show. */
    public static final int PATTERN_SIZE = 10;
    public static final int OUTPUT_INDEX = 9;
    public static final int BUFFER_SIZE = 9;
    public static final int CARD_SLOTS = 9;
    public static final int ENERGY_CAPACITY = 200_000;
    public static final int ENERGY_MAX_IO = 4_000;

    /** How long a looked-up standing order stands before it is checked against the recipes again. */
    private static final int LOOKUP_TICKS = 200;

    private final SimpleContainer pattern = new SimpleContainer(PATTERN_SIZE);
    /** The cards live beside the buffer, so hoppers and ducts never pull them out. */
    private final CardContainer cards = new CardContainer(CARD_SLOTS, true, this::setChanged);

    /** The standing order as last looked up, and the game time of the next look. */
    @Nullable
    private CraftPattern standing;
    private long nextLookup;

    public AutoCrafterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AUTO_CRAFTER.get(), pos, state, BUFFER_SIZE, ENERGY_CAPACITY, ENERGY_MAX_IO);
    }

    public SimpleContainer pattern() {
        return this.pattern;
    }

    public CardContainer cards() {
        return this.cards;
    }

    @Override
    public List<CraftPattern> patterns() {
        return this.cards.patterns();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.nerologistics.auto_crafter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        if (this.level instanceof ServerLevel serverLevel) {
            standingOrder(serverLevel);
        }
        return new AutoCrafterMenu(id, playerInventory, this);
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?}
        for (int i = 0; i < PATTERN_SIZE; i++) {
            output.store("Pat" + i, ItemStack.OPTIONAL_CODEC, this.pattern.getItem(i));
        }
        this.cards.save(output);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?}
        for (int i = 0; i < PATTERN_SIZE; i++) {
            this.pattern.setItem(i, input.read("Pat" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.cards.load(input);
        this.nextLookup = 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoCrafterBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!NeroLogisticsConfig.enableAutoCrafting()) {
            return;
        }
        // Position-hash phase stagger: spreads many crafters across the interval instead of a
        // thundering herd all crafting on the same tick.
        int interval = NeroLogisticsConfig.craftIntervalTicks();
        if (level.getGameTime() % interval != Math.floorMod(pos.hashCode(), interval)) {
            return;
        }
        ConduitNetwork network = CraftNetwork.adjacentItemNetwork(level, pos);
        if (network == null) {
            return;
        }
        int cap = be.scaledCraftCap(level, network);
        be.runCrafts(serverLevel, network, cap - be.runOrders(level, network, cap));
    }

    /** Runs what the network's orders want from this crafter's cards. @return crafts done */
    private int runOrders(Level level, ConduitNetwork network, int cap) {
        if (!CraftNetwork.enabled() || patterns().isEmpty()) {
            return 0;
        }
        CraftQueue<CraftPattern> queue = CraftNetwork.queue(level, network);
        if (queue == null || queue.isEmpty()) {
            return 0;
        }
        int perCraft = NeroLogisticsConfig.autoCraftEnergyPerCraft();
        int done = 0;
        for (CraftPattern card : patterns()) {
            while (done < cap && this.energy.getAmount() >= perCraft) {
                CraftJob<CraftPattern> job = queue.jobFor(card);
                ItemStack result = card.result();
                boolean room = job != null && (network.storageIndex().insertItem(level, result, result.getCount(),
                        true) >= result.getCount() || bufferFits(List.of(result)));
                if (!room || !CraftNetwork.takeInputs(level, network, card.inputs(), this::keepOrDrop)) {
                    break;
                }
                CraftNetwork.store(level, network, card.output(), card.outputCount(), this::keepOrDrop);
                card.returned().forEach((key, count) ->
                        CraftNetwork.store(level, network, key, count, this::keepOrDrop));
                queue.crafted(job, card);
                consumeEnergy(perCraft);
                done++;
            }
        }
        if (done > 0) {
            NetworkControllerBlockEntity controller = CraftNetwork.controller(level, network);
            if (controller != null) {
                controller.setChanged();
            }
            setChanged();
        }
        return done;
    }

    /** Items storage has no room for wait in the output buffer; past that they drop here, never vanish. */
    private void keepOrDrop(ItemStack stack) {
        int kept = InventoryTransfer.insert(this.buffer, Direction.UP, stack, stack.getCount());
        setChanged();
        if (kept < stack.getCount() && this.level != null) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.0D,
                    this.worldPosition.getZ() + 0.5D, stack.copyWithCount(stack.getCount() - kept));
        }
    }

    /** The cards drop with the block. */
    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Before 1.21.5 there is no block-entity removal hook; the block's onRemove calls this.
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        if (this.level != null) {
            this.cards.dropAll(this.level, pos);
        }
    }

    /** The grid changed: the server works out what it makes now. */
    public void gridChanged() {
        this.nextLookup = 0;
        if (this.level instanceof ServerLevel serverLevel) {
            standingOrder(serverLevel);
        }
        setChanged();
    }

    /**
     * What the ghost grid makes, or {@code null} when it is no crafting recipe. The output slot only ever shows
     * this result; nobody can set it. Looked up again now and then, because a datapack reload can change it.
     */
    @Nullable
    private CraftPattern standingOrder(ServerLevel level) {
        long now = level.getGameTime();
        if (now >= this.nextLookup) {
            this.nextLookup = now + LOOKUP_TICKS;
            List<ItemStack> grid = new ArrayList<>(OUTPUT_INDEX);
            for (int i = 0; i < OUTPUT_INDEX; i++) {
                grid.add(this.pattern.getItem(i));
            }
            this.standing = PatternLookup.crafting(level, grid);
            this.pattern.setItem(OUTPUT_INDEX,
                    this.standing == null ? ItemStack.EMPTY : this.standing.result().copy());
        }
        return this.standing;
    }

    private void runCrafts(ServerLevel level, ConduitNetwork network, int cap) {
        CraftPattern order = cap <= 0 ? null : standingOrder(level);
        if (order == null) {
            return;
        }
        List<Source> sources = collectSources(level, network);
        if (sources.isEmpty()) {
            return;
        }
        List<ItemStack> made = new ArrayList<>();
        made.add(order.result());
        order.returned().forEach((key, count) -> made.add(key.prototype().copyWithCount(count)));
        int perCraft = NeroLogisticsConfig.autoCraftEnergyPerCraft();
        for (int n = 0; n < cap; n++) {
            if (this.energy.getAmount() < perCraft || !bufferFits(made) || !available(sources, order.inputs())
                    || !take(sources, order.inputs())) {
                break;
            }
            made.forEach(this::keepOrDrop);
            consumeEnergy(perCraft);
            setChanged();
        }
    }

    /** Crafts allowed this interval: base config × the managing controller's throughput multiplier. */
    private int scaledCraftCap(Level level, ConduitNetwork network) {
        int base = NeroLogisticsConfig.autoCraftsPerInterval();
        double mult = network.capacityMultiplier(level);
        return Math.max(1, (int) Math.round(base * mult));
    }

    private static boolean available(List<Source> sources, Map<ItemKey, Integer> inputs) {
        for (Map.Entry<ItemKey, Integer> input : inputs.entrySet()) {
            int have = 0;
            for (Source source : sources) {
                have += InventoryTransfer.countExact(source.container, source.side, input.getKey().prototype());
            }
            if (have < input.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Takes the inputs of one craft, or nothing. Two inventories can be doors onto the same goods, so what was
     * counted may not all be there; then everything taken goes back.
     */
    private boolean take(List<Source> sources, Map<ItemKey, Integer> inputs) {
        Map<ItemKey, Integer> taken = new HashMap<>();
        boolean complete = true;
        for (Map.Entry<ItemKey, Integer> input : inputs.entrySet()) {
            ItemStack item = input.getKey().prototype();
            int need = input.getValue();
            for (Source source : sources) {
                if (need > 0) {
                    need -= InventoryTransfer.extractExact(source.container, source.side, item, need);
                }
            }
            taken.put(input.getKey(), input.getValue() - need);
            complete &= need <= 0;
        }
        if (!complete) {
            taken.forEach((key, count) -> {
                int left = count;
                for (Source source : sources) {
                    if (left > 0) {
                        left -= InventoryTransfer.insert(source.container, source.side, key.prototype(), left);
                    }
                }
                if (left > 0) {
                    keepOrDrop(key.prototype().copyWithCount(left));
                }
            });
        }
        return complete;
    }

    /** Whether all of {@code stacks} fit into the output buffer together. */
    private boolean bufferFits(List<ItemStack> stacks) {
        SimpleContainer trial = new SimpleContainer(this.buffer.getContainerSize());
        for (int i = 0; i < trial.getContainerSize(); i++) {
            trial.setItem(i, this.buffer.getItem(i).copy());
        }
        for (ItemStack stack : stacks) {
            if (!trial.addItem(stack.copy()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** External inventories on the network, resolved from the cached endpoint list (no member walk). */
    private List<Source> collectSources(Level level, ConduitNetwork network) {
        Map<BlockPos, Source> map = new HashMap<>();
        for (ConduitEndpoint ep : network.endpoints(level)) {
            BlockPos neighbor = ep.neighborPos();
            if (map.containsKey(neighbor)) {
                continue;
            }
            Container container = InventoryTransfer.containerAt(level, neighbor);
            if (container == null || container == this) {
                continue;
            }
            map.put(neighbor.immutable(), new Source(container, ep.neighborSide()));
        }
        return new ArrayList<>(map.values());
    }

    /** An external inventory on the network and the side to access it from. */
    private record Source(Container container, Direction side) {
    }
}
