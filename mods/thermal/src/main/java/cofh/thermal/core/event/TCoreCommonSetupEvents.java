package cofh.thermal.core.event;

import cofh.thermal.lib.common.ThermalRecipeManagers;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.item.crafting.RecipeManager;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

public class TCoreCommonSetupEvents {

    private TCoreCommonSetupEvents() {

    }

    //    @SubscribeEvent
    //    public static void setupVillagerTrades(final VillagerTradesEvent event) {
    //
    //        if (!ThermalConfig.enableVillagerTrades.get()) {
    //            return;
    //        }
    //    }

    // region RELOAD
    public static void register() {

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ThermalRecipeManagers.instance().setServerRecipeManager(server.getRecipeManager());
            ThermalRecipeManagers.instance().refreshServer();
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            ThermalRecipeManagers.instance().setServerRecipeManager(server.getRecipeManager());
            ThermalRecipeManagers.instance().refreshServer();
        });
        // Recipes reload when tags are updated (Forge: TagsUpdatedEvent)
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (client) {
                ThermalRecipeManagers.instance().refreshClient();
            } else {
                ThermalRecipeManagers.instance().refreshServer();
            }
        });
    }

    /**
     * Called from {@code cofh.thermal.core.mixin.client.ClientPacketListenerMixin} when the server sends recipes
     * (Forge: RecipesUpdatedEvent). Mojang sends recipes and tags in different orders at different times.
     */
    public static void recipesUpdated(RecipeManager recipeManager) {

        ThermalRecipeManagers.instance().setClientRecipeManager(recipeManager);
        ThermalRecipeManagers.instance().refreshClient();
    }
    // endregion
}
