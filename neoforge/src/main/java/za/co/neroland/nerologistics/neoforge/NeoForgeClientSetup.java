package za.co.neroland.nerologistics.neoforge;

import net.neoforged.bus.api.IEventBus;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
//? if >=1.20.4 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}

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

/** NeoForge client-only wiring (screen + entity renderer registration). Loaded only behind Dist.CLIENT. */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        //? if >=26.4 {
        // 26.4 keeps menu screens and entity renderers in client registries, filled through RegisterEvent.
        modEventBus.addListener(NeoForgeClientSetup::onRegisterClientRegistries);
        //?} else if >=1.20.4 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterScreens);
        *///?} else {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(NeoForgeClientSetup::registerLegacyScreens));
        *///?}
        //? if <26.4 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterRenderers);
        *///?}
    }

    //? if >=26.4 {
    private static void onRegisterClientRegistries(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
            screen(helper, ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
            screen(helper, ModMenuTypes.FILTER.get(), FilterScreen::new);
            screen(helper, ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
            screen(helper, ModMenuTypes.MACHINE_LINK.get(), MachineLinkScreen::new);
            screen(helper, ModMenuTypes.PATTERN_ENCODER.get(), PatternEncoderScreen::new);
            screen(helper, ModMenuTypes.BUFFER.get(), BufferScreen::new);
            screen(helper, ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
            screen(helper, ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
            screen(helper, ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
            screen(helper, ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
            screen(helper, ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper -> {
            net.minecraft.client.renderer.entity.EntityRendererProvider<
                    za.co.neroland.nerologistics.entity.DeliveryDroneEntity> drone = DeliveryDroneRenderer::new;
            helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(
                    ModEntities.DELIVERY_DRONE.get()), drone);
            net.minecraft.client.renderer.entity.EntityRendererProvider<
                    za.co.neroland.nerologistics.entity.FreightTrainEntity> train = FreightTrainRenderer::new;
            helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(
                    ModEntities.FREIGHT_TRAIN.get()), train);
        });
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen
                    & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
            net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
            net.minecraft.world.inventory.MenuType<? extends M> type,
            net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?} else if >=1.20.4 {
    /*private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        event.register(ModMenuTypes.FILTER.get(), FilterScreen::new);
        event.register(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        event.register(ModMenuTypes.MACHINE_LINK.get(), MachineLinkScreen::new);
        event.register(ModMenuTypes.PATTERN_ENCODER.get(), PatternEncoderScreen::new);
        event.register(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        event.register(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        event.register(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        event.register(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        event.register(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        event.register(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
    }
    *///?} else {
    /*private static void registerLegacyScreens() {
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.FILTER.get(), FilterScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.MACHINE_LINK.get(), MachineLinkScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.PATTERN_ENCODER.get(), PatternEncoderScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
    }
    *///?}

    //? if <26.4 {
    /*private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DELIVERY_DRONE.get(), DeliveryDroneRenderer::new);
        event.registerEntityRenderer(ModEntities.FREIGHT_TRAIN.get(), FreightTrainRenderer::new);
    }
    *///?}
}
