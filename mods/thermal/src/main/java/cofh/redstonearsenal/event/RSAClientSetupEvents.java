package cofh.redstonearsenal.event;

import cofh.lib.client.model.GeometryLoaders;
import cofh.lib.client.renderer.entity.NothingRenderer;
import cofh.redstonearsenal.client.renderer.*;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.LivingEntity;

import static cofh.lib.util.constants.ModIds.ID_REDSTONE_ARSENAL;
import static cofh.redstonearsenal.RedstoneArsenal.ITEMS;
import static cofh.redstonearsenal.init.RSAEntities.*;
import static cofh.redstonearsenal.init.RSAIDs.ID_FLUX_TRIDENT;

/**
 * Port: upstream's Forge client mod-bus subscribers, on Fabric API's rendering registries.
 */
@Environment (EnvType.CLIENT)
public class RSAClientSetupEvents {

    private RSAClientSetupEvents() {

    }

    public static void register() {

        entityLayerSetup();
        entityRendererSetup();
        overlaySetup();
        registerReloadListeners();

        // Port: the Flux Trident's models use Forge's separate_transforms loader.
        GeometryLoaders.addNamespace(ID_REDSTONE_ARSENAL);
    }

    // Port: EntityRenderersEvent.AddLayers; players, humanoid mobs and armor stands get the Flux Elytra layer.
    public static void entityLayerSetup() {

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer || renderer instanceof HumanoidMobRenderer || renderer instanceof ArmorStandRenderer) {
                helper.register(new FluxElytraLayer<>(castRenderer(renderer), context.getModelSet()));
            }
        });
    }

    // pain
    @SuppressWarnings ("unchecked")
    private static <T extends LivingEntity, M extends EntityModel<T>> RenderLayerParent<T, M> castRenderer(LivingEntityRenderer<?, ?> renderer) {

        return (RenderLayerParent<T, M>) renderer;
    }

    public static void entityRendererSetup() {

        EntityRendererRegistry.register(FLUX_SLASH.get(), FluxSlashRenderer::new);
        EntityRendererRegistry.register(FLUX_ARROW.get(), FluxArrowRenderer::new);
        EntityRendererRegistry.register(FLUX_TRIDENT.get(), ThrownFluxTridentRenderer::new);
        EntityRendererRegistry.register(FLUX_WRENCH.get(), FluxWrenchRenderer::new);
        EntityRendererRegistry.register(SHOCKWAVE_ENTITY.get(), NothingRenderer::new);
        EntityRendererRegistry.register(FISH_HOOK.get(), FluxFishingHookRenderer::new);
    }

    // Port: RegisterGuiOverlaysEvent (above the air bubbles).
    public static void overlaySetup() {

        HudRenderCallback.EVENT.register(FluxShieldingOverlay::render);
    }

    // region RELOAD
    public static void registerReloadListeners() {

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(FluxTridentBEWLR.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(ITEMS.get(ID_FLUX_TRIDENT), FluxTridentBEWLR.INSTANCE);
    }
    // endregion

}
