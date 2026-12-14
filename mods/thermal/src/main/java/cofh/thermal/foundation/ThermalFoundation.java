package cofh.thermal.foundation;

import cofh.lib.util.SidedHelper;
import cofh.thermal.foundation.event.TFndCommonSetupEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import cofh.thermal.foundation.data.TFndFeatures;
import cofh.thermal.foundation.init.TFndBlocks;
import cofh.thermal.foundation.init.TFndEntities;
import cofh.thermal.foundation.init.TFndItems;
import cofh.thermal.foundation.util.TFndProxy;
import cofh.thermal.foundation.util.TFndProxyClient;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.world.level.block.state.properties.WoodType;

import static cofh.lib.util.constants.ModIds.ID_THERMAL_FOUNDATION;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.foundation.client.model.geom.ModelLayers.RUBBERWOOD_BOAT_LAYER;
import static cofh.thermal.foundation.client.model.geom.ModelLayers.RUBBERWOOD_CHEST_BOAT_LAYER;
import static cofh.thermal.foundation.init.TFndIDs.ID_POTTED_RUBBERWOOD_SAPLING;
import static cofh.thermal.foundation.init.TFndIDs.ID_RUBBERWOOD_SAPLING;
import static cofh.thermal.lib.common.ThermalFlags.*;

public class ThermalFoundation {

    public static final TFndProxy PROXY = SidedHelper.forSide(() -> TFndProxyClient::new, () -> TFndProxy::new);

    public ThermalFoundation() {

        setFeatureFlags();


        TFndBlocks.register();
        TFndItems.register();

        TFndEntities.register();
    }

    private void setFeatureFlags() {

        setFlag(FLAG_RESOURCE_NITER, true);
        setFlag(FLAG_RESOURCE_SULFUR, true);

        setFlag(FLAG_RESOURCE_TIN, true);
        setFlag(FLAG_RESOURCE_LEAD, true);
        setFlag(FLAG_RESOURCE_SILVER, true);
        setFlag(FLAG_RESOURCE_NICKEL, true);
    }

    public static final WoodType RUBBERWOOD = cofh.lib.util.helpers.WoodTypes.create("thermal:rubberwood");

    // region INITIALIZATION
    public void commonSetup() {


        TFndBlocks.setup();
        TFndFeatures.setup();
        cofh.thermal.foundation.world.TFndBiomeModifications.register();
        TFndCommonSetupEvents.register();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        EntityModelLayerRegistry.registerModelLayer(RUBBERWOOD_BOAT_LAYER, () -> BoatModel.createBodyModel(false));
        EntityModelLayerRegistry.registerModelLayer(RUBBERWOOD_CHEST_BOAT_LAYER, () -> BoatModel.createBodyModel(true));
        PROXY.registerBoatModels();

        registerRenderLayers();
        cofh.lib.util.helpers.WoodTypes.registerClient(RUBBERWOOD, new net.minecraft.resources.ResourceLocation("thermal:rubberwood"));
    }
    // endregion

    // region HELPERS
    private void registerRenderLayers() {

        RenderType cutout = RenderType.cutout();

        BlockRenderLayerMap.INSTANCE.putBlocks(cutout, BLOCKS.get(ID_RUBBERWOOD_SAPLING), BLOCKS.get(ID_POTTED_RUBBERWOOD_SAPLING), BLOCKS.get("rubberwood_door"), BLOCKS.get("rubberwood_trapdoor"));
    }
    // endregion
}
