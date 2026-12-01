package za.co.neroland.nerologistics.neoforge;

//? if <1.20.3 {
/*import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capabilities;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.registry.ModBlockEntities;

// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework). Same surface as the
// RegisterCapabilitiesEvent wiring in NeroLogisticsNeoForge: Core's energy capability and the item handler.
final class LegacyCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "caps");
    private static Map<BlockEntityType<?>, Function<BlockEntity, NeroEnergyStorage>> energy;
    private static Map<BlockEntityType<?>, Boolean> items;

    private LegacyCapabilities() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, LegacyCapabilities::attach);
    }

    private static void tables() {
        if (energy != null) {
            return;
        }
        energy = new HashMap<>();
        energy(ModBlockEntities.NETWORK_CONTROLLER, be -> be.getEnergy());
        energy(ModBlockEntities.AUTO_CRAFTER, be -> be.getEnergy());
        energy(ModBlockEntities.DRONE_PORT, be -> be.getEnergy());
        energy(ModBlockEntities.WIRELESS_CARGO_TERMINAL, be -> be.getEnergy());
        energy(ModBlockEntities.DRONE_HUB, be -> be.getEnergy());
        energy(ModBlockEntities.ROCKET_CARGO_PORT, be -> be.getEnergy());
        energy(ModBlockEntities.LOGISTICS_PROCESSOR, be -> be.getEnergy());
        items = new HashMap<>();
        for (Supplier<? extends BlockEntityType<?>> type : java.util.List.<Supplier<? extends BlockEntityType<?>>>of(
                ModBlockEntities.ITEM_STORAGE, ModBlockEntities.AUTO_CRAFTER, ModBlockEntities.BUFFER,
                ModBlockEntities.DRONE_PORT, ModBlockEntities.TRAIN_STATION, ModBlockEntities.WIRELESS_CARGO_TERMINAL,
                ModBlockEntities.STORAGE_REQUEST_TERMINAL, ModBlockEntities.TRAIN_CARGO_INTERFACE,
                ModBlockEntities.DRONE_HUB, ModBlockEntities.ROCKET_CARGO_PORT)) {
            items.put(type.get(), Boolean.TRUE);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void energy(Supplier<BlockEntityType<T>> type, Function<T, NeroEnergyStorage> getter) {
        energy.put(type.get(), be -> getter.apply((T) be));
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        tables();
        BlockEntity be = event.getObject();
        Function<BlockEntity, NeroEnergyStorage> energyGetter = energy.get(be.getType());
        boolean itemHandler = items.containsKey(be.getType()) && be instanceof WorldlyContainer;
        if (energyGetter == null && !itemHandler) {
            return;
        }
        event.addCapability(ID, new ICapabilityProvider() {
            @Override
            public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                if (cap == NeoForgeEnergyLookup.ENERGY && energyGetter != null) {
                    NeroEnergyStorage storage = energyGetter.apply(be);
                    return storage == null ? LazyOptional.empty() : LazyOptional.of(() -> storage).cast();
                }
                if (cap == Capabilities.ITEM_HANDLER && itemHandler) {
                    WorldlyContainer container = (WorldlyContainer) be;
                    return LazyOptional.of(() -> side != null ? new SidedInvWrapper(container, side)
                            : new InvWrapper(container)).cast();
                }
                return LazyOptional.empty();
            }
        });
    }
}
*///?}
