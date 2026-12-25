package za.co.neroland.nerologistics.item;

import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.craft.CraftPattern;
import za.co.neroland.nerologistics.registry.ModDataComponents;
import za.co.neroland.nerologistics.registry.ModItems;
import za.co.neroland.nerologistics.storage.ItemKey;

/** A punched Pattern Card: one recipe for a Pattern Crafter or a Machine Link, written by a Pattern Encoder. */
public final class PatternCardItem extends Item {

    public PatternCardItem(Properties properties) {
        super(properties);
    }

    /** The recipe on {@code stack}, or {@code null} when it is no usable card. */
    @Nullable
    public static CraftPattern pattern(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof PatternCardItem)) {
            return null;
        }
        CraftPattern pattern;
        try {
            pattern = ModDataComponents.CRAFTING_PATTERN.get(stack);
        } catch (IllegalStateException e) {
            return null; // before 1.20.5: the card names an item that is no longer installed
        }
        return pattern != null && pattern.valid() ? pattern : null;
    }

    /** A new card with {@code pattern} punched into it. */
    public static ItemStack punched(CraftPattern pattern) {
        ItemStack card = new ItemStack(ModItems.PATTERN_CARD.get());
        ModDataComponents.CRAFTING_PATTERN.set(card, pattern);
        return card;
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
        CraftPattern pattern = pattern(stack);
        if (pattern == null) {
            tooltip.accept(Component.translatable("tooltip.nerologistics.pattern_card.empty")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatable("tooltip.nerologistics.pattern_card.makes",
                pattern.outputCount(), pattern.result().getHoverName()).withStyle(ChatFormatting.AQUA));
        for (Map.Entry<ItemKey, Integer> input : pattern.inputs().entrySet()) {
            tooltip.accept(Component.translatable("tooltip.nerologistics.pattern_card.input",
                    input.getValue(), input.getKey().prototype().getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.accept(Component.translatable(pattern.crafting() ? "tooltip.nerologistics.pattern_card.crafting"
                : "tooltip.nerologistics.pattern_card.machine").withStyle(ChatFormatting.DARK_GRAY));
    }
}
