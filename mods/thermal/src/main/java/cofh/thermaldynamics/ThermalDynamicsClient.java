package cofh.thermaldynamics;

import cofh.thermaldynamics.client.gui.TDScreens;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.render.DuctUnbakedModel;
import cofh.thermaldynamics.render.RenderDuctFluids;
import cofh.thermaldynamics.render.RenderTransportHandler;
import cofh.thermaldynamics.render.RenderDuctItems;
import cofh.thermaldynamics.util.TickHandlerClient;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.model.ModelVariantProvider;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Client setup: duct models, render layers, block entity renderers and screens. 1.12's {@code ProxyClient}.
 */
@Environment (EnvType.CLIENT)
public final class ThermalDynamicsClient {

    private ThermalDynamicsClient() {

    }

    public static void setup() {

        Map<ResourceLocation, Duct> ducts = new HashMap<>();
        for (Duct duct : TDDucts.getSortedDucts()) {
            if (duct.block != null) {
                ducts.put(Registry.BLOCK.getKey(duct.block), duct);
                BlockRenderLayerMap.INSTANCE.putBlock(duct.block, RenderType.cutout());
                if (duct.ductType == Duct.Type.FLUID && !duct.opaque) {
                    BlockEntityRendererRegistry.register(duct.tileType, RenderDuctFluids::new);
                } else if (duct.ductType == Duct.Type.ITEM && !duct.opaque) {
                    BlockEntityRendererRegistry.register(duct.tileType, RenderDuctItems::new);
                }
            }
        }
        // Warp Itemducts show a starfield when powered; Omniducts show items and fluid.
        BlockEntityRendererRegistry.register(TDDucts.itemEnder.tileType, cofh.thermaldynamics.render.RenderDuctItemsEnder::new);
        BlockEntityRendererRegistry.register(TDDucts.itemOmni.tileType, cofh.thermaldynamics.render.RenderDuctOmni::new);
        // Every duct block state and item uses the same dynamic model; no blockstate or item model files are needed.
        ModelLoadingRegistry.INSTANCE.registerVariantProvider(manager -> (ModelVariantProvider) (modelId, context) -> {
            if (modelId.getNamespace().equals(ThermalDynamics.MOD_ID) && modelId.getPath().equals("cover") && "inventory".equals(modelId.getVariant())) {
                return new cofh.thermaldynamics.render.CoverItemModel();
            }
            Duct duct = ducts.get(new ResourceLocation(modelId.getNamespace(), modelId.getPath()));
            return duct == null ? null : new DuctUnbakedModel(duct);
        });
        TickHandlerClient.register();
        TDScreens.register();
        RenderTransportHandler.register();
    }


}
