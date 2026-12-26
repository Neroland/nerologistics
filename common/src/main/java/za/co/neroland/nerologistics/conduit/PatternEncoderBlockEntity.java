package za.co.neroland.nerologistics.conduit;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.craft.PatternLookup;
import za.co.neroland.nerologistics.item.PatternCardItem;
import za.co.neroland.nerologistics.menu.PatternEncoderMenu;
import za.co.neroland.nerologistics.registry.ModBlockEntities;
import za.co.neroland.nerologistics.registry.ModItems;

/**
 * Pattern Encoder: turns the recipe laid out on its ghost grid into a punched Pattern Card. In crafting mode
 * the server looks the recipe up and fills in the result, so a crafting card is always a real recipe. In
 * machine mode the player sets counts and result; those cards run only in a Machine Link.
 */
public class PatternEncoderBlockEntity extends BlockEntity implements MenuProvider {

    /** Nine inputs and the output. */
    public static final int GRID_SIZE = CraftPattern.GRID_SIZE + 1;
    public static final int OUTPUT_INDEX = CraftPattern.GRID_SIZE;

    private final SimpleContainer grid = new SimpleContainer(GRID_SIZE);
    /** The card to write on, and the written cards. */
    private final SimpleContainer cards = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            PatternEncoderBlockEntity.this.setChanged();
        }
    };
    private boolean machineMode;

    public PatternEncoderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PATTERN_ENCODER.get(), pos, state);
    }

    public SimpleContainer grid() {
        return this.grid;
    }

    public SimpleContainer cards() {
        return this.cards;
    }

    public boolean machineMode() {
        return this.machineMode;
    }

    /** Blank cards and punched ones can both be written on. */
    public static boolean isCard(ItemStack stack) {
        return stack.is(ModItems.BLANK_PATTERN_CARD.get()) || stack.is(ModItems.PATTERN_CARD.get());
    }

    private List<ItemStack> inputs() {
        List<ItemStack> inputs = new ArrayList<>(CraftPattern.GRID_SIZE);
        for (int i = 0; i < CraftPattern.GRID_SIZE; i++) {
            inputs.add(this.grid.getItem(i));
        }
        return inputs;
    }

    /** The pattern the grid stands for, or {@code null} when it is incomplete or no recipe. */
    @Nullable
    private CraftPattern pattern() {
        if (this.machineMode) {
            CraftPattern pattern = new CraftPattern(inputs(), this.grid.getItem(OUTPUT_INDEX), List.of(), false);
            return pattern.valid() ? pattern : null;
        }
        return this.level instanceof ServerLevel serverLevel ? PatternLookup.crafting(serverLevel, inputs()) : null;
    }

    /** Shows the recipe's result after a change. */
    public void gridChanged() {
        if (!this.machineMode && this.level instanceof ServerLevel) {
            CraftPattern pattern = pattern();
            this.grid.setItem(OUTPUT_INDEX, pattern == null ? ItemStack.EMPTY : pattern.result().copy());
        }
        setChanged();
    }

    public void toggleMode() {
        this.machineMode = !this.machineMode;
        if (!this.machineMode) {
            for (int i = 0; i < CraftPattern.GRID_SIZE; i++) {
                ItemStack stack = this.grid.getItem(i);
                this.grid.setItem(i, stack.isEmpty() ? stack : stack.copyWithCount(1));
            }
        }
        gridChanged();
    }

    public void clearGrid() {
        this.grid.clearContent();
        setChanged();
    }

    /** Writes one card, if there is a recipe, a card to write on and room for the result. */
    public void write() {
        ItemStack blank = this.cards.getItem(0);
        CraftPattern pattern = isCard(blank) ? pattern() : null;
        if (pattern == null) {
            return;
        }
        ItemStack card = PatternCardItem.punched(pattern);
        ItemStack written = this.cards.getItem(1);
        if (written.isEmpty()) {
            this.cards.setItem(1, card);
        } else if (ItemStack.isSameItemSameComponents(written, card) && written.getCount() < written.getMaxStackSize()) {
            written.grow(1);
        } else {
            return;
        }
        this.cards.removeItem(0, 1);
        setChanged();
    }

    /** The cards drop with the block; the grid only shows items. */
    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Before 1.21.5 there is no block-entity removal hook; the block's onRemove calls this.
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        if (this.level != null) {
            Containers.dropContents(this.level, pos, this.cards);
            this.cards.clearContent();
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.nerologistics.pattern_encoder");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new PatternEncoderMenu(id, playerInventory, this);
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
        output.putInt("Machine", this.machineMode ? 1 : 0);
        for (int i = 0; i < GRID_SIZE; i++) {
            output.store("Grid" + i, ItemStack.OPTIONAL_CODEC, this.grid.getItem(i));
        }
        output.store("Blank", ItemStack.OPTIONAL_CODEC, this.cards.getItem(0));
        output.store("Written", ItemStack.OPTIONAL_CODEC, this.cards.getItem(1));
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
        this.machineMode = input.getIntOr("Machine", 0) != 0;
        for (int i = 0; i < GRID_SIZE; i++) {
            this.grid.setItem(i, input.read("Grid" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.cards.setItem(0, input.read("Blank", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        this.cards.setItem(1, input.read("Written", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }
}
