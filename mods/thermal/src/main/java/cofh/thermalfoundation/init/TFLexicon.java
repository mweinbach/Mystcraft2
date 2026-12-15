package cofh.thermalfoundation.init;

import cofh.lib.util.DeferredRegisterCoFH;
import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalfoundation.ThermalFoundationLegacy;
import cofh.thermalfoundation.gui.container.ContainerLexiconStudy;
import cofh.thermalfoundation.gui.container.ContainerLexiconTransmute;
import cofh.thermalfoundation.item.tome.ItemTomeLexicon;
import cofh.thermalfoundation.util.LexiconManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.Registry;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

import static cofh.thermalfoundation.ThermalFoundationLegacy.ITEMS;

/**
 * Thermal Foundation 1.12's Forge Lexicon ({@code thermalfoundation:tome_lexicon}) with its Knowledge and Transmutation
 * screens. The {@code [Lexicon]} options (1.12 {@code Lexicon} and {@code Tome.Lexicon}) are in the Thermal Expansion
 * legacy config file, as this module has no config of its own.
 */
public final class TFLexicon {

    public static final DeferredRegisterCoFH<MenuType<?>> CONTAINERS = DeferredRegisterCoFH.create(Registry.MENU_REGISTRY, ThermalFoundationLegacy.MOD_ID);

    public static final RegistryObject<Item> TOME_LEXICON = ITEMS.register("tome_lexicon", (Supplier<Item>) () -> new ItemTomeLexicon(new Item.Properties().tab(TFLegacyItems.TAB).stacksTo(1)));

    public static final RegistryObject<MenuType<ContainerLexiconStudy>> LEXICON_STUDY_CONTAINER = CONTAINERS.register("lexicon_study", () -> cofh.lib.util.helpers.MenuHelper.create((id, inv, buf) -> new ContainerLexiconStudy(id, inv)));
    public static final RegistryObject<MenuType<ContainerLexiconTransmute>> LEXICON_TRANSMUTE_CONTAINER = CONTAINERS.register("lexicon_transmute", () -> cofh.lib.util.helpers.MenuHelper.create((id, inv, buf) -> new ContainerLexiconTransmute(id, inv)));

    public static boolean enableRecipe = true;

    private TFLexicon() {

    }

    public static void register() {

        TEConfig.addServer(LexiconManager.CONFIG);
        TEConfig.addServer(new cofh.core.config.IBaseConfig() {

            private Supplier<Boolean> recipe;

            @Override
            public void apply(cofh.lib.config.ConfigBuilder builder) {

                builder.push("Tome").push("Lexicon");
                recipe = builder.comment("If TRUE, the recipe for the Forge Lexicon is enabled. Set this to FALSE only if you know what you are doing and/or want to create needless inconvenience.").define("EnableRecipe", true);
                builder.pop(2);
            }

            @Override
            public void refresh() {

                enableRecipe = recipe.get();
            }
        });
        TEConfig.addCondition("LexiconRecipe", () -> enableRecipe);
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> LexiconManager.copyData(oldPlayer, newPlayer));

        ThermalFoundationLegacy.addPart(new ThermalFoundationLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(LEXICON_STUDY_CONTAINER.get(), cofh.thermalfoundation.gui.client.GuiLexiconStudy::new);
                net.minecraft.client.gui.screens.MenuScreens.register(LEXICON_TRANSMUTE_CONTAINER.get(), cofh.thermalfoundation.gui.client.GuiLexiconTransmute::new);
            }
        });
    }

}
