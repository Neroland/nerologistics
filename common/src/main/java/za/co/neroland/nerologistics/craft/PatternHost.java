package za.co.neroland.nerologistics.craft;

import java.util.List;

/** A block on an item network that runs punched Pattern Cards: the Pattern Crafter and the Machine Link. */
public interface PatternHost {

    /** The patterns of the cards in this block, in slot order. */
    List<CraftPattern> patterns();
}
