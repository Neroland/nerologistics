package za.co.neroland.nerologistics.fabric;

import net.fabricmc.api.ClientModInitializer;
//? if <26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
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

/** Fabric client entry point for NeroLogistics — registers screens and entity renderers. */
public final class NeroLogisticsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroLogisticsCommon.LOGGER.info("[NeroLogistics] Fabric client bootstrap");
        // Clientbound receivers for NeroLogistics' own payloads (client-only API).
        FabricNetwork.registerClient();
        //? if >=26.4 {
        // 26.4 keeps menu screens and entity renderers in client registries.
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
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.DELIVERY_DRONE.get()),
                drone);
        net.minecraft.client.renderer.entity.EntityRendererProvider<
                za.co.neroland.nerologistics.entity.FreightTrainEntity> train = FreightTrainRenderer::new;
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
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
        EntityRendererRegistry.register(ModEntities.DELIVERY_DRONE.get(), DeliveryDroneRenderer::new);
        EntityRendererRegistry.register(ModEntities.FREIGHT_TRAIN.get(), FreightTrainRenderer::new);
        EntityRendererRegistry.register(ModEntities.FREIGHT_TRAIN.get(), FreightTrainRenderer::new);
        *///?}
    }

    //? if >=26.4 {
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen
                    & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
            net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> constructor) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?}
}
