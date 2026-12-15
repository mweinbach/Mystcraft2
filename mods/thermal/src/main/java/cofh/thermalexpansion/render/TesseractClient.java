package cofh.thermalexpansion.render;

import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.gui.client.ender.GuiTesseract;
import cofh.thermalexpansion.init.TETesseract;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Client registration of the Tesseract: its screen, models, starfield renderer and the 1.7.10 configuration icons
 * ({@code Icon_SendOnly}, {@code Icon_RecvOnly}, {@code Icon_SendRecv}, {@code Icon_Blocked},
 * {@code Icon_Config_Tesseract}), which the screen panels draw from the block atlas.
 */
@Environment (EnvType.CLIENT)
public final class TesseractClient {

    private static final String ICONS = "thermalexpansion:gui/icons/";
    private static final String[] MODE_ICONS = {"icon_send_only", "icon_recv_only", "icon_send_recv", "icon_blocked"};

    public static TextureAtlasSprite ICON_CONFIG;
    public static final TextureAtlasSprite[] ICON_MODES = new TextureAtlasSprite[4];

    private TesseractClient() {

    }

    @SuppressWarnings ("unchecked")
    public static void register() {

        MenuScreens.register(TETesseract.TESSERACT_CONTAINER.get(), GuiTesseract::new);
        LegacyModels.register(TETesseract.TESSERACT.getId(), TesseractModel.sprites(), TesseractModel.factory(TesseractModel.Kind.BLOCK));
        LegacyModels.register(TETesseract.FRAME_EMPTY.getId(), TesseractModel.sprites(), TesseractModel.factory(TesseractModel.Kind.FRAME_EMPTY));
        LegacyModels.register(TETesseract.FRAME_FULL.getId(), TesseractModel.sprites(), TesseractModel.factory(TesseractModel.Kind.FRAME_FULL));
        BlockEntityRenderers.register((BlockEntityType<TileTesseract>) TETesseract.TESSERACT_TILE.get(), RenderTesseract::new);

        ClientSpriteRegistryCallback.event(TextureAtlas.LOCATION_BLOCKS).register((atlas, registry) -> {
            registry.register(new ResourceLocation(ICONS + "icon_config_tesseract"));
            for (String icon : MODE_ICONS) {
                registry.register(new ResourceLocation(ICONS + icon));
            }
        });
        cofh.lib.client.TextureStitchCallback.registerPost(atlas -> {
            if (atlas.location().equals(TextureAtlas.LOCATION_BLOCKS)) {
                ICON_CONFIG = atlas.getSprite(new ResourceLocation(ICONS + "icon_config_tesseract"));
                for (int i = 0; i < MODE_ICONS.length; i++) {
                    ICON_MODES[i] = atlas.getSprite(new ResourceLocation(ICONS + MODE_ICONS[i]));
                }
            }
        });
    }

}
