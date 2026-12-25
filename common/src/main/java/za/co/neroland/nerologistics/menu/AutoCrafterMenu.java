package za.co.neroland.nerologistics.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.conduit.AutoCrafterBlockEntity;
import za.co.neroland.nerologistics.craft.CardContainer;
import za.co.neroland.nerologistics.craft.PatternItems;
import za.co.neroland.nerologistics.registry.ModMenuTypes;

/**
 * Auto-crafter menu. Slots: {@code 0–9} ghost pattern (3×3 inputs + the recipe's result) — click an
 * input with a held item to stamp a count-1 copy, click with an empty hand to clear (the held item is never
 * consumed); the server fills in the result; {@code 10–18} the real output buffer (crafted items, takeable); {@code 19–27} the Pattern
 * Cards it runs for orders; then the player inventory.
 */
public class AutoCrafterMenu extends AbstractContainerMenu {

    private static final int PATTERN = AutoCrafterBlockEntity.PATTERN_SIZE; // 10 ghost slots (0..9)
    private static final int OUTPUT = AutoCrafterBlockEntity.BUFFER_SIZE;   // 9 real output slots (10..18)
    private static final int OUTPUT_START = PATTERN;
    private static final int OUTPUT_END = PATTERN + OUTPUT;
    private static final int CARDS = AutoCrafterBlockEntity.CARD_SLOTS;     // 9 Pattern Card slots (19..27)
    private static final int CARDS_END = OUTPUT_END + CARDS;
    private static final int PLAYER_START = CARDS_END;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final Container pattern;
    private final Container output;
    @Nullable
    private final AutoCrafterBlockEntity blockEntity;

    public AutoCrafterMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(PATTERN), new SimpleContainer(OUTPUT),
                new CardContainer(CARDS, true, () -> { }), null);
    }

    public AutoCrafterMenu(int id, Inventory playerInventory, AutoCrafterBlockEntity be) {
        this(id, playerInventory, be.pattern(), be.buffer(), be.cards(), be);
    }

    private AutoCrafterMenu(int id, Inventory playerInventory, Container pattern, Container output,
            CardContainer cards, @Nullable AutoCrafterBlockEntity be) {
        super(ModMenuTypes.AUTO_CRAFTER.get(), id);
        this.pattern = pattern;
        this.output = output;
        this.blockEntity = be;

        // Ghost pattern: 3×3 inputs at left, output to the right.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new GhostSlot(pattern, col + row * 3, 26 + col * 18, 18 + row * 18));
            }
        }
        this.addSlot(new GhostSlot(pattern, AutoCrafterBlockEntity.OUTPUT_INDEX, 116, 36));

        // Real output buffer row.
        for (int col = 0; col < OUTPUT; col++) {
            //? if >=26.4 {
            this.addSlot(new Slot(output, col, 8 + col * 18, 78, Slot.Section.RESULT));
            //?} else {
            /*this.addSlot(new Slot(output, col, 8 + col * 18, 78));
            *///?}
        }

        // Pattern Cards for orders.
        for (int col = 0; col < CARDS; col++) {
            this.addSlot(new CardSlot(cards, col, 8 + col * 18, 110));
        }

        MenuParts.addPlayerSlots(playerInventory, 8, 141, this::addSlot);
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        if (slotId >= 0 && slotId < PATTERN) {
            ItemStack carried = getCarried();
            if (slotId == AutoCrafterBlockEntity.OUTPUT_INDEX
                    || !PatternItems.allowed(player.level().registryAccess(), carried)) {
                return; // the crafting recipe decides the output
            }
            this.pattern.setItem(slotId, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            if (this.blockEntity != null) {
                this.blockEntity.gridChanged();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.output.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < OUTPUT_START) {
            return ItemStack.EMPTY; // ghost slots never move stacks
        }
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < CARDS_END) {
                if (!this.moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.slots.get(OUTPUT_END).mayPlace(stack)) {
                if (!this.moveItemStackTo(stack, OUTPUT_END, CARDS_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, OUTPUT_START, OUTPUT_END, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

}
