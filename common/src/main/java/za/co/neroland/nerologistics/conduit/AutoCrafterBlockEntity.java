package za.co.neroland.nerologistics.conduit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import za.co.neroland.nerologistics.menu.AutoCrafterMenu;
import za.co.neroland.nerologistics.network.ConduitEndpoint;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.registry.ModBlockEntities;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * Pattern Crafter (id {@code auto_crafter}). It does two kinds of work on one interval, sharing one energy
 * price and one crafts-per-interval cap that scales with the managing {@link NetworkControllerBlockEntity}:
 * <ul>
 *   <li><b>Orders.</b> Up to nine punched Pattern Cards name crafting recipes. While an order on the network
 *       needs one of them, the crafter takes the exact inputs from network storage and puts the result back
 *       there. Orders go first.</li>
 *   <li><b>The standing order.</b> A 10-slot ghost <b>pattern</b> (3×3 inputs + 1 output) that runs whenever
 *       its inputs are in the inventories on the attached item network, into the crafter's output buffer
 *       (which ducts/hoppers then distribute).</li>
 * </ul>
 */
public class AutoCrafterBlockEntity extends AbstractTerminalBlockEntity implements MenuProvider, PatternHost {

    /** Pattern slots 0–8 = 3×3 inputs, slot 9 = output. */
    public static final int PATTERN_SIZE = 10;
    public static final int OUTPUT_INDEX = 9;
    public static final int BUFFER_SIZE = 9;
    public static final int CARD_SLOTS = 9;
    public static final int ENERGY_CAPACITY = 200_000;
    public static final int ENERGY_MAX_IO = 4_000;

    private final SimpleContainer pattern = new SimpleContainer(PATTERN_SIZE);
    /** The cards live beside the buffer, so hoppers and ducts never pull them out. */
    private final CardContainer cards = new CardContainer(CARD_SLOTS, true, this::setChanged);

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
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoCrafterBlockEntity be) {
        if (level.isClientSide()) {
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
        be.runCrafts(level, network, cap - be.runOrders(level, network, cap));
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
                        true) >= result.getCount() || bufferHasRoom(result));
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
        int kept = InventoryTransfer.insert(this, Direction.UP, stack, stack.getCount());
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

    private void runCrafts(Level level, ConduitNetwork network, int cap) {
        ItemStack output = this.pattern.getItem(OUTPUT_INDEX);
        if (output.isEmpty()) {
            return;
        }
        Map<Integer, Demand> demand = demand();
        if (demand.isEmpty()) {
            return;
        }
        List<Source> sources = collectSources(level, network);
        if (sources.isEmpty()) {
            return;
        }
        int perCraft = NeroLogisticsConfig.autoCraftEnergyPerCraft();
        for (int n = 0; n < cap; n++) {
            if (this.energy.getAmount() < perCraft || !bufferHasRoom(output)) {
                break;
            }
            if (!ingredientsAvailable(sources, demand)) {
                break;
            }
            consumeIngredients(sources, demand);
            InventoryTransfer.insert(this, Direction.UP, output, output.getCount());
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

    /** Distinct input demands keyed by a representative pattern slot (count = matching input slots). */
    private Map<Integer, Demand> demand() {
        Map<Integer, Demand> map = new HashMap<>();
        for (int i = 0; i < OUTPUT_INDEX; i++) {
            ItemStack in = this.pattern.getItem(i);
            if (in.isEmpty()) {
                continue;
            }
            Integer key = null;
            for (Map.Entry<Integer, Demand> e : map.entrySet()) {
                if (ItemStack.isSameItem(e.getValue().sample, in)) {
                    key = e.getKey();
                    break;
                }
            }
            if (key == null) {
                map.put(i, new Demand(in, 1));
            } else {
                map.get(key).count++;
            }
        }
        return map;
    }

    private boolean ingredientsAvailable(List<Source> sources, Map<Integer, Demand> demand) {
        for (Demand d : demand.values()) {
            int have = 0;
            for (Source s : sources) {
                have += InventoryTransfer.count(s.container, s.side, d.sample);
                if (have >= d.count) {
                    break;
                }
            }
            if (have < d.count) {
                return false;
            }
        }
        return true;
    }

    private void consumeIngredients(List<Source> sources, Map<Integer, Demand> demand) {
        for (Demand d : demand.values()) {
            int need = d.count;
            for (Source s : sources) {
                if (need <= 0) {
                    break;
                }
                need -= InventoryTransfer.extract(s.container, s.side, d.sample, need);
            }
        }
    }

    private boolean bufferHasRoom(ItemStack output) {
        int need = output.getCount();
        int max = Math.min(output.getMaxStackSize(), this.buffer.getMaxStackSize());
        for (int i = 0; i < this.buffer.getContainerSize(); i++) {
            ItemStack slot = this.buffer.getItem(i);
            if (slot.isEmpty()) {
                need -= max;
            } else if (ItemStack.isSameItemSameComponents(slot, output)) {
                need -= Math.max(0, max - slot.getCount());
            }
            if (need <= 0) {
                return true;
            }
        }
        return need <= 0;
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

    /** A demanded ingredient: a sample stack (for type matching) and how many the pattern needs per craft. */
    private static final class Demand {
        private final ItemStack sample;
        private int count;

        Demand(ItemStack sample, int count) {
            this.sample = sample;
            this.count = count;
        }
    }

    /** An external inventory on the network and the side to access it from. */
    private record Source(Container container, Direction side) {
    }
}
