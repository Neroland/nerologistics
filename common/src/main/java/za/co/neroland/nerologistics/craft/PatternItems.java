package za.co.neroland.nerologistics.craft;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.item.PatternCardItem;

/**
 * Which items may be part of a pattern. A card carries a full copy of every item on it, and copies cost nothing,
 * so a card on a card or a filled container could grow an item until saves and packets no longer hold it.
 */
public final class PatternItems {

    /** The most item data one item of a pattern may carry, as NBT counts it; plenty for an enchanted tool. */
    static final long MAX_SIZE = 4_096;

    private PatternItems() {
    }

    /** Whether {@code stack} may go on a ghost slot; an empty stack, which clears one, always may. */
    public static boolean allowed(RegistryAccess registries, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        if (stack.getItem() instanceof PatternCardItem) {
            return false;
        }
        Tag tag = ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries),
                stack.copyWithCount(1)).result().orElse(null);
        return tag != null && tag.sizeInBytes() <= MAX_SIZE;
    }
}
