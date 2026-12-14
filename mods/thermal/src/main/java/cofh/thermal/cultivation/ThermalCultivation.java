package cofh.thermal.cultivation;

import cofh.thermal.cultivation.config.TCulToolConfig;
import cofh.thermal.cultivation.config.ThermalCropConfig;
import cofh.thermal.cultivation.init.TCulBlocks;
import cofh.thermal.cultivation.init.TCulFoods;
import cofh.thermal.cultivation.init.TCulItems;
import cofh.thermal.cultivation.init.TCulTileEntities;
import cofh.thermal.cultivation.event.TCulClientSetupEvents;
import cofh.thermal.cultivation.event.TCulCommonEvents;
import cofh.thermal.cultivation.event.TCulCommonSetupEvents;
import cofh.thermal.cultivation.loot.GrassLootModifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

import static cofh.thermal.core.ThermalCore.*;
import static cofh.thermal.cultivation.init.TCulIDs.*;
import static cofh.thermal.lib.common.ThermalFlags.*;
import static cofh.thermal.lib.common.ThermalIDs.*;

/**
 * Thermal Cultivation. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 */
public class ThermalCultivation {

    public ThermalCultivation() {

        setFeatureFlags();

        CONFIG_MANAGER.addServerConfig(new ThermalCropConfig())
                .addServerConfig(new TCulToolConfig());

        TCulBlocks.register();
        TCulItems.register();

        TCulTileEntities.register();

        GrassLootModifier.setup();
        TCulCommonEvents.register();
        TCulCommonSetupEvents.register();
    }

    private void setFeatureFlags() {

        setFlag(FLAG_RESOURCE_APATITE, true);

        setFlag(FLAG_AREA_AUGMENTS, true);

        setFlag(FLAG_BEEKEEPER_ARMOR, true);

        setFlag(FLAG_PHYTOGRO_EXPLOSIVES, true);

        setFlag(ID_DEVICE_HIVE_EXTRACTOR, true);
        setFlag(ID_DEVICE_TREE_EXTRACTOR, true);
        setFlag(ID_DEVICE_FISHER, true);
        setFlag(ID_DEVICE_COMPOSTER, true);
        setFlag(ID_DEVICE_SOIL_INFUSER, true);
    }

    // region INITIALIZATION
    public void commonSetup() {

        TCulBlocks.setup();
        TCulFoods.setup();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        registerRenderLayers();
        TCulClientSetupEvents.register();
    }
    // endregion

    // region HELPERS
    @Environment (EnvType.CLIENT)
    private void registerRenderLayers() {

        RenderType cutout = RenderType.cutout();

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_AMARANTH), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_BARLEY), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_CORN), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_FLAX), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_ONION), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_RADISH), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_RICE), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_SADIROOT), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_SPINACH), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_BELL_PEPPER), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_EGGPLANT), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_GREEN_BEAN), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_PEANUT), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_STRAWBERRY), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_TOMATO), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_COFFEE), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_TEA), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_GLOWSTONE_MUSHROOM), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_GUNPOWDER_MUSHROOM), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_REDSTONE_MUSHROOM), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_SLIME_MUSHROOM), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_FROST_MELON_STEM), cutout);
        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_FROST_MELON_STEM_ATTACHED), cutout);

        BlockRenderLayerMap.INSTANCE.putBlock(BLOCKS.get(ID_POTION_CAKE), cutout);
    }
    // endregion
}
