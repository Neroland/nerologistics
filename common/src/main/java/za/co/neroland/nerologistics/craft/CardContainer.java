package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.item.PatternCardItem;

/** The Pattern Card slots of a block, one card each, with the read patterns kept until a card changes. */
public final class CardContainer extends SimpleContainer {

    /** Whether the slots take crafting cards only, as a crafter has to: nothing checks a hand-set recipe. */
    private final boolean craftingOnly;
    private final Runnable changed;
    @Nullable
    private List<CraftPattern> patterns;

    public CardContainer(int size, boolean craftingOnly, Runnable changed) {
        super(size);
        this.craftingOnly = craftingOnly;
        this.changed = changed;
    }

    /** Whether {@code stack} is a card that works here. */
    public boolean accepts(ItemStack stack) {
        CraftPattern pattern = PatternCardItem.pattern(stack);
        return pattern != null && (pattern.crafting() || !this.craftingOnly);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        this.patterns = null;
        this.changed.run();
    }

    /** The patterns of the cards, in slot order. */
    public List<CraftPattern> patterns() {
        List<CraftPattern> read = this.patterns;
        if (read == null) {
            read = new ArrayList<>();
            for (int i = 0; i < getContainerSize(); i++) {
                if (accepts(getItem(i))) {
                    read.add(PatternCardItem.pattern(getItem(i)));
                }
            }
            read = List.copyOf(read);
            this.patterns = read;
        }
        return read;
    }

    public void save(ValueOutput output) {
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) {
                output.store("Card" + i, ItemStack.OPTIONAL_CODEC, getItem(i));
            }
        }
    }

    public void load(ValueInput input) {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, input.read("Card" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
    }

    /** Drops every card at {@code pos} and empties the slots. */
    public void dropAll(Level level, BlockPos pos) {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack card = removeItemNoUpdate(i);
            if (!card.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, card);
            }
        }
        this.patterns = null;
    }
}
