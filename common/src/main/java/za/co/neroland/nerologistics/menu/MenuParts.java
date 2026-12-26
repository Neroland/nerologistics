package za.co.neroland.nerologistics.menu;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the machine menus share. */
final class MenuParts {

    private MenuParts() {
    }

    /** Whether {@code be} is still in the world and {@code player} within eight blocks of it. */
    static boolean stillValid(BlockEntity be, Player player) {
        BlockPos pos = be.getBlockPos();
        return !be.isRemoved() && be.getLevel() != null && be.getLevel().getBlockEntity(pos) == be
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    /** The 36 player slots a menu ends with: three rows, then the hotbar 58 pixels below the first row. */
    static void addPlayerSlots(Inventory inventory, int x, int y, Consumer<Slot> sink) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                //? if >=26.4 {
                sink.accept(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18,
                        Slot.Section.INVENTORY));
                //?} else {
                /*sink.accept(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
                *///?}
            }
        }
        for (int col = 0; col < 9; col++) {
            //? if >=26.4 {
            sink.accept(new Slot(inventory, col, x + col * 18, y + 58, Slot.Section.HOTBAR));
            //?} else {
            /*sink.accept(new Slot(inventory, col, x + col * 18, y + 58));
            *///?}
        }
    }
}
