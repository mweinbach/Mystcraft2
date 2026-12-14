package cofh.thermal.core.compat.emi;

import cofh.thermal.core.compat.emi.device.RockGenEmiRecipe;
import cofh.thermal.core.compat.emi.device.TreeExtractorEmiRecipe;
import cofh.thermal.core.util.recipes.device.RockGenMapping;
import cofh.thermal.core.util.recipes.device.TreeExtractorMapping;
import cofh.thermal.lib.compat.emi.ThermalEmiCategory;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;

import static cofh.lib.util.helpers.StringHelper.getTextComponent;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.core.init.TCoreRecipeTypes.ROCK_GEN_MAPPING;
import static cofh.thermal.core.init.TCoreRecipeTypes.TREE_EXTRACTOR_MAPPING;
import static cofh.thermal.lib.common.ThermalFlags.getFlag;
import static cofh.thermal.lib.common.ThermalIDs.*;

/**
 * EMI counterpart of upstream's {@code TCoreJeiPlugin}: the Arboreal Extractor and Igneous Extruder mappings, and the
 * Composter as a composting workstation.
 */
public class TCoreEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        RecipeManager recipeManager = registry.getRecipeManager();

        ThermalEmiCategory treeExtractor = category(registry, TREE_EXTRACTOR_MAPPING.getId(), BLOCKS.get(ID_DEVICE_TREE_EXTRACTOR));
        ThermalEmiCategory rockGen = category(registry, ROCK_GEN_MAPPING.getId(), BLOCKS.get(ID_DEVICE_ROCK_GEN));

        if (getFlag(ID_DEVICE_TREE_EXTRACTOR).get()) {
            for (TreeExtractorMapping recipe : recipeManager.getAllRecipesFor(TREE_EXTRACTOR_MAPPING.get())) {
                registry.addRecipe(new TreeExtractorEmiRecipe(treeExtractor, recipe));
            }
        }
        if (getFlag(ID_DEVICE_ROCK_GEN).get()) {
            for (RockGenMapping recipe : recipeManager.getAllRecipesFor(ROCK_GEN_MAPPING.get())) {
                registry.addRecipe(new RockGenEmiRecipe(rockGen, recipe));
            }
        }
        registry.addWorkstation(VanillaEmiRecipeCategories.COMPOSTING, EmiStack.of(BLOCKS.get(ID_DEVICE_COMPOSTER)));
    }

    /**
     * Adds a category named and iconed after its machine, with the machine as its workstation (upstream's catalyst).
     */
    public static ThermalEmiCategory category(EmiRegistry registry, ResourceLocation id, Block machine) {

        ThermalEmiCategory category = new ThermalEmiCategory(id, new ItemStack(machine), getTextComponent(machine.getDescriptionId()));
        registry.addCategory(category);
        registry.addWorkstation(category, EmiStack.of(machine));
        return category;
    }

}
