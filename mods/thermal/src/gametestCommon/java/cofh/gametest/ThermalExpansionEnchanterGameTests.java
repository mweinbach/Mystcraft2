package cofh.gametest;

import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.block.machine.TileEnchanter;
import cofh.thermalexpansion.init.TEEnchanter;
import cofh.thermalexpansion.util.managers.machine.EnchanterManager;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.material.Fluid;

import java.util.Map;

import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;

/**
 * Thermal Expansion 1.12's Arcane Ensorcellator: recipes load, it enchants a book with experience, the Arcana Slot lock,
 * the Recombinant Focus (empowered recipes) and its machine levels.
 */
public class ThermalExpansionEnchanterGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static Fluid experience() {

        return Registry.FLUID.get(new ResourceLocation("cofh_core", "experience"));
    }

    static TileEnchanter place(GameTestHelper helper, BlockPos pos) {

        helper.setBlock(pos, TEEnchanter.MACHINE_ENCHANTER.get());
        return (TileEnchanter) helper.getBlockEntity(pos);
    }

    static int level(ItemStack book, Enchantment enchantment) {

        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(book);
        return enchantments.getOrDefault(enchantment, 0);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void enchanterRecipesLoad(GameTestHelper helper) {

        assertTrue(EnchanterManager.instance().getRecipes(false).size() >= 36, "Only " + EnchanterManager.instance().getRecipes(false).size() + " Arcane Ensorcellator recipes");
        assertTrue(EnchanterManager.instance().getRecipes(true).size() >= 20, "Only " + EnchanterManager.instance().getRecipes(true).size() + " empowered recipes");
        assertTrue(EnchanterManager.instance().isArcana(new ItemStack(Items.BOOK)) && !EnchanterManager.instance().isArcana(new ItemStack(Items.OBSIDIAN)), "The book is not the arcana");
        assertTrue(EnchanterManager.instance().getEnchanterRecipe(new ItemStack(Items.OBSIDIAN), new ItemStack(Items.BOOK), false) != null, "Inputs in either order should match (1.12 isRecipeReversed)");
        var recipes = helper.getLevel().getRecipeManager();
        assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", "machine_enchanter")).isPresent() && recipes.byKey(new ResourceLocation("thermalexpansion", "machine_enchanter_empowered_augment")).isPresent(), "No Ensorcellator or Recombinant Focus recipe");
        assertTrue(((BlockItemAugmentable) TEEnchanter.MACHINE_ENCHANTER_ITEM.get()).getTierProfile() == ThermalTiers.MACHINE, "The Arcane Ensorcellator has no 1.12 levels");
        assertTrue(new ItemStack(TEEnchanter.MACHINE_ENCHANTER_ITEM.get()).getHoverName().getString().equals("Arcane Ensorcellator (Basic)"), "The machine is named " + new ItemStack(TEEnchanter.MACHINE_ENCHANTER_ITEM.get()).getHoverName().getString());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void enchanterEnchantsABook(GameTestHelper helper) {

        TileEnchanter tile = place(helper, new BlockPos(1, 2, 1));
        tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        tile.getSlot(0).setItemStack(new ItemStack(Items.BOOK, 2));
        tile.getSlot(1).setItemStack(new ItemStack(Items.REDSTONE, 2));
        tile.getTank(0).fill(new FluidStack(experience(), 1000), EXECUTE);
        // Protection costs 4,000 RF at 20 RF/t: about 200 ticks.
        helper.runAfterDelay(260, () -> {
            ItemStack out = tile.getSlot(2).getItemStack();
            assertTrue(out.getItem() == Items.ENCHANTED_BOOK && EnchantedBookItem.getEnchantments(out).size() == 1, "The Ensorcellator made " + out + " " + out.getTag());
            assertTrue(out.getTag().toString().contains("minecraft:efficiency"), "Book + redstone is not Efficiency I: " + out.getTag());
            assertTrue(tile.getSlot(0).getItemStack().getCount() == 1 && tile.getSlot(1).getItemStack().getCount() == 1 && tile.getTank(0).getAmount() == 500, "One operation should use a book, a redstone and 500 mB: "
                    + tile.getSlot(0).getItemStack() + ", " + tile.getSlot(1).getItemStack() + ", " + tile.getTank(0).getAmount() + " mB");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void arcanaSlotLock(GameTestHelper helper) {

        TileEnchanter tile = place(helper, new BlockPos(1, 2, 1));
        assertTrue(tile.lockPrimary, "The Arcana Slot is not locked by default (1.12)");
        assertTrue(tile.getSlot(0).isItemValid(new ItemStack(Items.BOOK)) && !tile.getSlot(0).isItemValid(new ItemStack(Items.REDSTONE)), "The locked Arcana Slot takes a reagent");
        tile.lockPrimary = false;
        assertTrue(tile.getSlot(0).isItemValid(new ItemStack(Items.REDSTONE)), "The unlocked Arcana Slot refuses a reagent");
        assertTrue(!tile.getSlot(1).isItemValid(new ItemStack(Items.DIRT)), "The reagent slot takes dirt");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void recombinantFocusMaximizes(GameTestHelper helper) {

        TileEnchanter tile = place(helper, new BlockPos(1, 2, 1));
        tile.setTier(4, false);
        int first = tile.invSize() - tile.augSize();
        tile.getSlot(first).setItemStack(new ItemStack(TEEnchanter.EMPOWERED_AUGMENT.get()));
        tile.setTier(4, false);
        // Re-read the augments (as loading or a GUI change would).
        tile.load(tile.saveWithoutMetadata());
        assertTrue(tile.isEmpowered(), "The Recombinant Focus did not empower the Ensorcellator");
        tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
        tile.getSlot(0).setItemStack(new ItemStack(Items.BOOK));
        tile.getSlot(1).setItemStack(new ItemStack(Items.OBSIDIAN));
        tile.getTank(0).fill(new FluidStack(experience(), 8000), EXECUTE);
        // Empowered Unbreaking: 3 x 24,000 RF at 60 RF/t (Resonant) is 1,200 ticks; check the recipe choice instead.
        helper.runAfterDelay(10, () -> {
            assertTrue(tile.isActive, "The empowered Ensorcellator did not start");
            var recipe = EnchanterManager.instance().getEnchanterRecipe(new ItemStack(Items.BOOK), new ItemStack(Items.OBSIDIAN), true);
            assertTrue(recipe != null && recipe.isEmpowered() && level(recipe.getOutputItems().get(0), Enchantments.UNBREAKING) == 3, "The empowered recipe is " + (recipe == null ? null : recipe.getOutputItems()));
            AugmentableBlockEntity plain = place(helper, new BlockPos(3, 2, 1));
            assertTrue(!((TileEnchanter) plain).isEmpowered(), "An Ensorcellator without the focus is empowered");
            helper.succeed();
        });
    }

}
