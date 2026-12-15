package cofh.gametest;

import cofh.thermalexpansion.block.workbench.BlockWorkbench;
import cofh.thermalexpansion.block.workbench.TileWorkbench;
import cofh.thermalexpansion.gui.container.workbench.ContainerWorkbench;
import cofh.thermalexpansion.init.TE1710Workbenches;
import cofh.thermalexpansion.item.ItemSchematic;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Thermal Expansion 1.7.10 Machinist's Workbenches: crafting from the inventory, ingredient substitution, containers,
 * Schematics, the Creative Workbench, the ghost grid and tier upgrades that keep the contents.
 */
public class ThermalExpansion1710WorkbenchGameTests implements FabricGameTest {

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static TileWorkbench bench(GameTestHelper helper, BlockWorkbench.Type type) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, TE1710Workbenches.WORKBENCHES.get(type).get());
        return (TileWorkbench) helper.getBlockEntity(pos);
    }

    static int count(TileWorkbench bench, net.minecraft.world.item.Item item) {

        return bench.getStorageSlots().stream().filter(s -> s.getItemStack().is(item)).mapToInt(s -> s.getItemStack().getCount()).sum();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tiersHaveTheir1710Sizes(GameTestHelper helper) {

        int[][] sizes = {{18, 3}, {27, 6}, {33, 9}, {36, 12}, {36, 12}};
        for (BlockWorkbench.Type type : BlockWorkbench.Type.values()) {
            TileWorkbench bench = bench(helper, type);
            assertTrue(bench.getStorageSlots().size() == sizes[type.ordinal()][0] && bench.getSchematicSlots().size() == sizes[type.ordinal()][1], type + " has " + bench.getStorageSlots().size() + "/" + bench.getSchematicSlots().size());
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void craftsFromItsOwnInventory(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.BASIC);
        bench.setGrid(0, new ItemStack(Items.OAK_LOG));
        assertTrue(bench.getResult().is(Items.OAK_PLANKS) && bench.getResult().getCount() == 4, "The grid makes " + bench.getResult());
        boolean[] missing = new boolean[9];
        assertTrue(!bench.createItem(false, missing) && missing[0], "Crafted without a log");
        bench.getStorageSlots().get(5).setItemStack(new ItemStack(Items.OAK_LOG, 2));
        assertTrue(bench.createItem(true, null), "Could not craft with a log in the inventory");
        assertTrue(count(bench, Items.OAK_LOG) == 1, "The craft took " + (2 - count(bench, Items.OAK_LOG)) + " logs");
        assertTrue(bench.getCraftingGrid().get(0).is(Items.OAK_LOG), "The ghost grid was used up");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void ingredientsMayBeAnyItemTheRecipeAccepts(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.BASIC);
        bench.setGrid(1, new ItemStack(Items.OAK_PLANKS));
        bench.setGrid(4, new ItemStack(Items.OAK_PLANKS));
        assertTrue(bench.getResult().is(Items.STICK), "The grid makes " + bench.getResult());
        bench.getStorageSlots().get(0).setItemStack(new ItemStack(Items.BIRCH_PLANKS, 2));
        assertTrue(bench.createItem(true, null) && count(bench, Items.BIRCH_PLANKS) == 0, "Birch planks did not stand in for oak planks");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void containersGoBackIntoTheInventory(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.BASIC);
        bench.setGrid(0, new ItemStack(Items.HONEY_BOTTLE));
        bench.getStorageSlots().get(0).setItemStack(new ItemStack(Items.HONEY_BOTTLE));
        assertTrue(bench.createItem(true, null), "Could not make sugar");
        assertTrue(count(bench, Items.GLASS_BOTTLE) == 1 && count(bench, Items.HONEY_BOTTLE) == 0, "The bottle did not come back");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void schematicsStoreAndLoadRecipes(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.HARDENED);
        bench.getSchematicSlots().get(2).setItemStack(new ItemStack(TE1710Workbenches.SCHEMATIC.get()));
        bench.selectSchematic(2);
        bench.setGrid(0, new ItemStack(Items.OAK_PLANKS));
        bench.setGrid(1, new ItemStack(Items.OAK_PLANKS));
        bench.setGrid(3, new ItemStack(Items.OAK_PLANKS));
        bench.setGrid(4, new ItemStack(Items.OAK_PLANKS));
        assertTrue(bench.writeSchematic(), "Could not write the schematic");
        ItemStack schematic = bench.getSelectedSchematic();
        assertTrue(ItemSchematic.isWritten(schematic) && schematic.getHoverName().getString().endsWith("1x Crafting Table"), "The schematic is " + schematic.getHoverName().getString());
        bench.clearGrid();
        assertTrue(bench.getResult().isEmpty(), "The grid did not clear");
        assertTrue(bench.setGridFromSchematic() && bench.getCraftingGrid().get(4).is(Items.OAK_PLANKS) && bench.getResult().is(Items.CRAFTING_TABLE), "The schematic did not load");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeWorkbenchNeedsNoItems(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.CREATIVE);
        bench.setGrid(0, new ItemStack(Items.DIAMOND_BLOCK));
        assertTrue(bench.createItem(true, null) && bench.getResult().is(Items.DIAMOND), "The creative workbench needs items");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void menuGhostGridAndResult(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.BASIC);
        Player player = helper.makeMockPlayer();
        ContainerWorkbench menu = new ContainerWorkbench(0, helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), player.getInventory(), player);
        int grid = menu.slots.size() - 36 - 9;
        menu.setCarried(new ItemStack(Items.OAK_LOG, 16));
        menu.clicked(grid, 0, ClickType.PICKUP, player);
        assertTrue(menu.getCarried().getCount() == 16 && bench.getCraftingGrid().get(0).is(Items.OAK_LOG), "The ghost grid took the held logs");
        menu.setCarried(ItemStack.EMPTY);
        int output = grid - 1;
        assertTrue(menu.slots.get(output).getItem().is(Items.OAK_PLANKS), "The result slot shows " + menu.slots.get(output).getItem());
        assertTrue(!menu.slots.get(output).mayPickup(player), "The result could be taken without logs");
        bench.getStorageSlots().get(0).setItemStack(new ItemStack(Items.OAK_LOG));
        menu.clicked(output, 0, ClickType.PICKUP, player);
        assertTrue(menu.getCarried().is(Items.OAK_PLANKS) && count(bench, Items.OAK_LOG) == 0, "Taking the result did not use the log: " + menu.getCarried());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void upgradesKeepTheContents(GameTestHelper helper) {

        TileWorkbench bench = bench(helper, BlockWorkbench.Type.BASIC);
        bench.getStorageSlots().get(3).setItemStack(new ItemStack(Items.DIAMOND, 7));
        bench.setGrid(0, new ItemStack(Items.OAK_LOG));
        ItemStack basic = bench.createItemStackTag(new ItemStack(TE1710Workbenches.WORKBENCH_ITEMS.get(BlockWorkbench.Type.BASIC).get()));
        CraftingContainer grid = new CraftingContainer(new AbstractContainerMenu(null, 0) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
        net.minecraft.world.item.Item invar = net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("thermal", "invar_ingot"));
        for (int slot : new int[]{1, 3, 5, 7}) {
            grid.setItem(slot, new ItemStack(invar));
        }
        grid.setItem(4, basic);
        ItemStack hardened = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        assertTrue(hardened.is(TE1710Workbenches.WORKBENCH_ITEMS.get(BlockWorkbench.Type.HARDENED).get()), "The upgrade made " + hardened);
        BlockPos pos = new BlockPos(3, 2, 1);
        helper.setBlock(pos, TE1710Workbenches.WORKBENCHES.get(BlockWorkbench.Type.HARDENED).get());
        TileWorkbench placed = (TileWorkbench) helper.getBlockEntity(pos);
        placed.load(hardened.getTagElement("BlockEntityTag"));
        assertTrue(count(placed, Items.DIAMOND) == 7 && placed.getCraftingGrid().get(0).is(Items.OAK_LOG), "The upgraded workbench lost its contents");
        helper.succeed();
    }

    /**
     * 1.7.10's {@code RecipeUpgrade(7, ...)}: a Basic Strongbox's contents move into the new workbench; the recipe does
     * not match for a higher-level Strongbox or for more stacks than the workbench holds.
     */
    @GameTest (template = EMPTY_STRUCTURE)
    public void strongboxRecipeMovesItsContents(GameTestHelper helper) {

        net.minecraft.world.item.Item strongbox = net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("thermalexpansion", "strongbox"));
        java.util.function.BiFunction<Integer, Integer, ItemStack> box = (level, stacks) -> {
            ItemStack stack = new ItemStack(strongbox);
            net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
            for (int i = 0; i < stacks; i++) {
                net.minecraft.nbt.CompoundTag tag = new ItemStack(Items.DIAMOND, 5).save(new net.minecraft.nbt.CompoundTag());
                tag.putShort("Slot", (short) i);
                tag.putInt("Count", 5);
                items.add(tag);
            }
            stack.getOrCreateTagElement("BlockEntityTag").put("Items", items);
            if (level > 0) {
                stack.getOrCreateTag().putByte("Level", level.byteValue());
            }
            return stack;
        };
        java.util.function.Function<ItemStack, ItemStack> craft = input -> {
            CraftingContainer grid = new CraftingContainer(new AbstractContainerMenu(null, 0) {

                @Override
                public ItemStack quickMoveStack(Player player, int index) {

                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player player) {

                    return true;
                }
            }, 3, 3);
            grid.setItem(1, new ItemStack(Items.PAPER));
            grid.setItem(3, new ItemStack(Items.COPPER_INGOT));
            grid.setItem(4, new ItemStack(Items.CRAFTING_TABLE));
            grid.setItem(5, new ItemStack(Items.COPPER_INGOT));
            grid.setItem(7, input);
            return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        };
        ItemStack basic = craft.apply(box.apply(0, 3));
        assertTrue(basic.is(TE1710Workbenches.WORKBENCH_ITEMS.get(BlockWorkbench.Type.BASIC).get()), "A Basic Strongbox made " + basic);
        assertTrue(basic.getTag() != null && !basic.getTag().contains("Level"), "The Strongbox's level was copied: " + basic.getTag());
        TileWorkbench placed = bench(helper, BlockWorkbench.Type.BASIC);
        placed.load(basic.getTagElement("BlockEntityTag"));
        assertTrue(count(placed, Items.DIAMOND) == 15, "The workbench holds " + count(placed, Items.DIAMOND) + " of the Strongbox's 15 diamonds");
        assertTrue(craft.apply(box.apply(1, 3)).isEmpty(), "A Hardened Strongbox made a Basic Workbench");
        assertTrue(craft.apply(box.apply(0, 19)).isEmpty(), "19 stacks do not fit a Basic Workbench, but the recipe matched");
        helper.succeed();
    }

}
