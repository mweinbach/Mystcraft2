package cofh.gametest;

import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.ItemBlockCell;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.init.TECells;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

/**
 * Thermal Expansion / Foundation 1.12 legacy content: Energy Cells, Upgrade and Conversion Kits.
 */
public class ThermalExpansionLegacyGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static Item item(String namespace, String path) {

        Item item = Registry.ITEM.get(new ResourceLocation(namespace, path));
        assertTrue(item != net.minecraft.world.item.Items.AIR, "No item " + namespace + ":" + path);
        return item;
    }

    static ItemStack kit(String path) {

        return new ItemStack(item("thermalfoundation", path));
    }

    static TileCell placeCell(GameTestHelper helper, BlockPos pos) {

        helper.setBlock(pos, TECells.CELL.get());
        return (TileCell) helper.getBlockEntity(pos);
    }

    /** Uses a kit on a block the way a player does (Fabric's UseBlockCallback, where the kits act). */
    static InteractionResult useKit(GameTestHelper helper, BlockPos pos, ItemStack kit) {

        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cellTiersHave112Capacities(GameTestHelper helper) {

        TileCell cell = placeCell(helper, new BlockPos(1, 2, 1));
        int[] scale = {1, 4, 9, 16, 25};
        for (int tier = 0; tier <= 4; tier++) {
            cell.setTier(tier, false);
            assertTrue(cell.getEnergyStorage().getMaxEnergyStored() == 2000000 * scale[tier], "Tier " + tier + " stores " + cell.getEnergyStorage().getMaxEnergyStored());
            assertTrue(cell.getMaxInput() == 1000 * scale[tier] && cell.getMaxOutput() == 1000 * scale[tier], "Tier " + tier + " transfers " + cell.getMaxInput() + "/" + cell.getMaxOutput());
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void kitsUpgradeACellInPlace(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileCell cell = placeCell(helper, pos);
        cell.getEnergyStorage().setEnergyStored(1000000);
        assertTrue(useKit(helper, pos, kit("reinforced_upgrade_kit")) == InteractionResult.PASS && cell.getTier() == 0, "A Reinforced kit upgraded a Basic cell");
        assertTrue(useKit(helper, pos, kit("hardened_upgrade_kit")).consumesAction() && cell.getTier() == 1, "The Hardened kit did not upgrade the cell: tier " + cell.getTier());
        assertTrue(cell.getEnergyStorage().getEnergyStored() == 1000000 && cell.getEnergyStorage().getMaxEnergyStored() == 8000000, "Upgrading changed the stored energy or missed the capacity: "
                + cell.getEnergyStorage().getEnergyStored() + "/" + cell.getEnergyStorage().getMaxEnergyStored());
        assertTrue(useKit(helper, pos, kit("resonant_conversion_kit")).consumesAction() && cell.getTier() == 4, "The Resonant Conversion Kit did not apply: tier " + cell.getTier());
        assertTrue(useKit(helper, pos, kit("signalum_conversion_kit")) == InteractionResult.PASS, "A lower Conversion Kit applied to a Resonant cell");
        assertTrue(useKit(helper, pos, kit("creative_conversion_kit")).consumesAction() && cell.isCreativeTier(), "The Creative Conversion Kit did not apply");
        for (Direction d : Direction.values()) {
            assertTrue(cell.reconfigControl().getSideConfig(d) == SideConfig.SIDE_OUTPUT, "A creative cell does not send on " + d);
        }
        assertTrue(cell.getEnergyStorage().getEnergyStored() == cell.getEnergyStorage().getMaxEnergyStored(), "The creative cell is not full");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cellKeepsLevelAndEnergyWhenBroken(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        TileCell cell = placeCell(helper, pos);
        cell.setTier(3, false);
        cell.getEnergyStorage().setEnergyStored(12345678);
        ItemStack drop = cell.createItemStackTag(new ItemStack(TECells.CELL_ITEM.get()));
        assertTrue(Levels.getLevel(drop) == 3 && !Levels.isCreative(drop), "The dropped cell is level " + Levels.getLevel(drop));
        ItemBlockCell item = (ItemBlockCell) drop.getItem();
        assertTrue(item.getEnergyStored(drop) == 12345678 && item.getMaxEnergyStored(drop) == 32000000, "The dropped cell holds " + item.getEnergyStored(drop) + "/" + item.getMaxEnergyStored(drop));
        assertTrue(drop.getHoverName().getString().contains("Signalum"), "The dropped cell is named " + drop.getHoverName().getString());

        BlockPos other = new BlockPos(3, 2, 1);
        helper.setBlock(other, Block.byItem(drop.getItem()));
        TileCell placed = (TileCell) helper.getBlockEntity(other);
        placed.load(drop.getTagElement("BlockEntityTag"));
        BlockState state = helper.getBlockState(other);
        placed.onPlacedBy(helper.getLevel(), helper.absolutePos(other), state, null, drop);
        assertTrue(placed.getTier() == 3 && placed.getEnergyStorage().getEnergyStored() == 12345678, "The placed cell is tier " + placed.getTier() + " with " + placed.getEnergyStorage().getEnergyStored() + " RF");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cellSendsFromItsBottomEveryTick(GameTestHelper helper) {

        BlockPos cellPos = new BlockPos(1, 3, 1);
        BlockPos below = new BlockPos(1, 2, 1);
        TileCell source = placeCell(helper, cellPos);
        TileCell sink = placeCell(helper, below);
        source.getEnergyStorage().setEnergyStored(100000);
        helper.runAfterDelay(5, () -> {
            int moved = sink.getEnergyStorage().getEnergyStored();
            assertTrue(moved > 0 && moved <= 5 * 1000 + 1000, "The cell sent " + moved + " RF down in 5 ticks");
            assertTrue(source.getEnergyStorage().getEnergyStored() == 100000 - moved, "Energy was created or lost");
            EnergyStorage top = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(cellPos), Direction.UP);
            assertTrue(top != null && top.supportsInsertion() && !top.supportsExtraction(), "The cell's top does not only receive");
            try (Transaction tx = Transaction.openOuter()) {
                assertTrue(top.insert(5000, tx) == 1000, "The Basic cell took more than 1,000 RF/t");
            }
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeCellSendsWithoutDraining(GameTestHelper helper) {

        BlockPos cellPos = new BlockPos(1, 3, 1);
        TileCell source = placeCell(helper, cellPos);
        TileCell sink = placeCell(helper, new BlockPos(1, 2, 1));
        source.setTier(4, true);
        int full = source.getEnergyStorage().getEnergyStored();
        helper.runAfterDelay(5, () -> {
            assertTrue(sink.getEnergyStorage().getEnergyStored() > 0, "The creative cell sent nothing");
            assertTrue(source.getEnergyStorage().getEnergyStored() == full, "The creative cell drained");
            helper.succeed();
        });
    }

    /** 1.12 "classic crafting": recipes load only with the option on; the shaped upgrade keeps energy and checks the level. */
    @GameTest (template = EMPTY_STRUCTURE)
    public void classicCellRecipesUpgradeTheGivenLevel(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", "cell_upgrade_hardened")).isEmpty(), "A classic recipe loaded with ClassicCrafting off");
        com.google.gson.JsonObject json;
        try (var in = ThermalExpansionLegacyGameTests.class.getResourceAsStream("/data/thermalexpansion/recipes/cell_upgrade_signalum.json")) {
            json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("Cannot read the classic recipe: " + e);
        }
        var recipe = cofh.thermalfoundation.crafting.ShapedUpgradeRecipe.SERIALIZER.fromJson(new ResourceLocation("thermalexpansion", "cell_upgrade_signalum"), json);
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
        ItemBlockCell cellItem = (ItemBlockCell) TECells.CELL_ITEM.get();
        ItemStack signalum = new ItemStack(item("thermal", "signalum_ingot"));
        for (int slot : new int[]{1, 3, 5, 7}) {
            grid.setItem(slot, signalum.copy());
        }
        grid.setItem(4, cellItem.create(1, false));
        assertTrue(!recipe.matches(grid, helper.getLevel()), "The Signalum classic upgrade took a Hardened cell (1.12 needs Reinforced)");
        ItemStack reinforced = cellItem.create(2, false);
        cellItem.setEnergyStored(reinforced, 777777);
        grid.setItem(4, reinforced);
        assertTrue(recipe.matches(grid, helper.getLevel()), "The Signalum classic upgrade refused a Reinforced cell");
        ItemStack out = recipe.assemble(grid);
        assertTrue(Levels.getLevel(out) == 3 && cellItem.getEnergyStored(out) == 777777, "The classic upgrade made level " + Levels.getLevel(out) + " with " + cellItem.getEnergyStored(out) + " RF");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void kitRecipesAndGridUpgrades(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String id : new String[]{"hardened_upgrade_kit", "reinforced_upgrade_kit", "signalum_upgrade_kit", "resonant_upgrade_kit", "reinforced_conversion_kit", "signalum_conversion_kit", "resonant_conversion_kit"}) {
            assertTrue(recipes.byKey(new ResourceLocation("thermalfoundation", id)).isPresent(), "No recipe " + id);
        }
        assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", "cell")).isPresent(), "No Energy Cell recipe");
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
        ItemBlockCell cellItem = (ItemBlockCell) TECells.CELL_ITEM.get();
        grid.setItem(0, cellItem.create(0, false));
        grid.setItem(1, kit("hardened_upgrade_kit"));
        boolean prev = TileCell.enableUpgradeKitCrafting;
        try {
            TileCell.enableUpgradeKitCrafting = false;
            assertTrue(recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel()).isEmpty(), "Kits upgraded a cell in a grid with UpgradeKitCrafting off (1.12 default)");
            TileCell.enableUpgradeKitCrafting = true;
            ItemStack out = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
            assertTrue(out.getItem() == cellItem && Levels.getLevel(out) == 1, "The grid upgrade made " + out + " " + out.getTag());
        } finally {
            TileCell.enableUpgradeKitCrafting = prev;
        }
        helper.succeed();
    }

}
