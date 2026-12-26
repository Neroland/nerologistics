package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.world.item.ItemStackTemplate;
//?}

import za.co.neroland.nerologistics.storage.ItemKey;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * Puts one run's inputs into a machine and finds its results, through the rules the machine sets for each of
 * its faces. A run goes in whole or not at all.
 *
 * <p>The input that fits the fewest slots is placed first, so fuel ends up in the fuel slot even when the
 * smelting slot would take it too. An input stays in one slot unless it is more than a stack, so two inputs
 * never crowd each other out of a machine with several equal slots.
 */
public final class MachineFeeder {

    private static final Direction[] SIDES = {
            Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.DOWN};

    private MachineFeeder() {
    }

    /** One planned placement. */
    private record Placement(int slot, ItemKey item, int count) {
    }

    /** Whether the whole of {@code inputs} fits right now; with {@code commit} it also goes in. */
    public static boolean feed(Container machine, Map<ItemKey, Integer> inputs, boolean commit) {
        Map<ItemKey, List<Integer>> accepting = new HashMap<>();
        for (ItemKey key : inputs.keySet()) {
            List<Integer> slots = acceptingSlots(machine, key.prototype());
            if (slots.isEmpty()) {
                return false;
            }
            accepting.put(key, slots);
        }
        List<Map.Entry<ItemKey, Integer>> order = new ArrayList<>(inputs.entrySet());
        order.sort(Comparator.comparingInt(entry -> accepting.get(entry.getKey()).size()));

        Set<Integer> claimed = new HashSet<>();
        List<Placement> placements = new ArrayList<>();
        for (Map.Entry<ItemKey, Integer> entry : order) {
            ItemKey key = entry.getKey();
            ItemStack prototype = key.prototype();
            int max = Math.min(prototype.getMaxStackSize(), machine.getMaxStackSize());
            int left = entry.getValue();
            boolean started = false;
            for (int slot : accepting.get(key)) {
                ItemStack inSlot = machine.getItem(slot);
                if (left > 0 && !inSlot.isEmpty() && !claimed.contains(slot)
                        && ItemStack.isSameItemSameComponents(inSlot, prototype)) {
                    started = true;
                    left -= place(placements, claimed, slot, key, Math.min(left, max - inSlot.getCount()));
                }
            }
            for (int slot : accepting.get(key)) {
                if (left <= 0 || (started && entry.getValue() <= max)) {
                    break;
                }
                if (machine.getItem(slot).isEmpty() && !claimed.contains(slot)) {
                    started = true;
                    left -= place(placements, claimed, slot, key, Math.min(left, max));
                }
            }
            if (left > 0) {
                return false;
            }
        }
        if (commit) {
            for (Placement placement : placements) {
                ItemStack inSlot = machine.getItem(placement.slot());
                machine.setItem(placement.slot(),
                        placement.item().prototype().copyWithCount(inSlot.getCount() + placement.count()));
            }
            machine.setChanged();
        }
        return true;
    }

    private static int place(List<Placement> placements, Set<Integer> claimed, int slot, ItemKey key, int count) {
        if (count <= 0) {
            return 0;
        }
        claimed.add(slot);
        placements.add(new Placement(slot, key, count));
        return count;
    }

    private static List<Integer> acceptingSlots(Container machine, ItemStack stack) {
        List<Integer> slots = new ArrayList<>();
        for (Direction side : SIDES) {
            for (int slot : InventoryTransfer.slotsForFace(machine, side)) {
                if (!slots.contains(slot) && InventoryTransfer.canPlace(machine, slot, stack, side)) {
                    slots.add(slot);
                }
            }
        }
        return slots;
    }

    /** What {@code inputs} leave behind when they are used up, such as the bucket of a lava bucket. */
    public static Set<ItemKey> leftovers(Set<ItemKey> inputs) {
        Set<ItemKey> leftovers = new HashSet<>();
        for (ItemKey input : inputs) {
            ItemStack left = leftover(input.prototype().getItem());
            if (!left.isEmpty()) {
                leftovers.add(ItemKey.of(left));
            }
        }
        return leftovers;
    }

    private static ItemStack leftover(Item item) {
        //? if >=26.1 {
        ItemStackTemplate left = item.getCraftingRemainder();
        return left == null ? ItemStack.EMPTY : left.create();
        //?} else if >=1.21.2 {
        /*return item.getCraftingRemainder();
        *///?} else {
        /*Item left = item.getCraftingRemainingItem();
        return left == null ? ItemStack.EMPTY : new ItemStack(left);
        *///?}
    }

    /**
     * Takes up to {@code amount} of {@code item} out of the machine.
     *
     * @param alsoInput the item is an input of another card too, so slots that take it in are left alone
     * @return how many came out
     */
    public static int collect(Container machine, ItemKey item, int amount, boolean alsoInput) {
        List<Integer> inputSlots = alsoInput ? acceptingSlots(machine, item.prototype()) : List.of();
        int got = 0;
        for (Direction side : SIDES) {
            for (int slot : InventoryTransfer.slotsForFace(machine, side)) {
                ItemStack stack = machine.getItem(slot);
                if (got >= amount) {
                    return got;
                }
                if (stack.isEmpty() || inputSlots.contains(slot)
                        || !ItemStack.isSameItemSameComponents(stack, item.prototype())
                        || !InventoryTransfer.canTake(machine, slot, stack, side)) {
                    continue;
                }
                got += machine.removeItem(slot, Math.min(amount - got, stack.getCount())).getCount();
            }
        }
        if (got > 0) {
            machine.setChanged();
        }
        return got;
    }
}
