package cofh.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server checks for Tools Complement: every tool and armor piece registers, the recipes (including the flag-gated
 * smithing upgrades) load and craft through the forge: tag bridges, and the area tools mine through the port's
 * {@code IAreaEffectItem} / {@code AreaEffectEvents} replacement for Forge's area-effect capability.
 */
public class ToolsComplementGameTests implements FabricGameTest {

    private static final List<String> VANILLA_METALS = List.of("iron", "gold", "diamond", "netherite");
    private static final List<String> THERMAL_METALS = List.of("copper", "tin", "lead", "silver", "nickel", "bronze", "electrum", "invar", "constantan");

    private static Item item(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.ITEM.containsKey(key), "Missing item " + id);
        return Registry.ITEM.get(key);
    }

    private static List<String> allItems() {

        List<String> ids = new ArrayList<>();
        for (String metal : VANILLA_METALS) {
            for (String tool : List.of("excavator", "hammer", "sickle", "knife")) {
                ids.add("tools_complement:" + metal + "_" + tool);
            }
        }
        for (String metal : THERMAL_METALS) {
            for (String tool : List.of("shovel", "pickaxe", "axe", "hoe", "sword", "excavator", "hammer", "sickle", "knife",
                    "helmet", "chestplate", "leggings", "boots")) {
                ids.add("tools_complement:" + metal + "_" + tool);
            }
        }
        return ids;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void toolsComplementRegistersEveryToolAndArmorPiece(GameTestHelper helper) {

        List<String> ids = allItems();
        assertTrue(ids.size() == 133, "Expected 133 Tools Complement items, listed " + ids.size());
        for (String id : ids) {
            item(id);
        }
        long registered = Registry.ITEM.keySet().stream().filter(key -> key.getNamespace().equals("tools_complement")).count();
        assertTrue(registered == ids.size(), "Tools Complement registers " + registered + " items, expected " + ids.size());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void toolsComplementRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        List<String> missing = new ArrayList<>();
        for (String id : allItems()) {
            String recipe = id.startsWith("tools_complement:netherite_") ? id + "_smithing" : id;
            if (recipes.byKey(new ResourceLocation(recipe)).isEmpty()) {
                missing.add(recipe);
            }
        }
        assertTrue(missing.isEmpty(), "Recipes did not load: " + missing);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void toolsComplementCraftsThroughTagBridges(GameTestHelper helper) {

        // forge:ingots/copper is the port's Fabric bridge over vanilla copper; forge:ingots/tin is Thermal's tin.
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack stick = new ItemStack(Items.STICK);
        assertCrafts(helper, new ItemStack[]{
                ItemStack.EMPTY, copper, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, copper,
                stick, copper, ItemStack.EMPTY}, item("tools_complement:copper_sickle"));

        ItemStack tin = new ItemStack(item("thermal:tin_ingot"));
        assertCrafts(helper, new ItemStack[]{
                tin, tin, tin,
                tin, ItemStack.EMPTY, tin,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY}, item("tools_complement:tin_helmet"));
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void hammerMinesAThreeByThreeArea(GameTestHelper helper) {

        for (int x = 1; x <= 3; ++x) {
            for (int z = 1; z <= 3; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        ServerPlayer player = player(helper, new BlockPos(2, 2, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("tools_complement:iron_hammer")));

        assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 1, 2))), "The hammer could not break stone");
        for (int x = 1; x <= 3; ++x) {
            for (int z = 1; z <= 3; ++z) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, z));
            }
        }
        ItemStack hammer = player.getMainHandItem();
        assertTrue(hammer.getDamageValue() == 9, "The hammer took " + hammer.getDamageValue() + " damage for 9 blocks");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void sickleCutsPlantsAndLeaves(GameTestHelper helper) {

        ItemStack sickle = new ItemStack(item("tools_complement:diamond_sickle"));
        assertTrue(sickle.isCorrectToolForDrops(Blocks.OAK_LEAVES.defaultBlockState()), "A sickle does not harvest leaves");
        assertTrue(sickle.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) > 1.0F, "A sickle cuts leaves at hand speed");
        assertTrue(sickle.getDestroySpeed(Blocks.COBWEB.defaultBlockState()) == 15.0F, "A sickle does not cut cobwebs fast");
        assertTrue(!sickle.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "A sickle harvests stone");

        for (int x = 0; x <= 4; ++x) {
            for (int z = 0; z <= 4; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.GRASS);
            }
        }
        ServerPlayer player = player(helper, new BlockPos(2, 3, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, sickle);
        assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 2, 2))), "The sickle could not cut grass");
        // Radius 2, height 0: the 5x5 layer of grass around the target goes.
        for (int x = 0; x <= 4; ++x) {
            for (int z = 0; z <= 4; ++z) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, z));
            }
        }
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, ItemStack[] grid, Item expected) {

        CraftingContainer container = new CraftingContainer(new AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
        for (int i = 0; i < grid.length; ++i) {
            container.setItem(i, grid[i].copy());
        }
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, container, level);
        assertTrue(recipe.isPresent(), "No recipe crafts " + Registry.ITEM.getKey(expected));
        ItemStack result = recipe.get().assemble(container);
        assertTrue(result.is(expected), "Expected " + Registry.ITEM.getKey(expected) + " but crafted " + result);
    }

    /**
     * A server player standing on {@code feet}, looking straight down, with an unconnected network handler so the
     * game mode's block breaking (and Fabric's block break events) run as for a real player.
     */
    private static ServerPlayer player(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "tcom_test"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 90.0F);
        return player;
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
