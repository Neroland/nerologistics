package za.co.neroland.nerologistics.conduit;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import za.co.neroland.nerologistics.craft.MachineFeeder;
import za.co.neroland.nerologistics.craft.PatternHost;
import za.co.neroland.nerologistics.menu.MachineLinkMenu;
import za.co.neroland.nerologistics.network.ConduitNetwork;
import za.co.neroland.nerologistics.registry.ModBlockEntities;
import za.co.neroland.nerologistics.storage.ItemKey;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * Machine Link: a clamp on any machine with an inventory. Its cards tell the network what the machine can
 * make. While an order needs one of them, the link hands the machine the inputs of whole runs; whenever the
 * machine holds something a card makes, the link brings it into network storage. It needs no power, and it is
 * deliberately no container, so ducts and storage never treat the cards as stock.
 */
public class MachineLinkBlockEntity extends BlockEntity implements MenuProvider, PatternHost {

    public static final int CARD_SLOTS = 9;

    /** What the link sees, for its screen. Sent as an ordinal; append only. */
    public enum Status { NO_NETWORK, NO_MACHINE, NOT_A_MACHINE, READY }

    private final CardContainer cards = new CardContainer(CARD_SLOTS, false, this::setChanged);

    public MachineLinkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE_LINK.get(), pos, state);
    }

    public CardContainer cards() {
        return this.cards;
    }

    @Override
    public List<CraftPattern> patterns() {
        return this.cards.patterns();
    }

    private BlockPos machinePos() {
        return this.worldPosition.relative(getBlockState().getValue(MachineLinkBlock.FACING));
    }

    /** The machine this link holds on to, or {@code null}. Never loads a chunk. */
    @Nullable
    private Container machine(Level level) {
        BlockPos pos = machinePos();
        if (!level.isLoaded(pos) || level.getBlockEntity(pos) instanceof AbstractConduitBlockEntity) {
            return null;
        }
        return InventoryTransfer.containerAt(level, pos);
    }

    public Status status() {
        if (this.level == null || CraftNetwork.adjacentItemNetwork(this.level, this.worldPosition) == null) {
            return Status.NO_NETWORK;
        }
        if (!this.level.isLoaded(machinePos()) || this.level.getBlockState(machinePos()).isAir()) {
            return Status.NO_MACHINE;
        }
        return machine(this.level) == null ? Status.NOT_A_MACHINE : Status.READY;
    }

    /** Registry id of the block in front of the clamp, for the screen. */
    public int machineBlockId() {
        return this.level == null || !this.level.isLoaded(machinePos()) ? 0
                : BuiltInRegistries.BLOCK.getId(this.level.getBlockState(machinePos()).getBlock());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineLinkBlockEntity be) {
        int interval = NeroLogisticsConfig.craftIntervalTicks();
        if (level.isClientSide() || !CraftNetwork.enabled() || be.patterns().isEmpty()
                || level.getGameTime() % interval != Math.floorMod(pos.hashCode(), interval)) {
            return;
        }
        Container machine = be.machine(level);
        ConduitNetwork network = machine == null ? null : CraftNetwork.adjacentItemNetwork(level, pos);
        if (network == null) {
            return;
        }
        CraftQueue<CraftPattern> queue = CraftNetwork.queue(level, network);
        boolean changed = be.collect(level, network, machine, queue);
        if (queue != null && !queue.isEmpty()) {
            changed |= be.feed(level, network, machine, queue);
        }
        NetworkControllerBlockEntity controller = changed ? CraftNetwork.controller(level, network) : null;
        if (controller != null) {
            controller.setChanged();
        }
    }

    /** Brings finished items into storage, whether an order still waits for them or not. */
    private boolean collect(Level level, ConduitNetwork network, Container machine,
            @Nullable CraftQueue<CraftPattern> queue) {
        Set<ItemKey> inputs = new HashSet<>();
        Set<ItemKey> outputs = new java.util.LinkedHashSet<>();
        for (CraftPattern card : patterns()) {
            inputs.addAll(card.inputs().keySet());
            outputs.add(card.output());
        }
        // What an input leaves behind, like the bucket of burnt lava, would block its slot for the next run.
        Set<ItemKey> leftovers = MachineFeeder.leftovers(inputs);
        leftovers.removeAll(outputs);
        for (ItemKey leftover : leftovers) {
            fetch(level, network, machine, leftover, inputs.contains(leftover));
        }
        boolean booked = false;
        for (ItemKey output : outputs) {
            int got = fetch(level, network, machine, output, inputs.contains(output));
            if (got > 0 && queue != null) {
                queue.machineReturned(output, got);
                booked = true;
            }
        }
        return booked;
    }

    /** Moves up to a stack of {@code item} from the machine into storage. @return how many moved */
    private int fetch(Level level, ConduitNetwork network, Container machine, ItemKey item, boolean alsoInput) {
        int room = (int) network.storageIndex().insertItem(level, item.prototype(),
                item.prototype().getMaxStackSize(), true);
        int got = room <= 0 ? 0 : MachineFeeder.collect(machine, item, room, alsoInput);
        CraftNetwork.store(level, network, item, got, this::drop);
        return got;
    }

    private boolean feed(Level level, ConduitNetwork network, Container machine, CraftQueue<CraftPattern> queue) {
        int left = NeroLogisticsConfig.autoCraftsPerInterval();
        boolean fed = false;
        for (CraftPattern card : patterns()) {
            while (left > 0) {
                CraftJob<CraftPattern> job = queue.jobFor(card);
                if (job == null || !MachineFeeder.feed(machine, card.inputs(), false)
                        || !CraftNetwork.takeInputs(level, network, card.inputs(), this::drop)) {
                    break;
                }
                if (!MachineFeeder.feed(machine, card.inputs(), true)) {
                    // Taking the inputs changed the machine, which may be storage of this network itself.
                    card.inputs().forEach((key, count) ->
                            CraftNetwork.store(level, network, key, count, this::drop));
                    break;
                }
                queue.sentToMachine(job, card);
                fed = true;
                left--;
            }
        }
        return fed;
    }

    /** Only reached when storage fills up in the middle of a move. */
    private void drop(ItemStack stack) {
        if (this.level != null) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                    this.worldPosition.getZ() + 0.5D, stack);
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

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.nerologistics.machine_link");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new MachineLinkMenu(id, playerInventory, this);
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
        this.cards.load(input);
    }
}
