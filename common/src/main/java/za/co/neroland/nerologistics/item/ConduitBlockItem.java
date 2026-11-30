package za.co.neroland.nerologistics.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}

/**
 * Block item for a conduit (duct or cable). Its tooltip says what the conduit carries, what it does not,
 * and how to set its faces, so a player picks the right one without the wiki: the four conduits look
 * alike apart from colour, and an Item Duct or Energy Cable placed against a fluid machine connects
 * visually but never moves fluid.
 */
public final class ConduitBlockItem extends BlockItem {
    private final String name;

    public ConduitBlockItem(Block block, Properties properties, String name) {
        super(block, properties);
        this.name = name;
    }

    /** Translation key prefix for one conduit's tooltip lines ({@code .carries}, {@code .not}). */
    public static String keyPrefix(String name) {
        return "tooltip.nerologistics." + name;
    }

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> lines,
            TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Consumer<Component> tooltip = lines::add;
    *///?}
        tooltip.accept(Component.translatable(keyPrefix(name) + ".carries").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(keyPrefix(name) + ".not").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.translatable("tooltip.nerologistics.conduit.faces").withStyle(ChatFormatting.DARK_GRAY));
    }
}
