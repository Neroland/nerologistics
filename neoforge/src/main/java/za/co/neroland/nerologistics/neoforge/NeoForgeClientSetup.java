package za.co.neroland.nerologistics.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//? if >=1.20.4 {
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}

import za.co.neroland.nerologistics.client.AutoCrafterScreen;
import za.co.neroland.nerologistics.client.BufferScreen;
import za.co.neroland.nerologistics.client.CellConfigScreen;
import za.co.neroland.nerologistics.client.DeliveryDroneRenderer;
import za.co.neroland.nerologistics.client.DriveBayScreen;
import za.co.neroland.nerologistics.client.DronePortScreen;
import za.co.neroland.nerologistics.client.FilterScreen;
import za.co.neroland.nerologistics.client.LogisticsProcessorScreen;
import za.co.neroland.nerologistics.client.StorageRequestScreen;
import za.co.neroland.nerologistics.client.StorageTerminalScreen;
import za.co.neroland.nerologistics.registry.ModEntities;
import za.co.neroland.nerologistics.registry.ModMenuTypes;

/** NeoForge client-only wiring (screen + entity renderer registration). Loaded only behind Dist.CLIENT. */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        //? if >=1.20.4 {
        modEventBus.addListener(NeoForgeClientSetup::onRegisterScreens);
        //?} else {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(NeoForgeClientSetup::registerLegacyScreens));
        *///?}
        modEventBus.addListener(NeoForgeClientSetup::onRegisterRenderers);
    }

    //? if >=1.20.4 {
    private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        event.register(ModMenuTypes.FILTER.get(), FilterScreen::new);
        event.register(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        event.register(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        event.register(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        event.register(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        event.register(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        event.register(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        event.register(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
    }
    //?} else {
    /*private static void registerLegacyScreens() {
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.STORAGE_REQUEST.get(), StorageRequestScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.FILTER.get(), FilterScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.BUFFER.get(), BufferScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.DRONE_PORT.get(), DronePortScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.DRIVE_BAY.get(), DriveBayScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.CELL_CONFIG.get(), CellConfigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.STORAGE_TERMINAL.get(), StorageTerminalScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.LOGISTICS_PROCESSOR.get(), LogisticsProcessorScreen::new);
    }
    *///?}

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DELIVERY_DRONE.get(), DeliveryDroneRenderer::new);
    }
}
