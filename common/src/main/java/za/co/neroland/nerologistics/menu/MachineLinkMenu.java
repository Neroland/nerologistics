package za.co.neroland.nerologistics.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.conduit.MachineLinkBlockEntity;
import za.co.neroland.nerologistics.craft.CardContainer;
import za.co.neroland.nerologistics.registry.ModMenuTypes;

/** Machine Link menu: nine Pattern Cards ({@code 0-8}), then the player inventory, and what the clamp holds. */
public class MachineLinkMenu extends AbstractContainerMenu {

    public static final int CARDS = MachineLinkBlockEntity.CARD_SLOTS;
    private static final int PLAYER_END = CARDS + 36;
    /** Synced data travels as shorts, so the block id is split. */
    private static final int LOW_BITS = 15;

    private final ContainerData data;
    @Nullable
    private final MachineLinkBlockEntity blockEntity;

    public MachineLinkMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new CardContainer(CARDS, false, () -> { }), new SimpleContainerData(3), null);
    }

    public MachineLinkMenu(int id, Inventory playerInventory, MachineLinkBlockEntity be) {
        this(id, playerInventory, be.cards(), new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> be.status().ordinal();
                    case 1 -> be.machineBlockId() & ((1 << LOW_BITS) - 1);
                    default -> be.machineBlockId() >> LOW_BITS;
                };
            }

            @Override
            public void set(int index, int value) {
                // read-only view
            }

            @Override
            public int getCount() {
                return 3;
            }
        }, be);
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    private MachineLinkMenu(int id, Inventory playerInventory, CardContainer cards, ContainerData data,
            @Nullable MachineLinkBlockEntity be) {
        super(ModMenuTypes.MACHINE_LINK.get(), id);
        this.data = data;
        this.blockEntity = be;
        for (int col = 0; col < CARDS; col++) {
            this.addSlot(new CardSlot(cards, col, 8 + col * 18, 54));
        }
        MenuParts.addPlayerSlots(playerInventory, 8, 90, this::addSlot);
        this.addDataSlots(data);
    }

    public MachineLinkBlockEntity.Status status() {
        MachineLinkBlockEntity.Status[] all = MachineLinkBlockEntity.Status.values();
        return all[Math.floorMod(this.data.get(0), all.length)];
    }

    /** The block in front of the clamp. */
    public Block machine() {
        return BuiltInRegistries.BLOCK.byId(this.data.get(1) | this.data.get(2) << LOW_BITS);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.blockEntity == null || MenuParts.stillValid(this.blockEntity, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        boolean moved = index < CARDS ? this.moveItemStackTo(stack, CARDS, PLAYER_END, true)
                : this.slots.get(0).mayPlace(stack) && this.moveItemStackTo(stack, 0, CARDS, false);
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
}
