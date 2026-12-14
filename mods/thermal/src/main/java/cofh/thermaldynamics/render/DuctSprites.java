package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Sprites of Thermal Dynamics 1.12 on the block atlas (1.12's {@code TDTextures} and the per-duct sprites of
 * {@code Duct#registerIcons}).
 */
@Environment (EnvType.CLIENT)
public final class DuctSprites {

    public static final String MOD = "thermaldynamics";

    public static final ResourceLocation STRUCTURE_BASE = loc("block/duct/generated/structure");
    public static final ResourceLocation STRUCTURE_INVIS = loc("block/duct/generated/structure_trans");
    public static final ResourceLocation SIDE_DUCTS = loc("block/duct/side_ducts");
    public static final ResourceLocation SIGNALLER = loc("block/duct/attachment/signallers/signaller");
    public static final ResourceLocation COVER_SIDE = loc("block/duct/attachment/cover/cover_side");
    public static final ResourceLocation CENTER_LINE = new ResourceLocation("thermal", "block/fluids/steam_still");

    private DuctSprites() {

    }

    public static ResourceLocation loc(String path) {

        return new ResourceLocation(MOD, path);
    }

    public static ResourceLocation servo(int stuffed, int type) {

        return loc("block/duct/attachment/servo/servo_base_" + stuffed + "_" + type);
    }

    public static ResourceLocation retriever(int stuffed, int type) {

        return loc("block/duct/attachment/retriever/retriever_base_" + stuffed + "_" + type);
    }

    public static ResourceLocation filter(int type) {

        return loc("block/duct/attachment/filter/filter_" + type);
    }

    @Nullable
    public static TextureAtlasSprite get(@Nullable ResourceLocation location) {

        if (location == null) {
            return null;
        }
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(location);
    }

    /** Every sprite the ducts and attachments use, stitched onto the block atlas by {@code DuctUnbakedModel}. */
    public static Set<Material> materials() {

        Set<ResourceLocation> locations = new LinkedHashSet<>();
        for (Duct duct : TDDucts.getSortedDucts()) {
            locations.add(duct.getBaseTextureLocation(0));
            if (duct instanceof DuctItem) {
                locations.add(duct.getBaseTextureLocation(DuctItem.PATHWEIGHT_DENSE));
                locations.add(duct.getBaseTextureLocation(DuctItem.PATHWEIGHT_VACUUM));
            }
            locations.add(duct.getConnectionTextureLocation());
            locations.add(duct.getFluidTextureLocation());
            locations.add(duct.getFrameTextureLocation());
            locations.add(duct.getFrameBandTextureLocation());
            locations.add(duct.getFrameFluidTextureLocation());
        }
        locations.add(STRUCTURE_BASE);
        locations.add(STRUCTURE_INVIS);
        locations.add(SIDE_DUCTS);
        locations.add(SIGNALLER);
        locations.add(COVER_SIDE);
        locations.add(CENTER_LINE);
        for (int i = 0; i < 5; i++) {
            locations.add(servo(0, i));
            locations.add(servo(1, i));
            locations.add(retriever(0, i));
            locations.add(retriever(1, i));
            locations.add(filter(i));
        }
        locations.remove(null);

        Set<Material> materials = new LinkedHashSet<>();
        for (ResourceLocation location : locations) {
            materials.add(new Material(TextureAtlas.LOCATION_BLOCKS, location));
        }
        return materials;
    }

}
