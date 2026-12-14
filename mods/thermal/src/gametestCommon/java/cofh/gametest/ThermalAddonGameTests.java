package cofh.gametest;

import cofh.lib.api.item.IEnergyContainerItem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Server checks for the Innovation, Cultivation and Locomotion modules: their content registers, recipes load, and the
 * Fabric replacements for the Forge hooks they relied on (rail hooks, plant soil checks, the grass seed loot modifier,
 * tool harvest checks) behave like upstream.
 */
public class ThermalAddonGameTests implements FabricGameTest {

    private static ResourceLocation id(String path) {

        return new ResourceLocation(path);
    }

    private static Block block(String id) {

        assertTrue(Registry.BLOCK.containsKey(id(id)), "Missing block " + id);
        return Registry.BLOCK.get(id(id));
    }

    private static Item item(String id) {

        assertTrue(Registry.ITEM.containsKey(id(id)), "Missing item " + id);
        return Registry.ITEM.get(id(id));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void addonsRegisterTheirContent(GameTestHelper helper) {

        for (String block : List.of("thermal:crossover_rail", "thermal:prismarine_rail", "thermal:lumium_powered_rail",
                "thermal:prismarine_detector_rail", "thermal:tomato", "thermal:glowstone_mushroom", "thermal:frost_melon",
                "thermal:frost_melon_stem", "thermal:potion_cake", "thermal:cheese_wheel", "thermal:phytosoil",
                "thermal:phytosoil_tilled", "thermal:rice_block")) {
            block(block);
        }
        for (String item : List.of("thermal:flux_drill", "thermal:flux_saw", "thermal:flux_capacitor", "thermal:flux_magnet",
                "thermal:fluid_reservoir", "thermal:potion_quiver", "thermal:watering_can", "thermal:tomato_seeds",
                "thermal:glowstone_mushroom_spores", "thermal:energy_minecart", "thermal:fluid_minecart",
                "thermal:underwater_minecart", "thermal:fire_tnt_minecart")) {
            item(item);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void addonRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("thermal:flux_drill", "thermal:flux_saw", "thermal:fluid_reservoir",
                "thermal:watering_can", "thermal:energy_minecart", "thermal:fluid_minecart", "thermal:crossover_rail",
                "thermal:cheese_wheel", "thermal:fire_tnt_minecart")) {
            assertTrue(recipes.byKey(id(recipe)).isPresent(), recipe + " did not load");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void poweredCoFHRailLaunchesACart(GameTestHelper helper) {

        // Vanilla only boosts carts on Blocks.POWERED_RAIL; AbstractMinecartMixin makes CoFH powered rails count.
        Block rail = block("thermal:lumium_powered_rail");
        helper.setBlock(new BlockPos(0, 2, 1), Blocks.STONE);
        for (int x = 1; x <= 6; ++x) {
            helper.setBlock(new BlockPos(x, 1, 1), Blocks.REDSTONE_BLOCK);
        }
        for (int x = 1; x <= 6; ++x) {
            BlockState state = rail.defaultBlockState().setValue(((BaseRailBlock) rail).getShapeProperty(), RailShape.EAST_WEST);
            helper.setBlock(new BlockPos(x, 2, 1), state);
        }
        Minecart cart = helper.spawn(EntityType.MINECART, new Vec3(1.5, 2.1, 1.5));
        helper.succeedWhen(() -> assertTrue(cart.getX() > helper.absoluteVec(new Vec3(4.5, 0, 0)).x,
                "Cart at rest on a powered CoFH rail beside a solid block did not start moving"));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cropsAndMushroomsFindTheirSoil(GameTestHelper helper) {

        helper.setBlock(new BlockPos(1, 1, 1), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(2, 1, 1), block("thermal:phytosoil_tilled"));
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 1), Blocks.MYCELIUM);
        helper.setBlock(new BlockPos(5, 1, 1), block("thermal:phytosoil"));

        BlockState tomato = block("thermal:tomato").defaultBlockState();
        BlockState mushroom = block("thermal:glowstone_mushroom").defaultBlockState();
        var level = helper.getLevel();
        assertTrue(tomato.canSurvive(level, helper.absolutePos(new BlockPos(1, 2, 1))), "Tomato cannot grow on farmland");
        assertTrue(tomato.canSurvive(level, helper.absolutePos(new BlockPos(2, 2, 1))), "Tomato cannot grow on tilled phytosoil");
        assertTrue(!tomato.canSurvive(level, helper.absolutePos(new BlockPos(3, 2, 1))), "Tomato grows on stone");
        assertTrue(mushroom.canSurvive(level, helper.absolutePos(new BlockPos(4, 2, 1))), "Glimmercap cannot grow on mycelium");
        assertTrue(mushroom.canSurvive(level, helper.absolutePos(new BlockPos(5, 2, 1))), "Glimmercap cannot grow on phytosoil");
        assertTrue(!mushroom.canSurvive(level, helper.absolutePos(new BlockPos(3, 2, 1))), "Glimmercap grows on stone");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void grassDropsThermalSeeds(GameTestHelper helper) {

        var level = helper.getLevel();
        LootTable table = level.getServer().getLootTables().get(id("blocks/grass"));
        Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        int thermal = 0;
        int wheat = 0;
        for (int i = 0; i < 4000; ++i) {
            LootContext context = new LootContext.Builder(level)
                    .withRandom(level.random)
                    .withParameter(LootContextParams.ORIGIN, origin)
                    .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                    .withParameter(LootContextParams.BLOCK_STATE, Blocks.GRASS.defaultBlockState())
                    .create(LootContextParamSets.BLOCK);
            for (ItemStack drop : table.getRandomItems(context)) {
                ResourceLocation key = Registry.ITEM.getKey(drop.getItem());
                if (key.getNamespace().equals("thermal") && key.getPath().endsWith("_seeds")) {
                    ++thermal;
                } else if (drop.getItem() == net.minecraft.world.item.Items.WHEAT_SEEDS) {
                    ++wheat;
                }
            }
        }
        // 1 in 8 grass breaks drops seeds; 300 of 460 weight goes to Thermal seeds, so ~325 expected.
        assertTrue(thermal > 100, "Only " + thermal + " Thermal seeds from 4000 grass breaks");
        assertTrue(wheat > 50, "Only " + wheat + " wheat seeds from 4000 grass breaks");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void chargedDrillHarvestsIronOre(GameTestHelper helper) {

        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        BlockState ore = Blocks.IRON_ORE.defaultBlockState();
        assertTrue(!drill.isCorrectToolForDrops(ore), "An empty Flux Drill harvests iron ore");
        ((IEnergyContainerItem) drill.getItem()).receiveEnergy(drill, Integer.MAX_VALUE, false);
        assertTrue(drill.isCorrectToolForDrops(ore), "A charged Flux Drill cannot harvest iron ore");
        assertTrue(drill.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 1.0F, "A charged Flux Drill mines stone at hand speed");
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
