package cofh.gametest;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.recipes.ThermalCatalyst;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Thermal Integration's compat recipes against the real mods. Every recipe file under
 * {@code data/thermal/recipes/compat/<mod>} must load when the mod is present (run with {@code -PwithCreate} and
 * {@code -PwithFarmersDelight}) and stay out when it is absent; a loaded recipe may not have an ingredient, fluid
 * ingredient or result that resolves to nothing (an unknown fluid id, an empty tag, a {@code forge:} tag no Fabric mod
 * fills).
 */
public class ThermalIntegrationCompatGameTests implements FabricGameTest {

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationCreateCompatRecipesResolve(GameTestHelper helper) {

        checkCompatFolder(helper, "create", "create");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationFarmersDelightCompatRecipesResolve(GameTestHelper helper) {

        checkCompatFolder(helper, "farmersdelight", "farmersdelight");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationMilkBottleNeedsAMilkFluid(GameTestHelper helper) {

        // forge:milk is filled on Fabric only by a mod that registers a milk fluid (Create's Milk Lib); Forge always
        // had one. Without one, the Farmer's Delight milk bottle recipe would load with an empty fluid ingredient.
        boolean hasMilk = hasMilk();
        boolean loaded = recipes(helper).byKey(new ResourceLocation("thermal", "compat/farmersdelight/bottler_farmersdelight_milk_bottle")).isPresent();
        if (FabricLoader.getInstance().isModLoaded("create")) {
            // Create turns on Milk Lib's milk fluid (c:milk, which the forge:milk bridge holds).
            assertTrue(hasMilk, "Create is loaded but forge:milk is empty");
        }
        assertTrue(loaded == (hasMilk && FabricLoader.getInstance().isModLoaded("farmersdelight")),
                "The milk bottle recipe does not follow whether Farmer's Delight and a milk fluid are present (milk: " + hasMilk + ")");
        helper.succeed();
    }

    // region HELPERS
    /**
     * Recipes that also need a milk fluid in forge:milk (see integrationMilkBottleNeedsAMilkFluid); they may be absent
     * only when no mod registers one.
     */
    private static final Set<String> NEED_MILK = Set.of(
            "thermal:compat/farmersdelight/bottler_farmersdelight_milk_bottle",
            "thermal:compat/create/bottler_create_sweet_roll");

    private static boolean hasMilk() {

        return Registry.FLUID.getTag(TagKey.create(Registry.FLUID_REGISTRY, new ResourceLocation("forge", "milk")))
                .map(tag -> tag.size() > 0).orElse(false);
    }

    private static RecipeManager recipes(GameTestHelper helper) {

        return helper.getLevel().getRecipeManager();
    }

    private static void checkCompatFolder(GameTestHelper helper, String folder, String modId) {

        Map<ResourceLocation, Resource> ids = new TreeMap<>();
        helper.getLevel().getServer().getResourceManager().listResources("recipes/compat/" + folder, path -> path.getPath().endsWith(".json")).forEach((file, resource) -> {
            if (file.getNamespace().equals("thermal")) {
                String path = file.getPath();
                ids.put(new ResourceLocation("thermal", path.substring("recipes/".length(), path.length() - ".json".length())), resource);
            }
        });
        assertTrue(!ids.isEmpty(), "No compat recipe files found for " + folder);

        boolean modLoaded = FabricLoader.getInstance().isModLoaded(modId);
        List<String> problems = new ArrayList<>();
        int loaded = 0;
        for (ResourceLocation id : ids.keySet()) {
            Optional<? extends Recipe<?>> recipe = recipes(helper).byKey(id);
            if (!modLoaded) {
                if (recipe.isPresent()) {
                    problems.add(id + " loaded without " + modId);
                }
                continue;
            }
            if (recipe.isEmpty()) {
                if (!NEED_MILK.contains(id.toString()) || hasMilk()) {
                    problems.add(id + " did not load");
                }
                continue;
            }
            ++loaded;
            checkRecipe(id, recipe.get(), problems);
            checkReferences(id, ids.get(id), problems);
        }
        if (!problems.isEmpty()) {
            throw new GameTestAssertException(problems.size() + " " + folder + " compat recipe problems: " + String.join("; ", problems));
        }
        if (modLoaded) {
            assertTrue(loaded > 0, "No " + folder + " compat recipe loaded");
        }
    }

    private static void checkRecipe(ResourceLocation id, Recipe<?> recipe, List<String> problems) {

        if (recipe instanceof ThermalRecipe thermal) {
            for (Ingredient ingredient : thermal.getInputItems()) {
                checkIngredient(id, ingredient, problems);
            }
            for (FluidIngredient fluid : thermal.getInputFluids()) {
                FluidStack[] stacks = fluid.getFluids();
                if (stacks.length == 0) {
                    problems.add(id + " has a fluid ingredient that matches no fluid (" + fluid.toJson() + ")");
                }
                for (FluidStack stack : stacks) {
                    if (stack.isEmpty()) {
                        problems.add(id + " has an empty fluid in " + fluid.toJson());
                    }
                }
            }
            if (thermal.getOutputItems().isEmpty() && thermal.getOutputFluids().isEmpty()) {
                problems.add(id + " has no result");
            }
            for (ItemStack output : thermal.getOutputItems()) {
                if (output.isEmpty()) {
                    problems.add(id + " has an empty item result");
                }
            }
            for (FluidStack output : thermal.getOutputFluids()) {
                if (output.isEmpty()) {
                    problems.add(id + " has an empty fluid result");
                }
            }
        } else if (recipe instanceof ThermalCatalyst catalyst) {
            checkIngredient(id, catalyst.getIngredient(), problems);
        } else {
            problems.add(id + " is not a Thermal machine recipe or catalyst (" + recipe.getClass().getName() + ")");
        }
    }

    /**
     * Every item, fluid and tag the recipe file names resolves on its own, so an empty alternative inside a compound
     * ingredient (forge:nuggets/zinc beside forge:nuggets/iron) is caught too.
     */
    private static void checkReferences(ResourceLocation id, Resource resource, List<String> problems) {

        JsonObject json;
        try (Reader reader = resource.openAsReader()) {
            json = GsonHelper.parse(reader);
        } catch (IOException e) {
            problems.add(id + " cannot be read: " + e);
            return;
        }
        json.remove("fabric:load_conditions");
        walkReferences(id, json, problems);
    }

    private static void walkReferences(ResourceLocation id, JsonElement element, List<String> problems) {

        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> walkReferences(id, child, problems));
        } else if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                    walkReferences(id, value, problems);
                    continue;
                }
                ResourceLocation ref = new ResourceLocation(value.getAsString());
                boolean resolves = switch (entry.getKey()) {
                    case "item" -> Registry.ITEM.containsKey(ref);
                    case "fluid" -> Registry.FLUID.containsKey(ref);
                    case "tag" -> Registry.ITEM.getTag(TagKey.create(Registry.ITEM_REGISTRY, ref)).map(tag -> tag.size() > 0).orElse(false);
                    case "fluid_tag" -> Registry.FLUID.getTag(TagKey.create(Registry.FLUID_REGISTRY, ref)).map(tag -> tag.size() > 0).orElse(false);
                    default -> true;
                };
                if (!resolves) {
                    problems.add(id + " names " + entry.getKey() + " " + ref + ", which " + (entry.getKey().endsWith("tag") ? "is empty" : "is not registered"));
                }
            }
        }
    }

    private static void checkIngredient(ResourceLocation id, Ingredient ingredient, List<String> problems) {

        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            problems.add(id + " has an ingredient that matches no item (" + ingredient.toJson() + ")");
        }
        for (ItemStack item : items) {
            if (item.isEmpty()) {
                problems.add(id + " has an empty item in " + ingredient.toJson());
            }
        }
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    // endregion
}
