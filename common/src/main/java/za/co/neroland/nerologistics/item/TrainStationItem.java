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

import za.co.neroland.nerolandcore.platform.Services;
import za.co.neroland.nerologistics.freight.TrainFreight;

/** The Train Station's item. With NeroColonies installed it says that colonies can trade through one. */
public final class TrainStationItem extends BlockItem {

    private static final String COLONIES = "nerocolonies";

    public TrainStationItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Whether there are colonies and the server lets their freight ride. */
    static boolean carriesTrade() {
        return TrainFreight.open() && Services.PLATFORM.isModLoaded(COLONIES);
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
        if (carriesTrade()) {
            tooltip.accept(Component.translatable("tooltip.nerologistics.train_station.colony")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
