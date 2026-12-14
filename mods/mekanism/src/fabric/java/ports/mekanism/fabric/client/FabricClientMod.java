/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import java.util.HashSet;
import java.util.Set;
import mekanism.client.ClientRegistration;
import mekanism.client.network.ClientNetworking;
import mekanism.common.Mekanism;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.minecraft.resources.ResourceLocation;
import ports.mekanism.fabric.FabricLifecycle;
import ports.mekanism.fabric.client.model.ModelEvent;
import ports.mekanism.fabric.client.model.CompositeModel;
import ports.mekanism.fabric.client.model.DynamicFluidContainerModel;
import ports.mekanism.fabric.client.model.ElementsModel;
import ports.mekanism.fabric.client.model.SeparateTransformsModel;
import ports.mekanism.fabric.client.model.obj.ObjLoader;

/**
 * The Fabric client entrypoint: registers Mekanism's client hooks with Fabric API, then client setup.
 */
public final class FabricClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricClientNetworking.install();
        ClientNetworking.register();
        FabricArmorRendering.register();

        ClientRegistration.registerClientHooks();
        registerForgeGeometryLoaders();
        ModelLoadingRegistry.INSTANCE.registerModelProvider((manager, out) -> {
            Set<ResourceLocation> models = new HashSet<>();
            MekanismClientEvents.REGISTER_ADDITIONAL_MODELS.invoker().registerModels(new ModelEvent.RegisterAdditional(models));
            models.forEach(out);
        });
        FabricFluidRendering.register();
    }

    /**
     * Client entrypoints run before the window exists, while Forge fires client setup once a GL context is current.
     * Called just before the initial resource reload; client setup also adds the client reload listeners.
     */
    public static void beforeInitialResourceReload() {
        FabricLifecycle.startClient();
    }

    /**
     * The loaders upstream's model JSON names in the {@code forge} namespace ({@code forge:obj}, {@code forge:composite},
     * ...), which Forge itself registered. The OBJ loader's caches are cleared on each resource reload.
     */
    private static void registerForgeGeometryLoaders() {
        ModelEvent.RegisterGeometryLoaders forge = new ModelEvent.RegisterGeometryLoaders("forge");
        forge.register("elements", ElementsModel.Loader.INSTANCE);
        forge.register("obj", ObjLoader.INSTANCE);
        forge.register("fluid_container", DynamicFluidContainerModel.Loader.INSTANCE);
        forge.register("composite", CompositeModel.Loader.INSTANCE);
        forge.register("separate_transforms", SeparateTransformsModel.Loader.INSTANCE);
        ClientReloadListeners.register(Mekanism.MODID, ObjLoader.INSTANCE);
    }
}
