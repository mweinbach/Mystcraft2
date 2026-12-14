package cofh.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Server checks for Thermal Integration: the steel and rose gold material sets register with their tags and recipes,
 * the common config file is written, and the mod compatibility recipes load only when their mod is present.
 */
public class ThermalIntegrationGameTests implements FabricGameTest {

    private static boolean hasRecipe(GameTestHelper helper, String id) {

        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation(id)).isPresent();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationMaterialsRegister(GameTestHelper helper) {

        for (String metal : List.of("steel", "rose_gold")) {
            for (String form : List.of("ingot", "nugget", "dust", "gear", "plate", "coin", "block")) {
                ResourceLocation id = new ResourceLocation("thermal", metal + "_" + form);
                assertTrue(Registry.ITEM.containsKey(id), "Missing item " + id);
            }
            Block block = Registry.BLOCK.get(new ResourceLocation("thermal", metal + "_block"));
            assertTrue(block.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS), metal + " block is not a beacon base");
            assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), metal + " block is not pickaxe-mineable");
            Item ingot = Registry.ITEM.get(new ResourceLocation("thermal", metal + "_ingot"));
            TagKey<Item> tag = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("forge", "ingots/" + metal));
            assertTrue(new ItemStack(ingot).is(tag), metal + " ingot is not in " + tag.location());
            TagKey<Item> common = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("c", metal + "_ingots"));
            assertTrue(new ItemStack(ingot).is(common), metal + " ingot is not in " + common.location());
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationRecipesLoad(GameTestHelper helper) {

        for (String recipe : List.of("thermal:storage/steel_block", "thermal:storage/rose_gold_ingot_from_nuggets",
                "thermal:parts/steel_gear", "thermal:parts/rose_gold_gear", "thermal:machines/smelter/smelter_alloy_steel",
                "thermal:machines/smelter/smelter_alloy_rose_gold", "thermal:machines/pulverizer/pulverizer_steel_ingot_to_dust",
                "thermal:smelting/steel_ingot_from_dust_smelting", "thermal:fuels/numismatic_rose_gold_coin")) {
            assertTrue(hasRecipe(helper, recipe), recipe + " did not load");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationCompatRecipesFollowLoadedMods(GameTestHelper helper) {

        // ModSupportConfig sets mod_<id> when the config allows it and the mod is loaded.
        assertTrue(hasRecipe(helper, "thermal:compat/create/bottler_create_blaze_cake") == FabricLoader.getInstance().isModLoaded("create"),
                "Create compatibility recipes do not follow whether Create is loaded");
        assertTrue(hasRecipe(helper, "thermal:compat/mekanism/press_mek_salt_packing") == FabricLoader.getInstance().isModLoaded("mekanism"),
                "Mekanism compatibility recipes do not follow whether Mekanism is loaded");
        assertTrue(hasRecipe(helper, "thermal:compat/redstone_arsenal/smelter_rsa_alloy_flux") == FabricLoader.getInstance().isModLoaded("redstone_arsenal"),
                "Redstone Arsenal compatibility recipes do not follow whether Redstone Arsenal is loaded");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integrationWritesItsCommonConfig(GameTestHelper helper) throws java.io.IOException {

        Path config = FabricLoader.getInstance().getConfigDir().resolve("thermal_integration-common.toml");
        assertTrue(Files.isRegularFile(config), "No " + config.getFileName() + " was written");
        String text = Files.readString(config);
        for (String key : List.of("Steel", "\"Rose Gold\"", "Create", "Mekanism", "\"Redstone Arsenal\"", "\"Farmer's Delight\"")) {
            assertTrue(text.contains(key), config.getFileName() + " has no " + key + " option");
        }
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
