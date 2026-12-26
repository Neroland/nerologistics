package za.co.neroland.nerologistics.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A slot that only shows a pattern: its menu sets and clears it, and no stack ever goes in or out. */
final class GhostSlot extends Slot {
    GhostSlot(Container container, int index, int x, int y) {
        //? if >=26.4 {
        super(container, index, x, y, Slot.Section.CONTAINER);
        //?} else {
        /*super(container, index, x, y);
        *///?}
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }
}
