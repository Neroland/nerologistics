package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.storage.ItemKey;

/**
 * The recipe punched into a Pattern Card: nine input cells, one output and what a run hands back. Immutable,
 * with value equality, because it is item data and because orders find their steps by recipe.
 *
 * <p>A <em>crafting</em> pattern was checked against a real crafting recipe by the Pattern Encoder and runs in
 * a Pattern Crafter. A <em>machine</em> pattern was filled in by hand, so nothing vouches for its output; it
 * runs only in a Machine Link, where a real machine has to make the item.
 */
public final class CraftPattern implements CraftRecipe<ItemKey> {

    /** Input cells of a pattern. */
    public static final int GRID_SIZE = 9;

    public static final Codec<CraftPattern> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("grid").forGetter(pattern -> pattern.grid),
            ItemStack.OPTIONAL_CODEC.fieldOf("output").forGetter(pattern -> pattern.output),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("returned", List.of())
                    .forGetter(pattern -> pattern.leftovers),
            Codec.BOOL.fieldOf("crafting").forGetter(pattern -> pattern.crafting)
    ).apply(inst, CraftPattern::new));

    private final List<ItemStack> grid;
    private final ItemStack output;
    private final List<ItemStack> leftovers;
    private final boolean crafting;

    private final Map<ItemKey, Integer> inputs;
    private final Map<ItemKey, Integer> returned;
    private final ItemKey outputKey;
    private final int hash;

    public CraftPattern(List<ItemStack> grid, ItemStack output, List<ItemStack> leftovers, boolean crafting) {
        List<ItemStack> cells = new ArrayList<>(GRID_SIZE);
        for (int i = 0; i < GRID_SIZE; i++) {
            cells.add(i < grid.size() ? grid.get(i).copy() : ItemStack.EMPTY);
        }
        this.grid = Collections.unmodifiableList(cells);
        this.output = output.copy();
        this.leftovers = leftovers.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
        this.crafting = crafting;
        this.inputs = Collections.unmodifiableMap(sum(this.grid));
        this.returned = Collections.unmodifiableMap(sum(this.leftovers));
        this.outputKey = ItemKey.of(this.output);
        this.hash = 31 * (31 * (31 * this.inputs.hashCode() + this.returned.hashCode()) + this.outputKey.hashCode())
                + this.output.getCount();
    }

    private static Map<ItemKey, Integer> sum(List<ItemStack> stacks) {
        Map<ItemKey, Integer> sum = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                sum.merge(ItemKey.of(stack), stack.getCount(), Integer::sum);
            }
        }
        return sum;
    }

    /** Whether the pattern has something to use and something to make. */
    public boolean valid() {
        return !this.output.isEmpty() && !this.inputs.isEmpty();
    }

    /** Whether a crafting recipe backs this pattern; otherwise it is for a machine. */
    public boolean crafting() {
        return this.crafting;
    }

    /** What one run makes, with its count. Callers must not change it. */
    public ItemStack result() {
        return this.output;
    }

    /** The nine cells, empty ones included. Callers must not change the stacks. */
    public List<ItemStack> grid() {
        return this.grid;
    }

    @Override
    public Map<ItemKey, Integer> inputs() {
        return this.inputs;
    }

    @Override
    public ItemKey output() {
        return this.outputKey;
    }

    @Override
    public int outputCount() {
        return Math.max(1, this.output.getCount());
    }

    @Override
    public Map<ItemKey, Integer> returned() {
        return this.returned;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        return obj instanceof CraftPattern other
                && this.hash == other.hash
                && this.crafting == other.crafting
                && this.output.getCount() == other.output.getCount()
                && this.outputKey.equals(other.outputKey)
                && sameStacks(this.grid, other.grid)
                && this.returned.equals(other.returned);
    }

    private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.matches(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        return this.hash;
    }
}
