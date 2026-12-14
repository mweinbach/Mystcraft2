package cofh.lib.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Native Fabric replacement for model geometry loaders: a model JSON (in a namespace registered here) whose
 * "loader" key, or whose parent's, names a registered loader is loaded as a {@link GeometryBlockModel}.
 */
@Environment (EnvType.CLIENT)
public final class GeometryLoaders {

    private static final Logger LOG = LoggerFactory.getLogger("CoFH Models");
    private static final Map<ResourceLocation, IGeometryLoader<?>> LOADERS = new HashMap<>();
    private static final Set<String> NAMESPACES = ConcurrentHashMap.newKeySet();
    private static boolean registered;

    private static final JsonDeserializationContext CONTEXT = new JsonDeserializationContext() {

        @Override
        @SuppressWarnings ("unchecked")
        public <T> T deserialize(JsonElement json, Type typeOfT) {

            return (T) BlockModelGson.GSON.fromJson(json, typeOfT);
        }
    };

    private GeometryLoaders() {

    }

    public static void register(ResourceLocation id, IGeometryLoader<?> loader) {

        LOADERS.put(id, loader);
        init();
    }

    /**
     * Models in this namespace are checked for a "loader" key.
     */
    public static void addNamespace(String namespace) {

        NAMESPACES.add(namespace);
        init();
    }

    private static synchronized void init() {

        if (registered) {
            return;
        }
        registered = true;
        ModelLoadingRegistry.INSTANCE.registerResourceProvider(manager -> {
            Map<ResourceLocation, Optional<JsonObject>> cache = new ConcurrentHashMap<>();
            return (id, context) -> load(manager, cache, id);
        });
    }

    private static GeometryBlockModel load(ResourceManager manager, Map<ResourceLocation, Optional<JsonObject>> cache, ResourceLocation id) {

        if (!NAMESPACES.contains(id.getNamespace())) {
            return null;
        }
        Optional<JsonObject> json = readJson(manager, cache, id);
        if (json.isEmpty() || !usesLoader(manager, cache, json.get(), 0)) {
            return null;
        }
        JsonObject obj = json.get();
        IUnbakedGeometry<?> geometry = null;
        if (obj.has("loader")) {
            ResourceLocation loaderId = new ResourceLocation(GsonHelper.getAsString(obj, "loader"));
            IGeometryLoader<?> loader = LOADERS.get(loaderId);
            if (loader == null) {
                LOG.warn("Model {} names unknown loader {}", id, loaderId);
            } else {
                geometry = loader.read(obj, CONTEXT);
            }
        }
        BlockModel base = BlockModel.fromString(obj.toString());
        GeometryBlockModel model = new GeometryBlockModel(base, geometry, GeometryBlockModel.readVisibility(obj));
        model.name = id.toString();
        return model;
    }

    private static boolean usesLoader(ResourceManager manager, Map<ResourceLocation, Optional<JsonObject>> cache, JsonObject json, int depth) {

        if (json.has("loader")) {
            return LOADERS.containsKey(new ResourceLocation(GsonHelper.getAsString(json, "loader")));
        }
        if (depth > 32 || !json.has("parent")) {
            return false;
        }
        ResourceLocation parent = new ResourceLocation(GsonHelper.getAsString(json, "parent"));
        if (!NAMESPACES.contains(parent.getNamespace())) {
            return false;
        }
        return readJson(manager, cache, parent).map(p -> usesLoader(manager, cache, p, depth + 1)).orElse(false);
    }

    private static Optional<JsonObject> readJson(ResourceManager manager, Map<ResourceLocation, Optional<JsonObject>> cache, ResourceLocation id) {

        return cache.computeIfAbsent(id, key -> {
            ResourceLocation file = new ResourceLocation(key.getNamespace(), "models/" + key.getPath() + ".json");
            Optional<Resource> resource = manager.getResource(file);
            if (resource.isEmpty()) {
                return Optional.empty();
            }
            try (Reader reader = resource.get().openAsReader()) {
                return Optional.of(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception e) {
                LOG.error("Could not read model {}", file, e);
                return Optional.empty();
            }
        });
    }

    /**
     * Holds vanilla's model Gson so geometry loaders can deserialize vanilla model parts (elements, faces).
     */
    private static final class BlockModelGson {

        static final com.google.gson.Gson GSON = BlockModel.GSON;
    }

}
