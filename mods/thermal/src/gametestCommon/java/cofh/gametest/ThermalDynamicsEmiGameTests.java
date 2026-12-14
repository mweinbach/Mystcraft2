package cofh.gametest;

import cofh.thermaldynamics.compat.emi.TDEmiInfo;
import cofh.thermaldynamics.crafting.ShapelessNBTRecipeSerializer;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Thermal Dynamics 1.12 in EMI. Every Thermal Dynamics item must have a recipe EMI can show and an information page
 * whose lang keys exist, and the cover list and subtype keys behind the plugin must work. EMI runs plugins only on
 * clients (its stacks load client classes), so the plugin itself, its category and screens are checked by
 * {@code runDynamicsAutotestClient -PwithEmi}; {@code ThermalCompatGameTests} checks it is an {@code emi} entrypoint.
 */
public class ThermalDynamicsEmiGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static List<Item> tdItems() {

        List<Item> items = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (Registry.ITEM.getKey(item).getNamespace().equals("thermaldynamics")) {
                items.add(item);
            }
        }
        return items;
    }

    static List<ItemStack> outputs(Recipe<?> recipe) {

        if (recipe instanceof ThermalRecipe thermal) {
            return thermal.getOutputItems();
        }
        return List.of(recipe.getResultItem());
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void everyDynamicsItemHasARecipeEmiCanShow(GameTestHelper helper) {

        Set<Item> made = new HashSet<>();
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            for (ItemStack out : outputs(recipe)) {
                made.add(out.getItem());
            }
        }
        List<String> missing = new ArrayList<>();
        for (Item item : tdItems()) {
            // Covers come from the dynamic cover recipe, shown in EMI's Cover Crafting category.
            if (item != TDItems.itemCover && !made.contains(item)) {
                missing.add(Registry.ITEM.getKey(item).toString());
            }
        }
        assertTrue(missing.isEmpty(), "No recipe makes " + missing);
        // Dense and vacuum results keep their DenseType: EMI shows ShapelessRecipe subclasses with getResultItem().
        int nbt = 0;
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            // (Other recipes use the same serializer for NBT results, such as Thermal's guidebook with Patchouli.)
            if (recipe instanceof ShapelessNBTRecipeSerializer.NBTRecipe && recipe.getId().getNamespace().equals("thermaldynamics")) {
                ItemStack out = recipe.getResultItem();
                assertTrue(recipe instanceof net.minecraft.world.item.crafting.ShapelessRecipe && recipe.canCraftInDimensions(3, 3), recipe.getId() + " is not a 3x3 shapeless recipe");
                assertTrue(DuctItem.getPathWeightType(out) != 0, recipe.getId() + " makes " + out + " without a DenseType");
                nbt++;
            }
        }
        assertTrue(nbt >= 2 * 8, "Only " + nbt + " dense/vacuum recipes");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void emiInformationPagesCoverEveryDuctAndAttachment(GameTestHelper helper) {

        // Thermal Dynamics' lang file, plus CoFH Core's for the info.cofh.* keys the tooltips share.
        JsonObject lang = new JsonObject();
        for (String file : new String[]{"/assets/cofh_core/lang/en_us.json", "/assets/thermaldynamics/lang/en_us.json"}) {
            try (InputStream in = ThermalDynamicsEmiGameTests.class.getResourceAsStream(file)) {
                JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> lang.add(e.getKey(), e.getValue()));
            } catch (Exception e) {
                throw new GameTestAssertException("Cannot read " + file + ": " + e);
            }
        }
        Set<Item> covered = new HashSet<>();
        Set<ResourceLocation> ids = new HashSet<>();
        for (TDEmiInfo.Page page : TDEmiInfo.pages()) {
            assertTrue(ids.add(page.id()), "Two information pages are " + page.id());
            assertTrue(!page.stacks().isEmpty() && page.text().size() >= 2 || page.id().getPath().endsWith("cover"), page.id() + " has no stacks or no details");
            for (ItemStack stack : page.stacks()) {
                covered.add(stack.getItem());
            }
            for (Component line : page.text()) {
                checkKeys(line, lang, page.id());
            }
        }
        List<String> missing = new ArrayList<>();
        for (Item item : tdItems()) {
            if (!covered.contains(item)) {
                missing.add(Registry.ITEM.getKey(item).toString());
            }
        }
        assertTrue(missing.isEmpty(), "No information page for " + missing);
        helper.succeed();
    }

    private static void checkKeys(Component line, JsonObject lang, ResourceLocation page) {

        if (line.getContents() instanceof TranslatableContents translatable) {
            String key = translatable.getKey();
            assertTrue(lang.has(key), page + " uses the missing lang key " + key);
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component component) {
                    checkKeys(component, lang, page);
                }
            }
        }
        for (Component sibling : line.getSiblings()) {
            checkKeys(sibling, lang, page);
        }
    }

    /**
     * The data behind the plugin's Cover Crafting category and subtypes (EMI itself cannot run on a dedicated server:
     * its stacks and categories load client classes, so the screens are checked by the dynamics autotest client).
     */
    @GameTest (template = EMPTY_STRUCTURE)
    public void emiCoverListAndSubtypeKeys(GameTestHelper helper) {

        List<net.minecraft.world.level.block.Block> blocks = TDEmiInfo.coverBlocks();
        assertTrue(blocks.size() > 300, "Only " + blocks.size() + " cover blocks");
        assertTrue(blocks.contains(net.minecraft.world.level.block.Blocks.STONE) && blocks.contains(net.minecraft.world.level.block.Blocks.OAK_PLANKS), "Stone or planks cannot be covers");
        assertTrue(!blocks.contains(net.minecraft.world.level.block.Blocks.CHEST) && !blocks.contains(net.minecraft.world.level.block.Blocks.AIR), "A block entity or air can be a cover");
        for (net.minecraft.world.level.block.Block block : blocks) {
            assertTrue(!block.defaultBlockState().is(cofh.thermaldynamics.duct.attachments.cover.CoverHelper.BLACKLIST), Registry.BLOCK.getKey(block) + " is blacklisted but listed");
        }
        ItemStack stone = cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(net.minecraft.world.level.block.Blocks.STONE);
        ItemStack dirt = cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(net.minecraft.world.level.block.Blocks.DIRT);
        assertTrue(TDEmiInfo.coverKey(stone).equals("minecraft:stone") && !TDEmiInfo.coverKey(stone).equals(TDEmiInfo.coverKey(dirt))
                && TDEmiInfo.coverKey(new ItemStack(TDItems.itemCover)).isEmpty(), "Cover subtype keys do not tell covers apart");
        for (Duct duct : TDDucts.getSortedDucts()) {
            if (duct instanceof DuctItem item) {
                Set<Integer> keys = Set.of(TDEmiInfo.denseKey(item.getItemStack()), TDEmiInfo.denseKey(item.getDenseItemStack()), TDEmiInfo.denseKey(item.getVacuumItemStack()));
                assertTrue(keys.size() == 3, duct.name + ": plain, dense and vacuum share a subtype key");
            }
        }
        // The plugin's cover recipes follow the cover recipe option, as the crafting recipe does.
        assertTrue(cofh.thermaldynamics.init.TDConfig.enableCoverRecipes, "Cover recipes are off by default");
        helper.succeed();
    }

}
