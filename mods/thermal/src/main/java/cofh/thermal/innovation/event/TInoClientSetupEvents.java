package cofh.thermal.innovation.event;

import cofh.lib.client.model.GeometryLoaders;
import cofh.thermal.innovation.client.model.FluidReservoirItemModel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

/**
 * Port: Forge's {@code RegisterGeometryLoaders} became {@link GeometryLoaders}. The loader is registered as
 * {@code thermal:reservoir} (upstream: {@code thermal_innovation:reservoir}, the mod id this jar does not use for
 * models).
 */
@Environment (EnvType.CLIENT)
public class TInoClientSetupEvents {

    private TInoClientSetupEvents() {

    }

    public static void register() {

        GeometryLoaders.addNamespace(ID_THERMAL);
        GeometryLoaders.register(new ResourceLocation(ID_THERMAL, "reservoir"), new FluidReservoirItemModel.Loader());
        // Port: the Fluxhook's hook (finished by the port).
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(cofh.thermal.innovation.init.TInoEntities.GRAPPLE_HOOK.get(), cofh.thermal.innovation.client.renderer.GrappleHookRenderer::new);
    }

}
