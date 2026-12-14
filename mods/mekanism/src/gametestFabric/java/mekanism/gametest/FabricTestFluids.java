/*
 * Mekanism 1.19.2 port - development-only Fabric GameTest fixtures.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.gametest;

import mekanism.common.fluid.MekanismFlowingFluid;
import mekanism.common.registration.impl.FluidDeferredRegister.FluidTypeRenderProperties;
import mekanism.common.registration.impl.FluidDeferredRegister.MekanismFluidType;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import ports.mekanism.fabric.FabricFluids;

/**
 * A fluid built like Mekanism's, on {@link MekanismFlowingFluid} and {@link MekanismFluidType}, whose type turns off
 * swimming, drowning and pushing. No Mekanism fluid does, so this one shows the Fabric adapter reads the type rather
 * than assuming Forge's defaults. It is registered under this test mod's namespace and never ships.
 */
public final class FabricTestFluids implements ModInitializer {

    public static final MekanismFluidType INERT_TYPE = new MekanismFluidType(MekanismFluidType.Properties.create()
          .descriptionId("block.mekanism_gametest.inert_fluid")
          .canSwim(false)
          .canDrown(false)
          .canPushEntity(false)
          .fallDistanceModifier(0.1F)
          .pathType(BlockPathTypes.WALKABLE), FluidTypeRenderProperties.builder());
    public static MekanismFlowingFluid.Source INERT;
    public static MekanismFlowingFluid.Flowing INERT_FLOWING;
    public static LiquidBlock INERT_BLOCK;

    @Override
    public void onInitialize() {
        MekanismFlowingFluid.Properties properties = new MekanismFlowingFluid.Properties(() -> INERT_TYPE, () -> INERT, () -> INERT_FLOWING)
              .block(() -> INERT_BLOCK);
        INERT = Registry.register(Registry.FLUID, id("inert_fluid"), new MekanismFlowingFluid.Source(properties));
        INERT_FLOWING = Registry.register(Registry.FLUID, id("flowing_inert_fluid"), new MekanismFlowingFluid.Flowing(properties));
        INERT_BLOCK = Registry.register(Registry.BLOCK, id("inert_fluid"),
              new LiquidBlock(INERT, BlockBehaviour.Properties.of(Material.WATER).noCollission().strength(100.0F).noLootTable()));
        FabricFluids.register(INERT);
        // The test mod's only main entrypoint also registers its foreign items.
        FabricTestItems.register();
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("mekanism_gametest", path);
    }
}
