package za.co.neroland.nerologistics.forge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.EntityRenderersEvent;
//? if >=1.21.6 {
import net.minecraftforge.eventbus.api.bus.BusGroup;
//?} else {
/*import net.minecraftforge.eventbus.api.IEventBus;
*///?}
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import za.co.neroland.nerologistics.client.AutoCrafterScreen;
import za.co.neroland.nerologistics.client.BufferScreen;
import za.co.neroland.nerologistics.client.CellConfigScreen;
import za.co.neroland.nerologistics.client.DeliveryDroneRenderer;
import za.co.neroland.nerologistics.client.DriveBayScreen;
import za.co.neroland.nerologistics.client.DronePortScreen;
import za.co.neroland.nerologistics.client.FilterScreen;
import za.co.neroland.nerologistics.client.FreightTrainRenderer;
import za.co.neroland.nerologistics.client.LogisticsProcessorScreen;
import za.co.neroland.nerologistics.client.MachineLinkScreen;
import za.co.neroland.nerologistics.client.PatternEncoderScreen;
import za.co.neroland.nerologistics.client.StorageRequestScreen;
import za.co.neroland.nerologistics.client.StorageTerminalScreen;
import za.co.neroland.nerologistics.registry.ModEntities;
import za.co.neroland.nerologistics.registry.ModMenuTypes;

/** Forge client-only wiring (screen + entity renderer registration). */
public final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    //? if >=26.4 {
    // Forge 26.4 has no entity-renderer event: the drone renderer is registered with the screens.
    public static void init(BusGroup modBusGroup) {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(ForgeClientSetup::onClientSetup);
    }
    //?} else if >=1.21.9 {
    /*public static void init(BusGroup modBusGroup) {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(ForgeClientSetup::onClientSetup);
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::onRegisterEntityRenderers);
    }
    *///?}
    //? if >=1.21.6 && <1.21.9 {
    /*// Forge 1.21.6 - 1.21.8: mod-bus events are reached through their bus group.
    public static void init(BusGroup modBusGroup) {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(ForgeClientSetup::onClientSetup);
        EntityRenderersEvent.RegisterRenderers.getBus(modBusGroup).addListener(ForgeClientSetup::onRegisterEntityRenderers);
    }
    *///?}
    //? if <1.21.6 {
    /*public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ForgeClientSetup::onClientSetup);
        modEventBus.addListener(ForgeClientSetup::onRegisterEntityRenderers);
    }
    *///?}

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ForgeClientSetup::registerScreens);
    }

    private static void registerScreens() {
        //? if >=26.4 {
        screen(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        screen(ModMenuTypes.FILTER.get(), FilterScreen::new);
        screen(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        screen(ModMenuTypes.MACHINE_LINK.get(), MachineLinkScreen::new);
        screen(ModMenuTypes.PATTERN_ENCODER.get(), PatternEncoderScreen::new);
        screen(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        screen(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        screen(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        screen(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        screen(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        screen(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
        net.minecraft.client.renderer.entity.EntityRendererProvider<
                za.co.neroland.nerologistics.entity.DeliveryDroneEntity> drone = DeliveryDroneRenderer::new;
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.DELIVERY_DRONE.get()),
                drone);
        net.minecraft.client.renderer.entity.EntityRendererProvider<
                za.co.neroland.nerologistics.entity.FreightTrainEntity> train = FreightTrainRenderer::new;
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.FREIGHT_TRAIN.get()),
                train);
        //?} else {
        /*MenuScreens.register(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        MenuScreens.register(ModMenuTypes.FILTER.get(), FilterScreen::new);
        MenuScreens.register(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        MenuScreens.register(ModMenuTypes.MACHINE_LINK.get(), MachineLinkScreen::new);
        MenuScreens.register(ModMenuTypes.PATTERN_ENCODER.get(), PatternEncoderScreen::new);
        MenuScreens.register(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        MenuScreens.register(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        MenuScreens.register(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        MenuScreens.register(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        MenuScreens.register(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        MenuScreens.register(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
        *///?}
    }

    //? if <26.4 {
    /*private static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DELIVERY_DRONE.get(), DeliveryDroneRenderer::new);
        event.registerEntityRenderer(ModEntities.FREIGHT_TRAIN.get(), FreightTrainRenderer::new);
    }
    *///?}

    //? if >=26.4 {
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), ctor);
    }

    // 26.4 keeps screens/renderers in client registries. Forge 26.4 freezes them before mods load and fires no
    // register event for them, so each registry is opened just long enough to add this mod's entries.
    @SuppressWarnings("unchecked")
    private static <T> void registerClient(net.minecraft.core.Registry<T> registry,
            net.minecraft.resources.Identifier id, T value) {
        net.minecraft.core.MappedRegistry<T> mapped = (net.minecraft.core.MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                net.minecraft.core.Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }
    //?}
}
