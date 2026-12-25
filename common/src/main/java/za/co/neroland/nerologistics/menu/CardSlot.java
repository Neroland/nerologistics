package za.co.neroland.nerologistics.menu;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.craft.CardContainer;

/** A slot for one punched Pattern Card of the kind its block can run. */
final class CardSlot extends Slot {

    private final CardContainer cards;

    CardSlot(CardContainer cards, int index, int x, int y) {
        //? if >=26.4 {
        super(cards, index, x, y, Slot.Section.CONTAINER);
        //?} else {
        /*super(cards, index, x, y);
        *///?}
        this.cards = cards;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.cards.accepts(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
