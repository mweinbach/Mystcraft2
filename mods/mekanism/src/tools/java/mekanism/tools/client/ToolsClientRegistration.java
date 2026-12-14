package mekanism.tools.client;

import mekanism.api.providers.IItemProvider;
import mekanism.client.ClientRegistrationUtil;
import mekanism.tools.client.render.item.RenderMekanismShieldItem;
import mekanism.tools.common.MekanismTools;
import mekanism.tools.common.registries.ToolsItems;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;

public class ToolsClientRegistration {

    private ToolsClientRegistration() {
    }

    /**
     * Client setup, called from the module's {@link mekanism.common.base.IModLifecycle#clientSetup()}.
     */
    public static void init() {
        registerClientReloadListeners();
        addShieldPropertyOverrides(MekanismTools.rl("blocking"),
              (stack, world, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F,
              ToolsItems.BRONZE_SHIELD, ToolsItems.LAPIS_LAZULI_SHIELD, ToolsItems.OSMIUM_SHIELD, ToolsItems.REFINED_GLOWSTONE_SHIELD,
              ToolsItems.REFINED_OBSIDIAN_SHIELD, ToolsItems.STEEL_SHIELD);
    }

    private static void addShieldPropertyOverrides(ResourceLocation override, ItemPropertyFunction propertyGetter, IItemProvider... shields) {
        for (IItemProvider shield : shields) {
            ClientRegistrationUtil.setPropertyOverride(shield, override, propertyGetter);
        }
    }

    /**
     * Port note: upstream received these registrations as Forge mod bus events. On Fabric the module's client entrypoint
     * calls this once, and each registration goes straight to the Fabric API registry.
     */
    public static void registerClientHooks() {
        ClientSpriteRegistryCallback.event(TextureAtlas.LOCATION_BLOCKS).register((atlas, registry) -> onStitch(registry));
    }

    //Port note: called from client setup, just before the first resource reload, where Forge fired its reload listener event
    private static void registerClientReloadListeners() {
        ClientRegistrationUtil.registerClientReloadListeners(MekanismTools.MODID, RenderMekanismShieldItem.RENDERER);
    }

    private static void onStitch(ClientSpriteRegistryCallback.Registry registry) {
        for (ShieldTextures textures : ShieldTextures.values()) {
            registry.register(textures.getBase().texture());
        }
    }
}