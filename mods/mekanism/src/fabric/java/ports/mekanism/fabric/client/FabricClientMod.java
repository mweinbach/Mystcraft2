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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.minecraft.resources.ResourceLocation;
import ports.mekanism.fabric.FabricGameEvents;
import ports.mekanism.fabric.FabricLifecycle;
import ports.mekanism.lib.client.event.ModelEvent;
import ports.mekanism.lib.client.model.CompositeModel;
import ports.mekanism.lib.client.model.DynamicFluidContainerModel;
import ports.mekanism.lib.client.model.ElementsModel;
import ports.mekanism.lib.client.model.SeparateTransformsModel;
import ports.mekanism.lib.client.model.obj.ObjLoader;
import ports.mekanism.lib.event.TickEvent;
import ports.mekanism.lib.fml.LogicalSide;

/**
 * The Fabric client entrypoint: registers Mekanism's client hooks with Fabric API, then client setup.
 */
public final class FabricClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricClientNetworking.install();
        ClientNetworking.register();
        FabricArmorRendering.register();
        registerGameEvents();

        ClientRegistration.registerClientHooks();
        registerForgeGeometryLoaders();
        FabricLifecycle.forEachMod(container -> container.eventBus().post(new ModelEvent.RegisterGeometryLoaders(container.namespace())));
        ModelLoadingRegistry.INSTANCE.registerModelProvider((manager, out) -> {
            Set<ResourceLocation> models = new HashSet<>();
            FabricLifecycle.postToMods(new ModelEvent.RegisterAdditional(models));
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
     * The loaders Forge itself registers. The OBJ loader's caches are cleared on each resource reload.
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

    private static void registerGameEvents() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> FabricGameEvents.post(new TickEvent.ClientTickEvent(TickEvent.Phase.START)));
        ClientTickEvents.END_CLIENT_TICK.register(client -> FabricGameEvents.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END)));
        ClientTickEvents.START_WORLD_TICK.register(level -> FabricGameEvents.post(new TickEvent.LevelTickEvent(LogicalSide.CLIENT, TickEvent.Phase.START, level, () -> true)));
        ClientTickEvents.END_WORLD_TICK.register(level -> FabricGameEvents.post(new TickEvent.LevelTickEvent(LogicalSide.CLIENT, TickEvent.Phase.END, level, () -> true)));
    }
}
