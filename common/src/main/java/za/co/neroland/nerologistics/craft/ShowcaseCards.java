package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import za.co.neroland.nerologistics.conduit.AutoCrafterBlockEntity;
import za.co.neroland.nerologistics.conduit.MachineLinkBlockEntity;
import za.co.neroland.nerologistics.item.PatternCardItem;

/**
 * The cards of the gallery and the demo world. Together they make a hopper from raw iron, coal and logs: the
 * link smelts the iron, the crafter makes planks, a chest and the hopper.
 */
public final class ShowcaseCards {

    private ShowcaseCards() {
    }

    /** Loads planks, chest and hopper cards, read from the world's own recipes. */
    public static void load(ServerLevel level, AutoCrafterBlockEntity crafter) {
        ItemStack log = new ItemStack(Items.OAK_LOG);
        ItemStack plank = new ItemStack(Items.OAK_PLANKS);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack chest = new ItemStack(Items.CHEST);
        ItemStack none = ItemStack.EMPTY;
        List<List<ItemStack>> recipes = List.of(
                List.of(log, none, none, none, none, none, none, none, none),
                List.of(plank, plank, plank, plank, none, plank, plank, plank, plank),
                List.of(iron, none, iron, iron, chest, iron, none, iron, none));
        int slot = 0;
        for (List<ItemStack> recipe : recipes) {
            CraftPattern pattern = PatternLookup.crafting(level, new ArrayList<>(recipe));
            // A data pack may have taken a recipe away.
            if (pattern != null) {
                crafter.cards().setItem(slot++, PatternCardItem.punched(pattern));
            }
        }
    }

    /** Loads the smelting card: one coal melts eight raw iron. */
    public static void load(MachineLinkBlockEntity link) {
        link.cards().setItem(0, PatternCardItem.punched(new CraftPattern(
                List.of(new ItemStack(Items.RAW_IRON, 8), new ItemStack(Items.COAL)),
                new ItemStack(Items.IRON_INGOT, 8), List.of(), false)));
    }
}
