package cofh.thermal.core.compat.patchouli;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds the crafting recipe a Thermalpedia page shows (Fabric port addition; upstream logged a warning and left the
 * page blank). Pack tools can take a page's recipe away: in Tekxit 4, Almost Unified turns
 * {@code thermal:storage/tin_block} into a recipe for Tech Reborn's tin block and then drops it as a duplicate of Tech
 * Reborn's own recipe. The page then shows the recipe that makes the item now: one that makes the page's item, else one
 * that makes an item sharing a {@code c:} material tag with it (the item Almost Unified unified it to).
 * <p>
 * Loader- and Patchouli-free, so the GameTests can check it without a client.
 */
public final class GuidebookRecipes {

    /**
     * {@code c:} tags of the forms Almost Unified's patterns read: {@code c:tin_blocks}, {@code c:raw_tin_ores}, ...
     */
    private static final Pattern MATERIAL_TAG = Pattern.compile("(?:raw_)?[a-z0-9_]+_(?:ingots|nuggets|dusts|gears|gems|plates|rods|wires|blocks|storage_blocks|ores|raw_materials)");
    private static final Comparator<CraftingRecipe> BY_ID = Comparator.comparing(recipe -> recipe.getId().toString());

    private GuidebookRecipes() {

    }

    public static Optional<CraftingRecipe> crafting(RecipeManager manager, ResourceLocation id) {

        return crafting(id, manager::byKey, manager.getAllRecipesFor(RecipeType.CRAFTING));
    }

    /**
     * @param byKey   the recipe with an id, as {@link RecipeManager#byKey}
     * @param recipes every crafting recipe
     */
    public static Optional<CraftingRecipe> crafting(ResourceLocation id, Function<ResourceLocation, Optional<? extends Recipe<?>>> byKey, Collection<CraftingRecipe> recipes) {

        Optional<? extends Recipe<?>> recipe = byKey.apply(id);
        if (recipe.isPresent()) {
            return recipe.get() instanceof CraftingRecipe crafting ? Optional.of(crafting) : Optional.empty();
        }
        return pageItem(id).flatMap(item -> substitute(item, recipes));
    }

    /**
     * The item a page's recipe made, named by the recipe id's last path segment, as in every Thermalpedia crafting
     * page: {@code thermal:storage/tin_block} made {@code thermal:tin_block}.
     */
    public static Optional<Item> pageItem(ResourceLocation id) {

        String path = id.getPath();
        ResourceLocation itemId = ResourceLocation.tryParse(id.getNamespace() + ":" + path.substring(path.lastIndexOf('/') + 1));
        return itemId == null ? Optional.empty() : Registry.ITEM.getOptional(itemId).filter(item -> item != Items.AIR);
    }

    static Optional<CraftingRecipe> substitute(Item item, Collection<CraftingRecipe> recipes) {

        Optional<CraftingRecipe> same = recipes.stream().filter(recipe -> recipe.getResultItem().is(item)).min(BY_ID);
        if (same.isPresent()) {
            return same;
        }
        Set<TagKey<Item>> tags = materialTags(item);
        if (tags.isEmpty()) {
            return Optional.empty();
        }
        return recipes.stream().filter(recipe -> {
            ItemStack result = recipe.getResultItem();
            return !result.isEmpty() && tags.stream().anyMatch(result::is);
        }).min(BY_ID);
    }

    static Set<TagKey<Item>> materialTags(Item item) {

        return item.builtInRegistryHolder().tags()
                .filter(tag -> tag.location().getNamespace().equals("c") && MATERIAL_TAG.matcher(tag.location().getPath()).matches())
                .collect(Collectors.toSet());
    }

}
