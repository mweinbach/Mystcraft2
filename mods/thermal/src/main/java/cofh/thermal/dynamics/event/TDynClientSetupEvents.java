package cofh.thermal.dynamics.event;

import cofh.thermal.dynamics.client.model.DuctModel;

import cofh.lib.client.model.GeometryLoaders;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.InvalidateRenderStateCallback;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

import static cofh.lib.util.constants.ModIds.ID_THERMAL_DYNAMICS;
import static cofh.thermal.dynamics.client.TDynTextures.*;

@Environment (EnvType.CLIENT)
public class TDynClientSetupEvents {

    private TDynClientSetupEvents() {

    }

    public static void register() {

        GeometryLoaders.addNamespace(ID_THERMAL_DYNAMICS);
        GeometryLoaders.addNamespace("thermal");
        GeometryLoaders.register(new ResourceLocation(ID_THERMAL_DYNAMICS, "duct"), new DuctModel.Loader());
        ClientSpriteRegistryCallback.event(TextureAtlas.LOCATION_BLOCKS).register((atlas, event) -> preStitch(event));
        InvalidateRenderStateCallback.EVENT.register(DuctModel::clearCaches);
    }

    private static void preStitch(ClientSpriteRegistryCallback.Registry event) {

        event.register(ENERGY_LIMITER_ATTACHMENT_ACTIVE_LOC);
        event.register(ENERGY_LIMITER_ATTACHMENT_LOC);

        event.register(FILTER_ATTACHMENT_ACTIVE_LOC);
        event.register(FILTER_ATTACHMENT_LOC);

        event.register(FILTER_ATTACHMENT_TO_EXTERNAL_ACTIVE_LOC);
        event.register(FILTER_ATTACHMENT_TO_EXTERNAL_LOC);

        event.register(FILTER_ATTACHMENT_TO_GRID_ACTIVE_LOC);
        event.register(FILTER_ATTACHMENT_TO_GRID_LOC);

        event.register(SERVO_ATTACHMENT_ACTIVE_LOC);
        event.register(SERVO_ATTACHMENT_LOC);

        event.register(TURBO_SERVO_ATTACHMENT_ACTIVE_LOC);
        event.register(TURBO_SERVO_ATTACHMENT_LOC);
    }

}
