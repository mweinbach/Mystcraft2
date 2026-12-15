package cofh.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Optional integrations (EMI, Patchouli). They are compile-only unless {@code -PwithEmi}/{@code -PwithPatchouli}
 * adds them to the run; the build passes those flags as {@code thermal.viewers} and {@code thermal.patchouli} so the
 * tests can tell "missing" from "not asked for". EMI's screens are client-only, so the categories themselves are
 * checked by {@code runAutotestClient}; here the EMI plugins must be the {@code emi} entrypoints EMI would load.
 * Integration types are touched only from the nested classes, which load only when the mod is present.
 */
public class ThermalCompatGameTests implements FabricGameTest {

    private static final List<String> EMI_PLUGINS = List.of(
            "cofh.core.compat.emi.CoreEmiPlugin",
            "cofh.thermal.core.compat.emi.TCoreEmiPlugin",
            "cofh.thermal.expansion.compat.emi.TExpEmiPlugin",
            "cofh.thermaldynamics.compat.emi.TDEmiPlugin",
            "cofh.thermalexpansion.compat.emi.TELegacyEmiPlugin",
            "cofh.thermalexpansion.compat.emi.TEMachineEmiPlugin",
            "cofh.thermalfoundation.compat.emi.TFEquipmentEmiPlugin",
            "cofh.thermalexpansion.compat.emi.TEDevicesEmiPlugin");

    private static final List<String> PATCHOULI_PROCESSORS = List.of(
            "cofh.thermal.core.compat.patchouli.CatalystProcessor",
            "cofh.thermal.core.compat.patchouli.CraftingProcessor",
            "cofh.thermal.core.compat.patchouli.SmelterProcessor");

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static boolean packaged(String className) {

        return ThermalCompatGameTests.class.getClassLoader().getResource(className.replace('.', '/') + ".class") != null;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void emiPluginsFollowTheInstalledViewer(GameTestHelper helper) {

        Set<String> expected = Set.of(System.getProperty("thermal.viewers", "none").split(","));
        boolean present = FabricLoader.getInstance().isModLoaded("emi");
        assertTrue(present == expected.contains("emi"), present ? "EMI is installed but was not asked for (it must stay compile-only)"
                : "EMI was asked for (-PwithEmi) but is not installed");
        for (String plugin : EMI_PLUGINS) {
            assertTrue(packaged(plugin), plugin + " is not packaged");
        }
        if (present) {
            EmiCheck.run();
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void guidebookFollowsPatchouli(GameTestHelper helper) {

        boolean expected = Boolean.getBoolean("thermal.patchouli");
        boolean present = FabricLoader.getInstance().isModLoaded("patchouli");
        assertTrue(present == expected, present ? "Patchouli is installed but was not asked for" : "Patchouli was asked for (-PwithPatchouli) but is not installed");
        for (String processor : PATCHOULI_PROCESSORS) {
            assertTrue(packaged(processor), processor + " is not packaged");
        }
        Optional<? extends Recipe<?>> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermal", "tools/guidebook"));
        assertTrue(recipe.isPresent() == present, "The guidebook recipe must load exactly when Patchouli is installed");
        if (present) {
            ItemStack book = recipe.get().getResultItem();
            assertTrue(Registry.ITEM.getKey(book.getItem()).equals(new ResourceLocation("patchouli", "guide_book"))
                    && book.hasTag() && "thermal:guidebook".equals(book.getTag().getString("patchouli:book")), "The guidebook recipe makes " + book + " " + book.getTag());
            PatchouliCheck.run(helper.getLevel().getRecipeManager());
        }
        helper.succeed();
    }

    /**
     * Loaded only with EMI installed.
     */
    private static final class EmiCheck {

        static void run() {

            List<EntrypointContainer<dev.emi.emi.api.EmiPlugin>> containers = FabricLoader.getInstance().getEntrypointContainers("emi", dev.emi.emi.api.EmiPlugin.class);
            Set<String> thermal = containers.stream()
                    .filter(c -> c.getProvider().getMetadata().getId().equals("thermal"))
                    .map(c -> c.getEntrypoint().getClass().getName())
                    .collect(Collectors.toSet());
            assertTrue(thermal.equals(Set.copyOf(EMI_PLUGINS)), "Thermal's EMI entrypoints are " + thermal);
        }

    }

    /**
     * Loaded only with Patchouli installed.
     */
    private static final class PatchouliCheck {

        static void run(net.minecraft.world.item.crafting.RecipeManager manager) {

            // The guidebook's crafting pages work against the loaded recipes (the client hands Patchouli the same
            // RecipeManager): own recipe, Almost Unified-style removals fall back in GuidebookRecipes.
            for (String id : List.of("thermal:storage/tin_block", "thermal:storage/lead_block", "thermal:storage/bronze_block")) {
                cofh.thermal.core.compat.patchouli.CraftingProcessor processor = new cofh.thermal.core.compat.patchouli.CraftingProcessor();
                processor.setup(new ResourceLocation(id), manager);
                vazkii.patchouli.api.IVariable out = processor.process("out");
                assertTrue(out != null && processor.process("title") != null && processor.process("in4") != null, "The Thermalpedia page for " + id + " is blank");
                ItemStack made = out.as(ItemStack.class);
                assertTrue(Registry.ITEM.getKey(made.getItem()).getPath().equals(id.substring(id.lastIndexOf('/') + 1)), id + " shows " + made);
            }
            ItemStack book = vazkii.patchouli.api.PatchouliAPI.get().getBookStack(new ResourceLocation("thermal", "guidebook"));
            if (book.isEmpty()) {
                // Patchouli 1.19.2-77 cuts a book's path at the first "data/" in its absolute path (BookRegistry#init),
                // so a checkout under a directory such as ".../userdata/..." cannot load any mod's book in development.
                String root = FabricLoader.getInstance().getModContainer("thermal").orElseThrow().getRootPaths().toString();
                assertTrue(!root.contains("data/"), "Patchouli has no thermal:guidebook book. The checkout path contains \"data/\" ("
                        + root + "), which Patchouli 1.19.2-77 mistakes for the data folder; run from a path without it");
                throw new GameTestAssertException("Patchouli has no thermal:guidebook book");
            }
            for (String processor : PATCHOULI_PROCESSORS) {
                try {
                    Class<?> type = Class.forName(processor, false, ThermalCompatGameTests.class.getClassLoader());
                    assertTrue(vazkii.patchouli.api.IComponentProcessor.class.isAssignableFrom(type), processor + " is not a Patchouli component processor");
                } catch (ClassNotFoundException e) {
                    throw new GameTestAssertException(processor + " does not load: " + e);
                }
            }
        }

    }

}
