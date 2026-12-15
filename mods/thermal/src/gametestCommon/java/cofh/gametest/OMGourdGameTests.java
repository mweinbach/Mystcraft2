package cofh.gametest;

import cofh.core.block.CarvedPumpkinBlockCoFH;
import cofh.omgourd.OMGourd;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server checks for Oh My Gourd: the 24 carvings register as carved pumpkins and jack o'lanterns, shears and knives
 * cycle a pumpkin through the carvings through the port's {@code UseBlockCallback} (upstream's Forge
 * {@code RightClickBlock} handler), the jack o'lantern recipes and block loot load, the carvings join
 * {@code forge:pumpkins/carved}, and they still head snow and iron golems ({@code CarvedPumpkinBlockCoFH.updatePredicate}).
 */
public class OMGourdGameTests implements FabricGameTest {

    private static final int CARVINGS = 24;

    private static Block block(String path) {

        ResourceLocation key = new ResourceLocation("omgourd", path);
        assertTrue(Registry.BLOCK.containsKey(key), "Missing block " + key);
        return Registry.BLOCK.get(key);
    }

    private static Item item(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.ITEM.containsKey(key), "Missing item " + key);
        return Registry.ITEM.get(key);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void omgourdRegistersEveryCarving(GameTestHelper helper) {

        for (int i = 1; i <= CARVINGS; ++i) {
            for (String type : List.of("carved_pumpkin_", "jack_o_lantern_")) {
                Block block = block(type + i);
                assertTrue(block instanceof CarvedPumpkinBlockCoFH, block + " is not a CoFH carved pumpkin");
                int light = block.defaultBlockState().getLightEmission();
                assertTrue(light == (type.startsWith("jack") ? 15 : 0), block + " emits light " + light);
                Item item = item("omgourd:" + type + i);
                assertTrue(item.asItem() == block.asItem(), "omgourd:" + type + i + " does not place its block");
                assertTrue(item.getItemCategory() == OMGourd.OMG_GROUP, "omgourd:" + type + i + " is not in the Oh My Gourd tab");
            }
        }
        long blocks = Registry.BLOCK.keySet().stream().filter(key -> key.getNamespace().equals("omgourd")).count();
        long items = Registry.ITEM.keySet().stream().filter(key -> key.getNamespace().equals("omgourd")).count();
        assertTrue(blocks == 2 * CARVINGS && items == 2 * CARVINGS, "omgourd registers " + blocks + " blocks and " + items + " items, expected 48 each");
        // Server side nothing is localizable, so the carvings fall back to the vanilla names like upstream.
        assertTrue(block("carved_pumpkin_5").getDescriptionId().equals("block.minecraft.carved_pumpkin"), "carved_pumpkin_5 name key " + block("carved_pumpkin_5").getDescriptionId());
        assertTrue(block("jack_o_lantern_5").getDescriptionId().equals("block.minecraft.jack_o_lantern"), "jack_o_lantern_5 name key " + block("jack_o_lantern_5").getDescriptionId());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void shearsCycleThroughTheCarvings(GameTestHelper helper) {

        BlockPos pumpkin = new BlockPos(2, 2, 2);
        ServerPlayer player = player(helper, new BlockPos(2, 2, 4));
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);

        helper.setBlock(pumpkin, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.NORTH));
        // Clicking the south face: the carving faces the clicked side.
        for (int i = 1; i <= CARVINGS; ++i) {
            assertTrue(use(helper, player, pumpkin, Direction.SOUTH).consumesAction(), "Shears did not carve step " + i);
            assertCarving(helper, pumpkin, block("carved_pumpkin_" + i), Direction.SOUTH);
        }
        // After the 24th carving the cycle returns to the vanilla face.
        use(helper, player, pumpkin, Direction.SOUTH);
        assertCarving(helper, pumpkin, Blocks.CARVED_PUMPKIN, Direction.SOUTH);

        // Sneaking goes backwards; vanilla goes back to the 24th.
        player.setShiftKeyDown(true);
        use(helper, player, pumpkin, Direction.EAST);
        assertCarving(helper, pumpkin, block("carved_pumpkin_24"), Direction.EAST);
        use(helper, player, pumpkin, Direction.EAST);
        assertCarving(helper, pumpkin, block("carved_pumpkin_23"), Direction.EAST);
        player.setShiftKeyDown(false);

        // Clicking the top face: the carving faces the player (who looks north here).
        player.setYRot(180.0F);
        use(helper, player, pumpkin, Direction.UP);
        assertCarving(helper, pumpkin, block("carved_pumpkin_24"), Direction.SOUTH);

        assertTrue(shears.getDamageValue() == 0, "Carving damaged the shears");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void jackOLanternsCycleWithAKnife(GameTestHelper helper) {

        BlockPos lantern = new BlockPos(2, 2, 2);
        ServerPlayer player = player(helper, new BlockPos(2, 2, 4));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("tools_complement:iron_knife")));

        helper.setBlock(lantern, Blocks.JACK_O_LANTERN);
        use(helper, player, lantern, Direction.SOUTH);
        assertCarving(helper, lantern, block("jack_o_lantern_1"), Direction.SOUTH);
        player.setShiftKeyDown(true);
        use(helper, player, lantern, Direction.SOUTH);
        assertCarving(helper, lantern, Blocks.JACK_O_LANTERN, Direction.SOUTH);
        use(helper, player, lantern, Direction.SOUTH);
        assertCarving(helper, lantern, block("jack_o_lantern_24"), Direction.SOUTH);
        player.setShiftKeyDown(false);
        use(helper, player, lantern, Direction.SOUTH);
        assertCarving(helper, lantern, Blocks.JACK_O_LANTERN, Direction.SOUTH);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void onlyShearsAndKnivesCarve(GameTestHelper helper) {

        BlockPos pumpkin = new BlockPos(2, 2, 2);
        ServerPlayer player = player(helper, new BlockPos(2, 2, 4));
        helper.setBlock(pumpkin, block("carved_pumpkin_3").defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));

        for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.STICK), new ItemStack(Items.IRON_SWORD))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            use(helper, player, pumpkin, Direction.SOUTH);
            assertCarving(helper, pumpkin, block("carved_pumpkin_3"), Direction.SOUTH);
        }
        // Spectators do not interact with blocks (Forge did not fire RightClickBlock for them).
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        use(helper, player, pumpkin, Direction.SOUTH);
        assertCarving(helper, pumpkin, block("carved_pumpkin_3"), Direction.SOUTH);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);

        // A use with shears carves exactly one step; shears in the off hand carve too.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHEARS));
        assertTrue(use(helper, player, pumpkin, Direction.SOUTH).consumesAction(), "Shears did not carve");
        assertCarving(helper, pumpkin, block("carved_pumpkin_4"), Direction.SOUTH);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(pumpkin)), Direction.SOUTH, helper.absolutePos(pumpkin), false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getOffhandItem(), InteractionHand.OFF_HAND, hit);
        assertCarving(helper, pumpkin, block("carved_pumpkin_5"), Direction.SOUTH);

        // A whole pumpkin still carves the vanilla way.
        helper.setBlock(pumpkin, Blocks.PUMPKIN);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        use(helper, player, pumpkin, Direction.SOUTH);
        helper.assertBlockPresent(Blocks.CARVED_PUMPKIN, pumpkin);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void omgourdRecipesAndLootLoad(GameTestHelper helper) {

        ServerLevel level = helper.getLevel();
        var recipes = level.getRecipeManager();
        List<String> missing = new ArrayList<>();
        for (int i = 1; i <= CARVINGS; ++i) {
            if (recipes.byKey(new ResourceLocation("omgourd", "jack_o_lantern_" + i)).isEmpty()) {
                missing.add("jack_o_lantern_" + i);
            }
        }
        assertTrue(missing.isEmpty(), "Recipes did not load: " + missing);
        for (int i : new int[]{1, 12, 24}) {
            assertCrafts(level, new ItemStack[]{
                    ItemStack.EMPTY, new ItemStack(item("omgourd:carved_pumpkin_" + i)), ItemStack.EMPTY,
                    ItemStack.EMPTY, new ItemStack(Items.TORCH), ItemStack.EMPTY,
                    ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY}, item("omgourd:jack_o_lantern_" + i));
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int i = 1; i <= CARVINGS; ++i) {
            for (String type : List.of("carved_pumpkin_", "jack_o_lantern_")) {
                Block block = block(type + i);
                List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), level, pos, null);
                assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1,
                        "omgourd:" + type + i + " drops " + drops);
            }
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void brokenCarvingDropsItself(GameTestHelper helper) {

        BlockPos pumpkin = new BlockPos(2, 1, 2);
        helper.setBlock(pumpkin, block("jack_o_lantern_17"));
        ServerPlayer player = player(helper, new BlockPos(2, 2, 3));
        assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pumpkin)), "Could not break the jack o'lantern");
        helper.assertBlockPresent(Blocks.AIR, pumpkin);
        helper.assertItemEntityPresent(item("omgourd:jack_o_lantern_17"), pumpkin, 2.0D);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void carvingsAreTaggedCarvedPumpkins(GameTestHelper helper) {

        TagKey<Item> items = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("forge", "pumpkins/carved"));
        TagKey<Block> blocks = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation("forge", "pumpkins/carved"));
        assertTrue(new ItemStack(Items.CARVED_PUMPKIN).is(items), "forge:pumpkins/carved lost the vanilla carved pumpkin");
        for (int i = 1; i <= CARVINGS; ++i) {
            assertTrue(new ItemStack(item("omgourd:carved_pumpkin_" + i)).is(items), "carved_pumpkin_" + i + " is not in the item tag");
            assertTrue(block("carved_pumpkin_" + i).defaultBlockState().is(blocks), "carved_pumpkin_" + i + " is not in the block tag");
            // Upstream tags only the carved pumpkins.
            assertTrue(!new ItemStack(item("omgourd:jack_o_lantern_" + i)).is(items), "jack_o_lantern_" + i + " is in the carved pumpkin tag");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void carvingsHeadSnowGolems(GameTestHelper helper) {

        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SNOW_BLOCK);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.SNOW_BLOCK);
        helper.setBlock(new BlockPos(2, 3, 2), block("carved_pumpkin_9"));
        helper.assertEntityPresent(EntityType.SNOW_GOLEM);
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 3, 2));
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void carvingsHeadIronGolems(GameTestHelper helper) {

        helper.setBlock(new BlockPos(3, 1, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(3, 3, 2), block("jack_o_lantern_21"));
        helper.assertEntityPresent(EntityType.IRON_GOLEM);
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 2));
        helper.succeed();
    }

    // region HELPERS
    private static InteractionResult use(GameTestHelper helper, ServerPlayer player, BlockPos relative, Direction face) {

        BlockPos pos = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5D), face, pos, false);
        // ServerPlayerGameMode.useItemOn runs Fabric's UseBlockCallback, where the port hooks the carving.
        return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    private static void assertCarving(GameTestHelper helper, BlockPos relative, Block expected, Direction facing) {

        BlockState state = helper.getBlockState(relative);
        assertTrue(state.is(expected), "Expected " + Registry.BLOCK.getKey(expected) + " but found " + Registry.BLOCK.getKey(state.getBlock()));
        assertTrue(state.getValue(CarvedPumpkinBlock.FACING) == facing, Registry.BLOCK.getKey(expected) + " faces " + state.getValue(CarvedPumpkinBlock.FACING) + ", expected " + facing);
    }

    private static void assertCrafts(ServerLevel level, ItemStack[] grid, Item expected) {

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
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, container, level);
        assertTrue(recipe.isPresent(), "No recipe crafts " + Registry.ITEM.getKey(expected));
        ItemStack result = recipe.get().assemble(container);
        assertTrue(result.is(expected), "Expected " + Registry.ITEM.getKey(expected) + " but crafted " + result);
    }

    /**
     * A survival server player standing on {@code feet} facing north (-Z), with an unconnected network handler so the
     * game mode's interactions run as for a real player.
     */
    private static ServerPlayer player(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "omgourd_test"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        return player;
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    // endregion

}
