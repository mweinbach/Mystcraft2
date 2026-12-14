package cofh.thermal.core.event;

import cofh.core.client.model.SimpleModel;
import cofh.thermal.core.client.renderer.model.*;

import cofh.lib.client.model.GeometryLoaders;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

@Environment (EnvType.CLIENT)
public class TCoreClientSetupEvents {

    private TCoreClientSetupEvents() {

    }

    public static void register() {

        GeometryLoaders.addNamespace(ID_THERMAL);
        registerModels();
    }

    private static void registerModels() {

        register("underlay", new SimpleModel.Loader(UnderlayBakedModel::new));
        register("dynamo", new SimpleModel.Loader(DynamoBakedModel::new));
        register("reconfigurable", new SimpleModel.Loader(ReconfigurableBakedModel::new));
        register("energy_cell", new SimpleModel.Loader(EnergyCellBakedModel::new));
        register("fluid_cell", new SimpleModel.Loader(FluidCellBakedModel::new));
        register("item_cell", new SimpleModel.Loader(ItemCellBakedModel::new));
    }

    private static void register(String name, SimpleModel.Loader loader) {

        GeometryLoaders.register(new ResourceLocation(ID_THERMAL, name), loader);
    }

}
