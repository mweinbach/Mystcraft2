package cofh.lib.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Registers block render layers from {@code assets/cofh_core/render_layers.json}. Upstream sets them with the Forge
 * {@code render_type} model field, which Fabric ignores; {@code mods/thermal/scripts/generate_render_layers.py} builds
 * the table from those fields.
 */
@Environment (EnvType.CLIENT)
public final class RenderLayers {

    private static final Logger LOG = LogManager.getLogger("cofh_core");
    private static final String TABLE = "/assets/cofh_core/render_layers.json";

    private RenderLayers() {

    }

    public static void register() {

        try (InputStream stream = RenderLayers.class.getResourceAsStream(TABLE)) {
            if (stream == null) {
                LOG.error("Missing {}", TABLE);
                return;
            }
            JsonObject table = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, com.google.gson.JsonElement> entry : table.entrySet()) {
                ResourceLocation id = new ResourceLocation(entry.getKey());
                if (!Registry.BLOCK.containsKey(id)) {
                    continue;
                }
                Block block = Registry.BLOCK.get(id);
                BlockRenderLayerMap.INSTANCE.putBlock(block, layer(entry.getValue().getAsString()));
            }
        } catch (Exception e) {
            LOG.error("Could not read {}", TABLE, e);
        }
    }

    private static RenderType layer(String name) {

        return switch (name) {
            case "cutout" -> RenderType.cutout();
            case "cutout_mipped" -> RenderType.cutoutMipped();
            case "translucent" -> RenderType.translucent();
            case "tripwire" -> RenderType.tripwire();
            default -> RenderType.solid();
        };
    }

}
