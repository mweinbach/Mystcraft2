package cofh.thermal.locomotion;

import cofh.lib.transfer.EntityTransfer;
import cofh.lib.transfer.FabricTransfer;
import cofh.thermal.locomotion.client.gui.EnergyMinecartScreen;
import cofh.thermal.locomotion.client.gui.FluidMinecartScreen;
import cofh.thermal.locomotion.client.renderer.entity.EnergyMinecartRenderer;
import cofh.thermal.locomotion.client.renderer.entity.FluidMinecartRenderer;
import cofh.thermal.locomotion.client.renderer.entity.UnderwaterMinecartRenderer;
import cofh.thermal.locomotion.client.renderer.entity.model.EnergyMinecartModel;
import cofh.thermal.locomotion.client.renderer.entity.model.FluidMinecartModel;
import cofh.thermal.locomotion.client.renderer.entity.model.UnderwaterMinecartModel;
import cofh.thermal.locomotion.entity.EnergyMinecart;
import cofh.thermal.locomotion.entity.FluidMinecart;
import cofh.thermal.locomotion.init.TLocBlocks;
import cofh.thermal.locomotion.init.TLocContainers;
import cofh.thermal.locomotion.init.TLocEntities;
import cofh.thermal.locomotion.init.TLocItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

import static cofh.lib.util.constants.ModIds.ID_THERMAL_LOCOMOTION;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.locomotion.init.TLocContainers.ENERGY_CART_CONTAINER;
import static cofh.thermal.locomotion.init.TLocContainers.FLUID_CART_CONTAINER;
import static cofh.thermal.locomotion.init.TLocEntities.*;
import static cofh.thermal.locomotion.init.TLocIDs.*;

public class ThermalLocomotion {

    public ThermalLocomotion() {

        setFeatureFlags();

        TLocBlocks.register();
        TLocItems.register();

        TLocContainers.register();
        TLocEntities.register();
    }

    private void setFeatureFlags() {

    }

    // region INITIALIZATION
    public void commonSetup() {

        // Port: upstream's energy and fluid carts answered the energy and fluid handler capabilities.
        EntityTransfer.ENERGY.registerForTypes((cart, context) -> FabricTransfer.wrap(((EnergyMinecart) cart).getEnergyStorage()), ENERGY_CART.get());
        EntityTransfer.FLUID.registerForTypes((cart, context) -> FabricTransfer.wrap(((FluidMinecart) cart).getTank()), FLUID_CART.get());
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        entityLayerSetup();
        entityRendererSetup();
        registerGuiFactories();
        registerRenderLayers();
    }

    @Environment (EnvType.CLIENT)
    private void entityLayerSetup() {

        EntityModelLayerRegistry.registerModelLayer(UnderwaterMinecartModel.UNDERWATER_MINECART_LAYER, UnderwaterMinecartModel::createMesh);
        EntityModelLayerRegistry.registerModelLayer(EnergyMinecartModel.ENERGY_MINECART_LAYER, EnergyMinecartModel::createMesh);
        EntityModelLayerRegistry.registerModelLayer(FluidMinecartModel.FLUID_MINECART_LAYER, FluidMinecartModel::createMesh);
    }

    @Environment (EnvType.CLIENT)
    private void entityRendererSetup() {

        EntityRendererRegistry.register(UNDERWATER_CART.get(), UnderwaterMinecartRenderer::new);
        EntityRendererRegistry.register(ENERGY_CART.get(), EnergyMinecartRenderer::new);
        EntityRendererRegistry.register(FLUID_CART.get(), FluidMinecartRenderer::new);
    }
    // endregion

    // region HELPERS
    @Environment (EnvType.CLIENT)
    private void registerGuiFactories() {

        MenuScreens.register(ENERGY_CART_CONTAINER.get(), EnergyMinecartScreen::new);
        MenuScreens.register(FLUID_CART_CONTAINER.get(), FluidMinecartScreen::new);
    }

    @Environment (EnvType.CLIENT)
    private void registerRenderLayers() {

        RenderType cutout = RenderType.cutout();

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_CROSSOVER_RAIL), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PRISMARINE_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PRISMARINE_CROSSOVER_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PRISMARINE_ACTIVATOR_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PRISMARINE_DETECTOR_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PRISMARINE_POWERED_RAIL), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_LUMIUM_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_LUMIUM_CROSSOVER_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_LUMIUM_ACTIVATOR_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_LUMIUM_DETECTOR_RAIL), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_LUMIUM_POWERED_RAIL), cutout);
    }
    // endregion
}
