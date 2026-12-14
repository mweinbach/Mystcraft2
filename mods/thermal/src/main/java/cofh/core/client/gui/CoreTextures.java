package cofh.core.client.gui;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import cofh.lib.client.TextureStitchCallback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

@Environment (EnvType.CLIENT)
public class CoreTextures {

    private CoreTextures() {

    }

    public static void register() {

        ClientSpriteRegistryCallback.event(TextureAtlas.LOCATION_BLOCKS).register((atlas, registry) -> preStitch(registry));
        TextureStitchCallback.registerPost(atlas -> {
            if (atlas.location().equals(TextureAtlas.LOCATION_BLOCKS)) {
                postStitch(atlas);
            }
        });
    }

    private static void preStitch(ClientSpriteRegistryCallback.Registry event) {

        event.register(new ResourceLocation(ICONS_ + "icon_access_public"));
        event.register(new ResourceLocation(ICONS_ + "icon_access_team"));
        event.register(new ResourceLocation(ICONS_ + "icon_access_friends"));
        event.register(new ResourceLocation(ICONS_ + "icon_access_private"));

        event.register(new ResourceLocation(ICONS_ + "icon_accept"));
        event.register(new ResourceLocation(ICONS_ + "icon_accept_inactive"));
        event.register(new ResourceLocation(ICONS_ + "icon_augment"));
        event.register(new ResourceLocation(ICONS_ + "icon_button"));
        event.register(new ResourceLocation(ICONS_ + "icon_button_highlight"));
        event.register(new ResourceLocation(ICONS_ + "icon_button_inactive"));
        event.register(new ResourceLocation(ICONS_ + "icon_cancel"));
        event.register(new ResourceLocation(ICONS_ + "icon_cancel_inactive"));
        event.register(new ResourceLocation(ICONS_ + "icon_config"));
        event.register(new ResourceLocation(ICONS_ + "icon_enchantment"));
        event.register(new ResourceLocation(ICONS_ + "icon_energy"));
        event.register(new ResourceLocation(ICONS_ + "icon_nope"));
        event.register(new ResourceLocation(ICONS_ + "icon_information"));
        event.register(new ResourceLocation(ICONS_ + "icon_steam"));
        event.register(new ResourceLocation(ICONS_ + "icon_tutorial"));

        event.register(new ResourceLocation(ICONS_ + "icon_input"));
        event.register(new ResourceLocation(ICONS_ + "icon_output"));

        event.register(new ResourceLocation(ICONS_ + "icon_redstone_off"));
        event.register(new ResourceLocation(ICONS_ + "icon_redstone_on"));

        event.register(new ResourceLocation(ICONS_ + "icon_rs_torch_off"));
        event.register(new ResourceLocation(ICONS_ + "icon_rs_torch_on"));

        event.register(new ResourceLocation(ICONS_ + "icon_arrow_down"));
        event.register(new ResourceLocation(ICONS_ + "icon_arrow_down_inactive"));

        event.register(new ResourceLocation(ICONS_ + "icon_arrow_up"));
        event.register(new ResourceLocation(ICONS_ + "icon_arrow_up_inactive"));
    }

    private static void postStitch(TextureAtlas map) {


        ICON_ACCESS_PUBLIC = map.getSprite(new ResourceLocation(ICONS_ + "icon_access_public"));
        ICON_ACCESS_PRIVATE = map.getSprite(new ResourceLocation(ICONS_ + "icon_access_private"));
        ICON_ACCESS_FRIENDS = map.getSprite(new ResourceLocation(ICONS_ + "icon_access_friends"));
        ICON_ACCESS_TEAM = map.getSprite(new ResourceLocation(ICONS_ + "icon_access_team"));

        ICON_ACCEPT = map.getSprite(new ResourceLocation(ICONS_ + "icon_accept"));
        ICON_ACCEPT_INACTIVE = map.getSprite(new ResourceLocation(ICONS_ + "icon_accept_inactive"));
        ICON_AUGMENT = map.getSprite(new ResourceLocation(ICONS_ + "icon_augment"));
        ICON_BUTTON = map.getSprite(new ResourceLocation(ICONS_ + "icon_button"));
        ICON_BUTTON_HIGHLIGHT = map.getSprite(new ResourceLocation(ICONS_ + "icon_button_highlight"));
        ICON_BUTTON_INACTIVE = map.getSprite(new ResourceLocation(ICONS_ + "icon_button_inactive"));
        ICON_CANCEL = map.getSprite(new ResourceLocation(ICONS_ + "icon_cancel"));
        ICON_CANCEL_INACTIVE = map.getSprite(new ResourceLocation(ICONS_ + "icon_cancel_inactive"));
        ICON_CONFIG = map.getSprite(new ResourceLocation(ICONS_ + "icon_config"));
        ICON_ENCHANTMENT = map.getSprite(new ResourceLocation(ICONS_ + "icon_enchantment"));
        ICON_ENERGY = map.getSprite(new ResourceLocation(ICONS_ + "icon_energy"));
        ICON_NOPE = map.getSprite(new ResourceLocation(ICONS_ + "icon_nope"));
        ICON_INFORMATION = map.getSprite(new ResourceLocation(ICONS_ + "icon_information"));
        ICON_STEAM = map.getSprite(new ResourceLocation(ICONS_ + "icon_steam"));
        ICON_TUTORIAL = map.getSprite(new ResourceLocation(ICONS_ + "icon_tutorial"));

        ICON_INPUT = map.getSprite(new ResourceLocation(ICONS_ + "icon_input"));
        ICON_OUTPUT = map.getSprite(new ResourceLocation(ICONS_ + "icon_output"));

        ICON_REDSTONE_OFF = map.getSprite(new ResourceLocation(ICONS_ + "icon_redstone_off"));
        ICON_REDSTONE_ON = map.getSprite(new ResourceLocation(ICONS_ + "icon_redstone_on"));

        ICON_RS_TORCH_OFF = map.getSprite(new ResourceLocation(ICONS_ + "icon_rs_torch_off"));
        ICON_RS_TORCH_ON = map.getSprite(new ResourceLocation(ICONS_ + "icon_rs_torch_on"));

        ICON_ARROW_DOWN = map.getSprite(new ResourceLocation(ICONS_ + "icon_arrow_down"));
        ICON_ARROW_DOWN_INACTIVE = map.getSprite(new ResourceLocation(ICONS_ + "icon_arrow_down_inactive"));

        ICON_ARROW_UP = map.getSprite(new ResourceLocation(ICONS_ + "icon_arrow_up"));
        ICON_ARROW_UP_INACTIVE = map.getSprite(new ResourceLocation(ICONS_ + "icon_arrow_up_inactive"));
    }

    // region ICONS
    private static final String ICONS_ = ID_COFH_CORE + ":gui/icons/";

    public static TextureAtlasSprite ICON_ACCESS_PUBLIC;
    public static TextureAtlasSprite ICON_ACCESS_PRIVATE;
    public static TextureAtlasSprite ICON_ACCESS_FRIENDS;
    public static TextureAtlasSprite ICON_ACCESS_TEAM;

    public static TextureAtlasSprite ICON_ACCEPT;
    public static TextureAtlasSprite ICON_ACCEPT_INACTIVE;
    public static TextureAtlasSprite ICON_AUGMENT;
    public static TextureAtlasSprite ICON_BUTTON;
    public static TextureAtlasSprite ICON_BUTTON_HIGHLIGHT;
    public static TextureAtlasSprite ICON_BUTTON_INACTIVE;
    public static TextureAtlasSprite ICON_CANCEL;
    public static TextureAtlasSprite ICON_CANCEL_INACTIVE;
    public static TextureAtlasSprite ICON_CONFIG;
    public static TextureAtlasSprite ICON_ENCHANTMENT;
    public static TextureAtlasSprite ICON_ENERGY;
    public static TextureAtlasSprite ICON_NOPE;
    public static TextureAtlasSprite ICON_INFORMATION;
    public static TextureAtlasSprite ICON_STEAM;
    public static TextureAtlasSprite ICON_TUTORIAL;

    public static TextureAtlasSprite ICON_INPUT;
    public static TextureAtlasSprite ICON_OUTPUT;

    public static TextureAtlasSprite ICON_REDSTONE_OFF;
    public static TextureAtlasSprite ICON_REDSTONE_ON;

    public static TextureAtlasSprite ICON_RS_TORCH_OFF;
    public static TextureAtlasSprite ICON_RS_TORCH_ON;

    public static TextureAtlasSprite ICON_ARROW_DOWN;
    public static TextureAtlasSprite ICON_ARROW_DOWN_INACTIVE;

    public static TextureAtlasSprite ICON_ARROW_UP;
    public static TextureAtlasSprite ICON_ARROW_UP_INACTIVE;
    // endregion
}
