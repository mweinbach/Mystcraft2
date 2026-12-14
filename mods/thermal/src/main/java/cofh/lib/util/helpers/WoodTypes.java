package cofh.lib.util.helpers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * Modded wood types on vanilla 1.19.2. Vanilla builds sign textures as {@code minecraft:entity/signs/<name>}, which
 * cannot hold a namespace, so the type is registered under {@code <namespace>_<path>} and the client replaces its sign
 * material with {@code <namespace>:entity/signs/<path>}.
 */
public final class WoodTypes {

    private WoodTypes() {

    }

    /**
     * Creates and registers a wood type for an id such as {@code thermal:rubberwood}.
     */
    public static WoodType create(String id) {

        ResourceLocation loc = new ResourceLocation(id);
        WoodType type = new WoodType(loc.getNamespace() + "_" + loc.getPath()) {

        };
        return WoodType.register(type);
    }

    @Environment (EnvType.CLIENT)
    public static void registerClient(WoodType type, ResourceLocation id) {

        Sheets.SIGN_MATERIALS.put(type, new Material(Sheets.SIGN_SHEET, new ResourceLocation(id.getNamespace(), "entity/signs/" + id.getPath())));
    }

}
