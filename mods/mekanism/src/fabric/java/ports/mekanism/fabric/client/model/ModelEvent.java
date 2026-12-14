/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.model;

import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import ports.mekanism.fabric.client.model.geometry.GeometryLoaderManager;
import ports.mekanism.fabric.client.model.geometry.IGeometryLoader;

/**
 * The model hooks upstream subscribed to as Forge events. {@link BakingCompleted} and {@link RegisterAdditional} are
 * passed to {@code MekanismClientEvents.MODELS_BAKED} and {@code REGISTER_ADDITIONAL_MODELS}; each module registers its
 * geometry loaders with {@link RegisterGeometryLoaders} during client initialization.
 */
public abstract class ModelEvent {

    protected ModelEvent() {
    }

    /**
     * Passed to listeners after all models are baked and before they are handed to the block and item model
     * shapers. The model map may be modified.
     */
    public static class BakingCompleted extends ModelEvent {

        private final ModelManager modelManager;
        private final Map<ResourceLocation, BakedModel> models;
        private final ModelBakery modelBakery;

        public BakingCompleted(ModelManager modelManager, Map<ResourceLocation, BakedModel> models, ModelBakery modelBakery) {
            this.modelManager = modelManager;
            this.models = models;
            this.modelBakery = modelBakery;
        }

        public ModelManager getModelManager() {
            return modelManager;
        }

        public Map<ResourceLocation, BakedModel> getModels() {
            return models;
        }

        public ModelBakery getModelBakery() {
            return modelBakery;
        }
    }

    /**
     * Passed to listeners while the model bakery loads models, to request models that no block state or item
     * references.
     */
    public static class RegisterAdditional extends ModelEvent {

        private final Set<ResourceLocation> models;

        public RegisterAdditional(Set<ResourceLocation> models) {
            this.models = models;
        }

        public void register(ResourceLocation model) {
            models.add(model);
        }
    }

    /**
     * Registers a module's geometry loaders in its namespace, during client initialization.
     */
    public static class RegisterGeometryLoaders extends ModelEvent {

        private final String namespace;

        public RegisterGeometryLoaders(String namespace) {
            this.namespace = namespace;
        }

        public void register(String name, IGeometryLoader<?> loader) {
            GeometryLoaderManager.register(new ResourceLocation(namespace, name), loader);
        }
    }
}
