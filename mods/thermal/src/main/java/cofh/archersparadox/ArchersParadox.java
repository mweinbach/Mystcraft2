package cofh.archersparadox;

import cofh.archersparadox.client.renderer.entity.*;
import cofh.archersparadox.entity.projectile.*;
import cofh.archersparadox.init.APEffects;
import cofh.archersparadox.init.APEntities;
import cofh.archersparadox.init.APItems;
import cofh.core.config.ConfigManager;
import cofh.core.event.CoreClientEvents;
import cofh.lib.util.DeferredRegisterCoFH;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.archersparadox.init.APEntities.*;
import static cofh.archersparadox.init.APIDs.ID_PRISMARINE_ARROW;
import static cofh.lib.util.constants.ModIds.ID_ARCHERS_PARADOX;

/**
 * Archer's Paradox. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader; its server
 * config is loaded from {@code config/archers_paradox-server.toml} by {@code ThermalSuite}.
 */
public class ArchersParadox {

    public static final Logger LOG = LogManager.getLogger(ID_ARCHERS_PARADOX);
    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_ARCHERS_PARADOX);

    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_ARCHERS_PARADOX);

    public static final DeferredRegisterCoFH<MenuType<?>> CONTAINERS = DeferredRegisterCoFH.create(Registry.MENU_REGISTRY, ID_ARCHERS_PARADOX);
    public static final DeferredRegisterCoFH<MobEffect> EFFECTS = DeferredRegisterCoFH.create(Registry.MOB_EFFECT_REGISTRY, ID_ARCHERS_PARADOX);
    public static final DeferredRegisterCoFH<EntityType<?>> ENTITIES = DeferredRegisterCoFH.create(Registry.ENTITY_TYPE_REGISTRY, ID_ARCHERS_PARADOX);

    // Port: Fabric API grows the creative tab array (Forge's index-less constructor). Fabric names the tab
    // "archers_paradox.archers_paradox", so the lang files carry that key beside upstream's "itemGroup.archers_paradox".
    public static final CreativeModeTab AP_GROUP = FabricItemGroupBuilder.create(new ResourceLocation(ID_ARCHERS_PARADOX, ID_ARCHERS_PARADOX))
            .icon(() -> new ItemStack(ITEMS.get(ID_PRISMARINE_ARROW)))
            .build();

    public ArchersParadox() {

        CONFIG_MANAGER
                .addServerConfig(cofh.archersparadox.event.APCommonSetupEvents.CONFIG)
                .addServerConfig(ExplosiveArrow.CONFIG)
                .addServerConfig(QuartzArrow.CONFIG)
                .addServerConfig(DiamondArrow.CONFIG)
                .addServerConfig(LightningArrow.CONFIG)
                .addServerConfig(PrismarineArrow.CONFIG)
                .addServerConfig(SlimeArrow.CONFIG)
                .addServerConfig(ShulkerArrow.CONFIG)
                .addServerConfig(BlazeArrow.CONFIG)
                .addServerConfig(FrostArrow.CONFIG)
                .addServerConfig(VerdantArrow.CONFIG)
                .addServerConfig(SporeArrow.CONFIG);

        APItems.register();

        APEffects.register();
        APEntities.register();
    }

    // region INITIALIZATION
    public void commonSetup() {

        // Port: upstream's commented-out Fletcher trades, finished by the port.
        cofh.archersparadox.event.APCommonSetupEvents.setupVillagerTrades();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        entityRendererSetup();
        CoreClientEvents.addNamespace(ID_ARCHERS_PARADOX);
        // Port: the Quiver (finished by the port).
        net.minecraft.client.gui.screens.MenuScreens.register(cofh.archersparadox.init.APItems.QUIVER_CONTAINER.get(), cofh.archersparadox.client.gui.QuiverScreen::new);
    }

    @Environment (EnvType.CLIENT)
    private void entityRendererSetup() {

        EntityRendererRegistry.register(EXPLOSIVE_ARROW.get(), ExplosiveArrowRenderer::new);
        EntityRendererRegistry.register(QUARTZ_ARROW.get(), QuartzArrowRenderer::new);
        EntityRendererRegistry.register(DIAMOND_ARROW.get(), DiamondArrowRenderer::new);
        EntityRendererRegistry.register(PRISMARINE_ARROW.get(), PrismarineArrowRenderer::new);
        EntityRendererRegistry.register(SLIME_ARROW.get(), SlimeArrowRenderer::new);
        EntityRendererRegistry.register(ENDER_ARROW.get(), EnderArrowRenderer::new);
        EntityRendererRegistry.register(TRAINING_ARROW.get(), TrainingArrowRenderer::new);
        EntityRendererRegistry.register(CHALLENGE_ARROW.get(), ChallengeArrowRenderer::new);
        EntityRendererRegistry.register(PHANTASMAL_ARROW.get(), PhantasmalArrowRenderer::new);
        EntityRendererRegistry.register(SHULKER_ARROW.get(), ShulkerArrowRenderer::new);
        EntityRendererRegistry.register(BLAZE_ARROW.get(), BlazeArrowRenderer::new);
        EntityRendererRegistry.register(FROST_ARROW.get(), FrostArrowRenderer::new);
        EntityRendererRegistry.register(LIGHTNING_ARROW.get(), LightningArrowRenderer::new);
        EntityRendererRegistry.register(VERDANT_ARROW.get(), VerdantArrowRenderer::new);
        EntityRendererRegistry.register(SPORE_ARROW.get(), SporeArrowRenderer::new);
    }
    // endregion
}
