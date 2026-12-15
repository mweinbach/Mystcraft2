package cofh.gametest;

import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.managers.dynamo.EnervationFuelManager;
import cofh.thermalexpansion.util.managers.dynamo.ReactantFuelManager;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;

/**
 * Thermal Expansion 1.12's Reactant and Enervation Dynamos: fuels load, both generate, levels apply.
 */
public class ThermalExpansionDynamoGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static AugmentableBlockEntity place(GameTestHelper helper, BlockPos pos, net.minecraft.world.level.block.Block block) {

        helper.setBlock(pos, block);
        return (AugmentableBlockEntity) helper.getBlockEntity(pos);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void dynamoFuelsLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        assertTrue(recipes.byKey(new ResourceLocation("thermalexpansion", "dynamo_reactant")).isPresent() && recipes.byKey(new ResourceLocation("thermalexpansion", "dynamo_enervation")).isPresent(), "No dynamo crafting recipes");
        assertTrue(ReactantFuelManager.instance().getReactions().size() >= 14, "Only " + ReactantFuelManager.instance().getReactions().size() + " reactions loaded (10 + 4 elemental)");
        ItemStack pyrotheum = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermalfoundation", "dust_pyrotheum")));
        Fluid cryotheum = Registry.FLUID.get(new ResourceLocation("thermalfoundation", "cryotheum"));
        assertTrue(ReactantFuelManager.instance().getEnergy(pyrotheum, new FluidStack(cryotheum, 100)) == 400000, "Pyrotheum dust + cryotheum gives " + ReactantFuelManager.instance().getEnergy(pyrotheum, new FluidStack(cryotheum, 100)));
        Fluid redstone = Registry.FLUID.get(new ResourceLocation("thermal", "redstone"));
        Fluid glowstone = Registry.FLUID.get(new ResourceLocation("thermal", "glowstone"));
        assertTrue(ReactantFuelManager.instance().getEnergy(new ItemStack(Items.SUGAR), new FluidStack(redstone, 100)) == 80000, "Sugar + redstone gives " + ReactantFuelManager.instance().getEnergy(new ItemStack(Items.SUGAR), new FluidStack(redstone, 100)));
        assertTrue(ReactantFuelManager.instance().getEnergy(new ItemStack(Items.GHAST_TEAR), new FluidStack(glowstone, 100)) == 200000, "Ghast tear + glowstone is not 200,000 RF");
        assertTrue(ReactantFuelManager.instance().getEnergy(new ItemStack(Items.DIRT), new FluidStack(redstone, 100)) == 0, "Dirt reacts");
        assertTrue(EnervationFuelManager.instance().getEnergy(new ItemStack(Items.REDSTONE)) == 64000 && EnervationFuelManager.instance().getEnergy(new ItemStack(Items.REDSTONE_BLOCK)) == 640000, "Enervation redstone values are wrong");
        assertTrue(((BlockItemAugmentable) TEDynamos.DYNAMO_REACTANT_ITEM.get()).getTierProfile() == ThermalTiers.DYNAMO, "The Reactant Dynamo has no 1.12 levels");
        assertTrue(new ItemStack(TEDynamos.DYNAMO_ENERVATION_ITEM.get()).getHoverName().getString().equals("Enervation Dynamo (Basic)"), "The Enervation Dynamo is named " + new ItemStack(TEDynamos.DYNAMO_ENERVATION_ITEM.get()).getHoverName().getString());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void reactantDynamoGenerates(GameTestHelper helper) {

        AugmentableBlockEntity tile = place(helper, new BlockPos(1, 2, 1), TEDynamos.DYNAMO_REACTANT.get());
        Fluid redstone = Registry.FLUID.get(new ResourceLocation("thermal", "redstone"));
        tile.getSlot(0).setItemStack(new ItemStack(Items.SUGAR, 4));
        tile.getTank(0).fill(new FluidStack(redstone, 1000), EXECUTE);
        helper.runAfterDelay(20, () -> {
            assertTrue(tile.getEnergyStorage().getEnergyStored() > 0, "The Reactant Dynamo made no energy");
            assertTrue(tile.getSlot(0).getItemStack().getCount() == 3 && tile.getTank(0).getAmount() == 900, "One reaction should use one sugar and 100 mB: " + tile.getSlot(0).getItemStack() + ", " + tile.getTank(0).getAmount() + " mB");
            // Without fluid nothing reacts.
            AugmentableBlockEntity dry = place(helper, new BlockPos(3, 2, 1), TEDynamos.DYNAMO_REACTANT.get());
            dry.getSlot(0).setItemStack(new ItemStack(Items.SUGAR));
            helper.runAfterDelay(10, () -> {
                assertTrue(dry.getEnergyStorage().getEnergyStored() == 0 && dry.getSlot(0).getItemStack().getCount() == 1, "A dry Reactant Dynamo burned its reactant");
                helper.succeed();
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void enervationDynamoGenerates(GameTestHelper helper) {

        AugmentableBlockEntity tile = place(helper, new BlockPos(1, 2, 1), TEDynamos.DYNAMO_ENERVATION.get());
        tile.getSlot(0).setItemStack(new ItemStack(Items.REDSTONE, 2));
        AugmentableBlockEntity drain = place(helper, new BlockPos(3, 2, 1), TEDynamos.DYNAMO_ENERVATION.get());
        ItemStack potato = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "rf_potato")));
        IEnergyContainerItem container = (IEnergyContainerItem) potato.getItem();
        container.setEnergyStored(potato, container.getMaxEnergyStored(potato));
        int full = container.getEnergyStored(potato);
        assertTrue(full > 0, "Could not charge the Flux Potato");
        assertTrue(drain.getSlot(0).isItemValid(potato) && !drain.getSlot(0).isItemValid(new ItemStack(Items.DIRT)), "The Enervation Dynamo slot validator is wrong");
        drain.getSlot(0).setItemStack(potato);
        helper.runAfterDelay(20, () -> {
            assertTrue(tile.getEnergyStorage().getEnergyStored() > 0 && tile.getSlot(0).getItemStack().getCount() == 1, "The Enervation Dynamo did not burn one redstone: " + tile.getEnergyStorage().getEnergyStored() + " RF, " + tile.getSlot(0).getItemStack());
            ItemStack drained = drain.getSlot(0).getItemStack();
            assertTrue(drained.getItem() == potato.getItem() && container.getEnergyStored(drained) < full, "The Enervation Dynamo did not drain the Flux Potato (" + container.getEnergyStored(drained) + "/" + full + ")");
            assertTrue(drain.getEnergyStorage().getEnergyStored() > 0, "Draining made no energy");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void newDynamosHaveLevels(GameTestHelper helper) {

        AugmentableBlockEntity tile = place(helper, new BlockPos(1, 2, 1), TEDynamos.DYNAMO_REACTANT.get());
        int basic = tile.getEnergyStorage().getMaxEnergyStored();
        int tick = tile.getMaxSpeed();
        assertTrue(tick == 40, "The Basic Reactant Dynamo makes " + tick + " RF/t (1.12: 40)");
        tile.setTier(4, false);
        assertTrue(tile.getMaxSpeed() == 120 && tile.getEnergyStorage().getMaxEnergyStored() == basic * 3 && tile.getActiveAugmentSlots() == 4, "The Resonant Reactant Dynamo has " + tile.getMaxSpeed() + " RF/t, " + tile.getEnergyStorage().getMaxEnergyStored() + " RF, " + tile.getActiveAugmentSlots() + " slots");
        helper.succeed();
    }

}
