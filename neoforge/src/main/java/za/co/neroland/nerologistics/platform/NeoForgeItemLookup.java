package za.co.neroland.nerologistics.platform;

//? if >=1.20.3 {
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.transport.ItemPort;

/**
 * NeoForge item bridge. Owns the shared {@code nerologistics:item}
 * {@link BlockCapability} over {@link ItemPort}; ducts and machines register their
 * block-entities against {@link #ITEM} during {@code RegisterCapabilitiesEvent} (wired
 * in Stage 2 once endpoints exist). Registered via {@code META-INF/services}. Mirrors
 * Core's {@code NeoForgeEnergyLookup}.
 */
public final class NeoForgeItemLookup implements IItemLookup {

    /** The NeroLogistics item capability. Endpoints register {@link ItemPort} providers for it. */
    public static final BlockCapability<ItemPort, Direction> ITEM =
            BlockCapability.createSided(
                    Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "item"),
                    ItemPort.class);

    @Nullable
    @Override
    public ItemPort find(Level level, BlockPos pos, @Nullable Direction side) {
        return level.getCapability(ITEM, pos, side);
    }
}
//?} else {
/*import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.CapabilityManager;
import net.neoforged.neoforge.common.capabilities.CapabilityToken;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerologistics.transport.ItemPort;

// NeoForge 20.2: the Forge-style capability system (before the 20.3 capability rework).
public final class NeoForgeItemLookup implements IItemLookup {

    public static final Capability<ItemPort> ITEM = CapabilityManager.get(new CapabilityToken<>() { });

    @Nullable
    @Override
    public ItemPort find(Level level, BlockPos pos, @Nullable Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? null : be.getCapability(ITEM, side).resolve().orElse(null);
    }
}
*///?}
