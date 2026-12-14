/*
 * Mekanism 1.19.2 port - Fabric client hooks.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Adds client resource reload listeners through Fabric API, which needs an id for each. Listeners run after vanilla's,
 * in the order they were added, as with Forge's client reload listener registration.
 */
public final class ClientReloadListeners {

    private static final Map<String, Integer> COUNTS = new HashMap<>();

    private ClientReloadListeners() {
    }

    public static synchronized void register(String modId, PreparableReloadListener listener) {
        int index = COUNTS.merge(modId, 1, Integer::sum) - 1;
        ResourceLocation id = new ResourceLocation(modId, "client_reload_listener_" + index);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new Identified(id, listener));
    }

    private record Identified(ResourceLocation id, PreparableReloadListener listener) implements IdentifiableResourceReloadListener {

        @Override
        public ResourceLocation getFabricId() {
            return id;
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepareProfiler, ProfilerFiller applyProfiler,
              Executor backgroundExecutor, Executor gameExecutor) {
            return listener.reload(barrier, manager, prepareProfiler, applyProfiler, backgroundExecutor, gameExecutor);
        }

        @Override
        public String getName() {
            return listener.getName();
        }
    }
}
