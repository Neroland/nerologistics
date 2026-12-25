package za.co.neroland.nerologistics.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.conduit.PatternEncoderBlockEntity;
import za.co.neroland.nerologistics.craft.PatternItems;
import za.co.neroland.nerologistics.registry.ModMenuTypes;

/**
 * Pattern Encoder menu. Slots: {@code 0-8} the ghost grid, {@code 9} the ghost output, {@code 10} the card to
 * write on, {@code 11} the written cards, then the player inventory. Ghost slots copy what is on the cursor
 * and never take it. In crafting mode the server fills in the output; in machine mode counts matter and the
 * player sets the output too.
 */
public class PatternEncoderMenu extends AbstractContainerMenu {

    public static final int GHOSTS = PatternEncoderBlockEntity.GRID_SIZE;
    public static final int OUTPUT = PatternEncoderBlockEntity.OUTPUT_INDEX;
    public static final int CARD_SLOT = GHOSTS;
    public static final int RESULT_SLOT = GHOSTS + 1;
    private static final int PLAYER_START = GHOSTS + 2;
    private static final int PLAYER_END = PLAYER_START + 36;

    /** Menu buttons. */
    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_CLEAR = 1;
    public static final int BUTTON_WRITE = 2;

    private final Container grid;
    private final ContainerData data;
    @Nullable
    private final PatternEncoderBlockEntity blockEntity;

    public PatternEncoderMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(GHOSTS), new SimpleContainer(2), new SimpleContainerData(1), null);
    }

    public PatternEncoderMenu(int id, Inventory playerInventory, PatternEncoderBlockEntity be) {
        this(id, playerInventory, be.grid(), be.cards(), new ContainerData() {
            @Override
            public int get(int index) {
                return be.machineMode() ? 1 : 0;
            }

            @Override
            public void set(int index, int value) {
                // read-only view
            }

            @Override
            public int getCount() {
                return 1;
            }
        }, be);
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    private PatternEncoderMenu(int id, Inventory playerInventory, Container grid, Container cards, ContainerData data,
            @Nullable PatternEncoderBlockEntity be) {
        super(ModMenuTypes.PATTERN_ENCODER.get(), id);
        this.grid = grid;
        this.data = data;
        this.blockEntity = be;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new GhostSlot(grid, col + row * 3, 8 + col * 18, 20 + row * 18));
            }
        }
        this.addSlot(new GhostSlot(grid, OUTPUT, 88, 38));
        this.addSlot(new TraySlot(cards, 0, 8, 84, true));
        this.addSlot(new TraySlot(cards, 1, 152, 84, false));
        MenuParts.addPlayerSlots(playerInventory, 8, 118, this::addSlot);
        this.addDataSlots(data);
    }

    public boolean machineMode() {
        return this.data.get(0) != 0;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        if (slotId < 0 || slotId >= GHOSTS) {
            super.clicked(slotId, button, clickType, player);
            return;
        }
        if (slotId == OUTPUT && !machineMode()) {
            return; // the crafting recipe decides
        }
        ItemStack carried = getCarried();
        if (!PatternItems.allowed(player.level().registryAccess(), carried)) {
            return;
        }
        ItemStack shown = this.grid.getItem(slotId);
        boolean one = button == 1;
        ItemStack next;
        if (!machineMode()) {
            next = carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1);
        } else if (carried.isEmpty()) {
            next = one && shown.getCount() > 1 ? shown.copyWithCount(shown.getCount() - 1) : ItemStack.EMPTY;
        } else if (one && ItemStack.isSameItemSameComponents(carried, shown)) {
            next = shown.copyWithCount(Math.min(shown.getMaxStackSize(), shown.getCount() + 1));
        } else {
            next = one ? carried.copyWithCount(1) : carried.copy();
        }
        this.grid.setItem(slotId, next);
        if (this.blockEntity != null) {
            this.blockEntity.gridChanged();
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.blockEntity == null) {
            return false;
        }
        switch (id) {
            case BUTTON_MODE -> this.blockEntity.toggleMode();
            case BUTTON_CLEAR -> this.blockEntity.clearGrid();
            case BUTTON_WRITE -> this.blockEntity.write();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.blockEntity == null || MenuParts.stillValid(this.blockEntity, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (index < GHOSTS || slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        boolean moved = index < PLAYER_START ? this.moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)
                : this.slots.get(CARD_SLOT).mayPlace(stack)
                        && this.moveItemStackTo(stack, CARD_SLOT, CARD_SLOT + 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    /** The card tray: blank or old cards go in on the left, written ones come out on the right. */
    private static final class TraySlot extends Slot {
        private final boolean input;

        TraySlot(Container container, int index, int x, int y, boolean input) {
            //? if >=26.4 {
            super(container, index, x, y, input ? Slot.Section.CONTAINER : Slot.Section.RESULT);
            //?} else {
            /*super(container, index, x, y);
            *///?}
            this.input = input;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.input && PatternEncoderBlockEntity.isCard(stack);
        }
    }
}
