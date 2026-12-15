package cofh.gametest;

import cofh.thermal.core.compat.patchouli.GuidebookRecipes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Almost Unified (Tekxit 4) unifies items through {@code c:} tags named by its patterns: an item must carry the tag of
 * its material and form, and only one such tag, or AU cannot pick its preferred item. The patterns and materials are
 * Tekxit 4's {@code config/almostunified/unify.json}. Also checks the Thermalpedia's fallback for crafting recipes AU's
 * duplicate removal takes away.
 */
public class ThermalUnificationGameTests implements FabricGameTest {

    /**
     * Tekxit 4's {@code unify.json} "tags".
     */
    private static final List<String> AU_PATTERNS = List.of(
            "{m}_nuggets", "{m}_dusts", "{m}_gears", "{m}_gems", "{m}_ingots", "{m}_raw_materials", "{m}_ores", "{m}_plates",
            "{m}_rods", "{m}_blocks", "{m}_wires", "{m}_storage_blocks", "raw_{m}_ores", "raw_{m}_blocks", "raw_{m}_storage_blocks");
    /**
     * Tekxit 4's {@code unify.json} "materials".
     */
    private static final List<String> AU_MATERIALS = List.of(
            "aeternium", "aluminum", "amber", "apatite", "bitumen", "brass", "bronze", "charcoal", "chrome", "cinnabar", "coal",
            "coal_coke", "cobalt", "constantan", "copper", "diamond", "electrum", "elementium", "emerald", "enderium", "fluorite",
            "gold", "graphite", "invar", "iridium", "iron", "lapis", "lead", "lumium", "mithril", "netherite", "nickel", "obsidian",
            "osmium", "peridot", "platinum", "potassium_nitrate", "ruby", "sapphire", "signalum", "silver", "steel", "sulfur", "tin",
            "tungsten", "uranium", "zinc");
    private static final List<String> NAMESPACES = List.of("thermal", "redstone_arsenal", "tools_complement", "archers_paradox",
            "ensorcellation", "thermaldynamics", "cofh_core");

    private static final List<String> ORE_METALS = List.of("tin", "lead", "silver", "nickel");
    private static final List<String> ALLOYS = List.of("bronze", "electrum", "invar", "constantan", "signalum", "lumium", "enderium", "steel", "rose_gold");
    private static final List<String> VANILLA_METALS = List.of("iron", "gold", "copper", "netherite");
    private static final List<String> GEMS = List.of("apatite", "cinnabar", "niter", "sulfur", "ruby", "sapphire");
    private static final List<String> VANILLA_GEMS = List.of("diamond", "emerald", "lapis", "quartz");

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Item item(String id) {

        Item item = Registry.ITEM.get(new ResourceLocation(id));
        assertTrue(item != Items.AIR, id + " is not registered");
        return item;
    }

    private static TagKey<Item> c(String path) {

        return TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("c", path));
    }

    private static Set<String> unifyTags() {

        Set<String> tags = new TreeSet<>();
        for (String material : AU_MATERIALS) {
            for (String pattern : AU_PATTERNS) {
                tags.add(pattern.replace("{m}", material));
            }
        }
        return tags;
    }

    /**
     * Item id -> the c: tag (path) it must carry.
     */
    private static Map<String, List<String>> expectedTags() {

        Map<String, List<String>> expected = new LinkedHashMap<>();
        java.util.function.BiConsumer<String, String> put = (id, tag) -> expected.computeIfAbsent(id, k -> new ArrayList<>()).add(tag);
        for (String metal : ORE_METALS) {
            put.accept("thermal:raw_" + metal, "raw_" + metal + "_ores");
            put.accept("thermal:raw_" + metal + "_block", "raw_" + metal + "_blocks");
            put.accept("thermal:" + metal + "_ore", metal + "_ores");
            put.accept("thermal:deepslate_" + metal + "_ore", metal + "_ores");
        }
        for (String metal : concat(ORE_METALS, ALLOYS)) {
            put.accept("thermal:" + metal + "_ingot", metal + "_ingots");
            put.accept("thermal:" + metal + "_nugget", metal + "_nuggets");
            put.accept("thermal:" + metal + "_block", metal + "_blocks");
        }
        for (String metal : concat(concat(ORE_METALS, ALLOYS), VANILLA_METALS)) {
            put.accept("thermal:" + metal + "_dust", metal + "_dusts");
            put.accept("thermal:" + metal + "_gear", metal + "_gears");
            put.accept("thermal:" + metal + "_plate", metal + "_plates");
        }
        put.accept("thermal:copper_nugget", "copper_nuggets");
        put.accept("thermal:netherite_nugget", "netherite_nuggets");
        for (String gem : GEMS) {
            put.accept("thermal:" + gem, gem + "_gems");
            put.accept("thermal:" + gem + "_dust", gem + "_dusts");
            put.accept("thermal:" + gem + "_block", gem + "_blocks");
            put.accept("thermal:" + gem + "_ore", gem + "_ores");
            put.accept("thermal:deepslate_" + gem + "_ore", gem + "_ores");
        }
        for (String gem : List.of("ruby", "sapphire")) {
            put.accept("thermal:" + gem + "_gear", gem + "_gears");
        }
        for (String gem : VANILLA_GEMS) {
            put.accept("thermal:" + gem + "_dust", gem + "_dusts");
            put.accept("thermal:" + gem + "_gear", gem + "_gears");
        }
        for (String block : List.of("charcoal", "coal_coke", "bitumen")) {
            put.accept("thermal:" + block + "_block", block + "_blocks");
        }
        // Same material, other names (CONVENTION_ALIASES).
        put.accept("thermal:niter_dust", "saltpeter_dusts");
        put.accept("thermal:sawdust", "wood_dusts");
        put.accept("thermal:sawdust", "saw_dusts");
        // Farmer's Delight's crop and seed names.
        put.accept("thermal:tomato", "crops/tomato");
        put.accept("thermal:onion", "crops/onion");
        put.accept("thermal:rice_seeds", "seeds/rice");
        // Redstone Arsenal (ADDON_CONVENTION_TAGS).
        put.accept("redstone_arsenal:flux_ingot", "flux_infused_ingots");
        put.accept("redstone_arsenal:flux_nugget", "flux_infused_nuggets");
        put.accept("redstone_arsenal:flux_dust", "flux_infused_dusts");
        put.accept("redstone_arsenal:flux_gear", "flux_infused_gears");
        put.accept("redstone_arsenal:flux_gem", "flux_infused_gems");
        put.accept("redstone_arsenal:flux_metal_block", "flux_infused_blocks");
        put.accept("redstone_arsenal:obsidian_rod", "obsidian_rods");
        return expected;
    }

    private static List<String> concat(List<String> a, List<String> b) {

        List<String> list = new ArrayList<>(a);
        list.addAll(b);
        return list;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void materialItemsCarryTheirUnifyTags(GameTestHelper helper) {

        Set<String> unify = unifyTags();
        List<String> problems = new ArrayList<>();
        Map<String, List<String>> expected = expectedTags();
        for (Map.Entry<String, List<String>> entry : expected.entrySet()) {
            Item item = item(entry.getKey());
            for (String tag : entry.getValue()) {
                if (!new ItemStack(item).is(c(tag))) {
                    problems.add(entry.getKey() + " lacks #c:" + tag);
                }
            }
            List<String> unifying = entry.getValue().stream().filter(unify::contains).toList();
            Set<String> held = item.builtInRegistryHolder().tags()
                    .filter(tag -> tag.location().getNamespace().equals("c") && unify.contains(tag.location().getPath()))
                    .map(tag -> tag.location().getPath()).collect(Collectors.toCollection(TreeSet::new));
            if (!held.equals(new TreeSet<>(unifying))) {
                problems.add(entry.getKey() + " is in the unify tags " + held + ", expected " + unifying);
            }
        }
        // No item of the jar may sit in two unify tags (AU would warn and leave it).
        for (Item item : Registry.ITEM) {
            ResourceLocation id = Registry.ITEM.getKey(item);
            if (!NAMESPACES.contains(id.getNamespace())) {
                continue;
            }
            List<String> held = item.builtInRegistryHolder().tags()
                    .filter(tag -> tag.location().getNamespace().equals("c") && unify.contains(tag.location().getPath()))
                    .map(tag -> tag.location().getPath()).toList();
            if (held.size() > 1) {
                problems.add(id + " is in more than one unify tag: " + held);
            }
            if (!held.isEmpty() && !expected.containsKey(id.toString())) {
                problems.add(id + " is in the unify tag(s) " + held + " this test does not expect");
            }
        }
        // Storage blocks and ores carry the block tags too.
        for (String metal : ORE_METALS) {
            assertBlockTag(problems, "thermal:" + metal + "_block", metal + "_blocks");
            assertBlockTag(problems, "thermal:deepslate_" + metal + "_ore", metal + "_ores");
            assertBlockTag(problems, "thermal:raw_" + metal + "_block", "raw_" + metal + "_blocks");
        }
        assertBlockTag(problems, "redstone_arsenal:flux_metal_block", "flux_infused_blocks");
        assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    private static void assertBlockTag(List<String> problems, String id, String tag) {

        Block block = Registry.BLOCK.get(new ResourceLocation(id));
        if (!block.builtInRegistryHolder().is(TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation("c", tag)))) {
            problems.add("block " + id + " lacks #c:" + tag);
        }
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void thermalRecipesAcceptOtherModsMaterialNames(GameTestHelper helper) {

        // The forge: tags Thermal's recipes use reach the c: names, aliases included, and Farmer's Delight's crop names.
        Map<String, String> bridges = Map.of("forge:dusts/niter", "#c:saltpeter_dusts", "forge:dusts/wood", "#c:saw_dusts", "forge:ingots/tin", "#c:tin_ingots",
                "forge:crops/tomato", "#c:crops/tomato", "forge:seeds/rice", "#c:seeds/rice");
        RecipeManager manager = helper.getLevel().getRecipeManager();
        assertTrue(manager.byKey(new ResourceLocation("thermal", "storage/tin_block")).isPresent(), "thermal:storage/tin_block is missing");
        for (Map.Entry<String, String> bridge : bridges.entrySet()) {
            TagKey<Item> forge = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation(bridge.getKey()));
            TagKey<Item> c = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation(bridge.getValue().substring(1)));
            for (var holder : Registry.ITEM.getTagOrEmpty(c)) {
                assertTrue(holder.is(forge), "#" + bridge.getKey() + " does not hold " + holder + " of " + bridge.getValue());
            }
            assertTrue(Registry.ITEM.getTag(c).isPresent(), bridge.getValue() + " is not loaded");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void guidebookShowsTheUnifiedRecipe(GameTestHelper helper) {

        RecipeManager manager = helper.getLevel().getRecipeManager();
        ResourceLocation tinBlock = new ResourceLocation("thermal", "storage/tin_block");
        // Present: the page's own recipe.
        Optional<CraftingRecipe> own = GuidebookRecipes.crafting(manager, tinBlock);
        assertTrue(own.isPresent() && own.get().getId().equals(tinBlock), "The page's own recipe is " + own);

        // Almost Unified removed it and another recipe makes the block: that one.
        List<CraftingRecipe> recipes = new ArrayList<>(manager.getAllRecipesFor(RecipeType.CRAFTING));
        recipes.removeIf(recipe -> recipe.getId().equals(tinBlock));
        CraftingRecipe sameItem = shapeless("unified_tin_block", "thermal:tin_block", "thermal:tin_ingot");
        recipes.add(sameItem);
        Function<ResourceLocation, Optional<? extends Recipe<?>>> withoutPage = id -> id.equals(tinBlock) ? Optional.empty() : manager.byKey(id);
        Optional<CraftingRecipe> found = GuidebookRecipes.crafting(tinBlock, withoutPage, recipes);
        assertTrue(found.isPresent() && found.get() == sameItem, "A removed recipe falls back to " + found + ", not the recipe making its item");

        // AU also unified the item away: a recipe making another item of the same c: tag (deepslate tin ore shares
        // #c:tin_ores with tin ore).
        recipes.remove(sameItem);
        CraftingRecipe unified = shapeless("unified_tin_ore", "thermal:deepslate_tin_ore", "thermal:raw_tin");
        recipes.add(unified);
        ResourceLocation tinOre = new ResourceLocation("thermal", "gametest/tin_ore");
        found = GuidebookRecipes.crafting(tinOre, withoutPage, recipes);
        assertTrue(found.isPresent() && found.get() == unified, "A removed recipe falls back to " + found + ", not the unified item's recipe");

        // No recipe makes the item or a same-material item: nothing (the page stays blank, as upstream).
        recipes.remove(unified);
        recipes.add(shapeless("other_ingot", "thermal:lead_ingot", "thermal:tin_ingot"));
        found = GuidebookRecipes.crafting(new ResourceLocation("thermal", "gametest/missing/tin_ingot"),
                id -> Optional.empty(), recipes.stream().filter(recipe -> !recipe.getResultItem().is(item("thermal:tin_ingot"))).toList());
        assertTrue(found.isEmpty(), "A recipe for another material must not stand in: " + found);
        // A recipe of another type at the id is not a crafting page, and no stand-in is looked for.
        ResourceLocation smelting = new ResourceLocation("minecraft", "iron_ingot_from_smelting_iron_ore");
        assertTrue(manager.byKey(smelting).isPresent(), smelting + " is missing");
        assertTrue(GuidebookRecipes.crafting(smelting, manager::byKey, recipes).isEmpty(), "A smelting recipe was taken as a crafting recipe");
        helper.succeed();
    }

    /**
     * Every crafting page of the Thermalpedia (upstream's book data, read by the server like any data) finds a recipe.
     */
    @GameTest (template = EMPTY_STRUCTURE)
    public void everyThermalpediaCraftingPageFindsARecipe(GameTestHelper helper) {

        RecipeManager manager = helper.getLevel().getRecipeManager();
        Set<String> ids = new TreeSet<>();
        var resources = helper.getLevel().getServer().getResourceManager().listResources("patchouli_books",
                id -> id.getNamespace().equals("thermal") && id.getPath().startsWith("patchouli_books/guidebook/en_us/entries/") && id.getPath().endsWith(".json"));
        assertTrue(!resources.isEmpty(), "The Thermalpedia's entries are not in the server's data");
        resources.forEach((file, resource) -> {
            try (var reader = resource.openAsReader()) {
                for (var page : com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("pages")) {
                    var object = page.getAsJsonObject();
                    String type = object.has("type") ? object.get("type").getAsString() : "";
                    if (type.equals("thermal:crafting_page") || type.equals("thermal:double_crafting_page")) {
                        for (String key : List.of("recipe", "A.recipe", "B.recipe")) {
                            if (object.has(key)) {
                                ids.add(object.get(key).getAsString());
                            }
                        }
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                throw new GameTestAssertException(file + " does not read: " + e);
            }
        });
        assertTrue(ids.contains("thermal:storage/tin_block"), "The crafting pages were not found: " + ids);
        List<String> missing = ids.stream().filter(id -> GuidebookRecipes.crafting(manager, new ResourceLocation(id)).isEmpty()).toList();
        assertTrue(missing.isEmpty(), "Thermalpedia crafting pages without a recipe: " + missing);
        helper.succeed();
    }

    private static CraftingRecipe shapeless(String name, String result, String ingredient) {

        return new ShapelessRecipe(new ResourceLocation("thermal_gametest", name), "", new ItemStack(item(result)),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(item(ingredient))));
    }

}
