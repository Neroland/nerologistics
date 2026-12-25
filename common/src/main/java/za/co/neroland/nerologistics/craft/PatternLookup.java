package za.co.neroland.nerologistics.craft;

import java.util.List;
import java.util.Optional;

//? if <1.21 {
/*import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingContainer;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.RecipeType;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.telemetry.NeroLogisticsTelemetry;

/** Asks the server's crafting recipes what a 3x3 grid makes. */
public final class PatternLookup {

    private PatternLookup() {
    }

    /** The crafting pattern of a full nine-cell grid, or {@code null} when it is no recipe. */
    @Nullable
    public static CraftPattern crafting(ServerLevel level, List<ItemStack> grid) {
        if (grid.stream().allMatch(ItemStack::isEmpty)) {
            return null;
        }
        List<ItemStack> cells = grid.stream()
                .map(stack -> stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1)).toList();
        try {
            //? if >=1.21 {
            CraftingInput input = CraftingInput.of(3, 3, cells);
            //?} else {
            /*CraftingGrid input = new CraftingGrid(cells);
            *///?}
            //? if >=1.21.2 {
            Optional<CraftingRecipe> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(holder -> holder.value());
            //?} else if >=1.20.2 {
            /*Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(holder -> holder.value());
            *///?} else {
            /*Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            *///?}
            if (recipe.isEmpty()) {
                return null;
            }
            //? if >=26.1 {
            ItemStack output = recipe.get().assemble(input);
            //?} else {
            /*ItemStack output = recipe.get().assemble(input, level.registryAccess());
            *///?}
            CraftPattern pattern = new CraftPattern(cells, output, recipe.get().getRemainingItems(input), true);
            return pattern.valid() ? pattern : null;
        } catch (RuntimeException e) {
            // A broken recipe of another mod must not take the encoder's menu with it.
            NeroLogisticsTelemetry.captureHandledException(e);
            return null;
        }
    }

    //? if <1.21 {
    /*private static final class CraftingGrid extends SimpleContainer implements CraftingContainer {

        CraftingGrid(List<ItemStack> cells) {
            super(cells.toArray(new ItemStack[0]));
        }

        //? if <1.20.3 {
        /^@Override
        public List<ItemStack> getItems() {
            List<ItemStack> stacks = new java.util.ArrayList<>();
            for (int i = 0; i < getContainerSize(); i++) {
                stacks.add(getItem(i));
            }
            return stacks;
        }
        ^///?}

        @Override
        public int getWidth() {
            return 3;
        }

        @Override
        public int getHeight() {
            return 3;
        }
    }
    *///?}
}
