package cofh.gametest;

import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.block.entity.DynamoBlockEntity;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.item.ITieredAugmentableItem;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.compat.emi.TELegacyEmiInfo;
import cofh.thermalexpansion.init.TETiers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static cofh.core.util.helpers.AugmentableHelper.getPropertyWithDefault;
import static cofh.lib.util.constants.NBTTags.TAG_AUGMENT_BASE_MOD;

/**
 * Thermal Expansion 1.12 levels on modern Thermal's machines, dynamos, devices, tools and minecarts, and the
 * deprecation of Integral Components.
 */
public class ThermalExpansionTierGameTests implements FabricGameTest {

    private static final float[] SCALE_112 = {1.0F, 1.5F, 2.0F, 2.5F, 3.0F};
    private static final int[] AUGMENTS_112 = {0, 1, 2, 3, 4};

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static Item item(String namespace, String path) {

        return ThermalExpansionLegacyGameTests.item(namespace, path);
    }

    /** Every block item of a level kind. */
    static List<BlockItemAugmentable> items(ThermalTiers.Profile profile) {

        List<BlockItemAugmentable> items = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof BlockItemAugmentable block && block.getTierProfile() == profile) {
                items.add(block);
            }
        }
        return items;
    }

    static AugmentableBlockEntity place(GameTestHelper helper, BlockPos pos, Item item) {

        helper.setBlock(pos, Block.byItem(item));
        BlockEntity tile = helper.getBlockEntity(pos);
        assertTrue(tile instanceof AugmentableBlockEntity, "No augmentable block entity for " + item);
        return (AugmentableBlockEntity) tile;
    }

    static int processTick(AugmentableBlockEntity tile) {

        return tile.getMaxSpeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void machineAndDynamoTiersHave112Stats(GameTestHelper helper) {

        List<BlockItemAugmentable> machines = items(ThermalTiers.MACHINE);
        List<BlockItemAugmentable> dynamos = items(ThermalTiers.DYNAMO);
        assertTrue(machines.size() >= 17, "Only " + machines.size() + " machine kinds have 1.12 levels: " + machines);
        assertTrue(dynamos.size() >= 7, "Only " + dynamos.size() + " dynamo kinds have 1.12 levels: " + dynamos);
        List<BlockItemAugmentable> all = new ArrayList<>(machines);
        all.addAll(dynamos);
        BlockPos pos = new BlockPos(1, 2, 1);
        for (BlockItemAugmentable item : all) {
            AugmentableBlockEntity tile = place(helper, pos, item);
            assertTrue(tile.isTierable() && tile.getTier() == 0, item + " is not a Basic block with levels");
            int energy0 = tile.getEnergyStorage().getMaxEnergyStored();
            int xfer0 = tile.getEnergyStorage().getMaxReceive() + tile.getEnergyStorage().getMaxExtract();
            int tick0 = processTick(tile);
            for (int level = 0; level <= 4; ++level) {
                tile.setTier(level, false);
                String what = item + " level " + level;
                assertTrue(Math.abs(tile.getEnergyStorage().getMaxEnergyStored() - Math.round(energy0 * SCALE_112[level])) <= 1, what + " stores " + tile.getEnergyStorage().getMaxEnergyStored() + " RF (Basic " + energy0 + ")");
                int xfer = tile.getEnergyStorage().getMaxReceive() + tile.getEnergyStorage().getMaxExtract();
                assertTrue(Math.abs(xfer - Math.round(xfer0 * SCALE_112[level])) <= 2, what + " transfers " + xfer + " RF/t (Basic " + xfer0 + ")");
                if (tick0 > 0) {
                    assertTrue(Math.abs(processTick(tile) - Math.round(tick0 * SCALE_112[level])) <= 1, what + " runs at " + processTick(tile) + " RF/t (Basic " + tick0 + ")");
                }
                int expectedSlots = item == item("thermal", "device_rock_gen") ? 0 : Math.min(AUGMENTS_112[level], tile.augSize());
                assertTrue(tile.getActiveAugmentSlots() == expectedSlots, what + " has " + tile.getActiveAugmentSlots() + " augment slots");
            }
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void basicMachineAugmentSlotsFollowLevel(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        AugmentableBlockEntity tile = place(helper, pos, item("thermal", "machine_furnace"));
        ItemStack speed = new ItemStack(item("thermal", "machine_speed_augment"));
        int first = tile.invSize() - tile.augSize();
        assertTrue(tile.augSize() == 4, "The furnace has " + tile.augSize() + " augment slots in all");
        assertTrue(!tile.getSlot(first).isItemValid(speed), "A Basic machine accepts an augment (1.12 Basic machines have none)");
        tile.setTier(1, false);
        assertTrue(tile.getSlot(first).isItemValid(speed) && !tile.getSlot(first + 1).isItemValid(speed), "A Hardened machine does not have exactly one augment slot");
        tile.setTier(4, false);
        assertTrue(tile.getSlot(first + 3).isItemValid(speed), "A Resonant machine's fourth slot rejects an augment");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void kitsUpgradeMachinesInPlace(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        AugmentableBlockEntity tile = place(helper, pos, item("thermal", "machine_pulverizer"));
        tile.getEnergyStorage().setEnergyStored(30000);
        int basic = tile.getEnergyStorage().getMaxEnergyStored();
        assertTrue(ThermalExpansionLegacyGameTests.useKit(helper, pos, ThermalExpansionLegacyGameTests.kit("reinforced_upgrade_kit")) == InteractionResult.PASS && tile.getTier() == 0, "A Reinforced Upgrade Kit raised a Basic machine");
        assertTrue(ThermalExpansionLegacyGameTests.useKit(helper, pos, ThermalExpansionLegacyGameTests.kit("hardened_upgrade_kit")).consumesAction() && tile.getTier() == 1, "The Hardened kit did not raise the machine: level " + tile.getTier());
        assertTrue(tile.getEnergyStorage().getEnergyStored() == 30000 && tile.getEnergyStorage().getMaxEnergyStored() == Math.round(basic * 1.5F), "The upgrade lost energy or missed the capacity: " + tile.getEnergyStorage().getEnergyStored() + "/" + tile.getEnergyStorage().getMaxEnergyStored());
        assertTrue(ThermalExpansionLegacyGameTests.useKit(helper, pos, ThermalExpansionLegacyGameTests.kit("resonant_conversion_kit")).consumesAction() && tile.getTier() == 4, "The Resonant Conversion Kit did not apply: level " + tile.getTier());
        boolean creative = ThermalTiers.MACHINE.creative;
        try {
            ThermalTiers.MACHINE.creative = false;
            assertTrue(ThermalExpansionLegacyGameTests.useKit(helper, pos, ThermalExpansionLegacyGameTests.kit("creative_conversion_kit")) == InteractionResult.PASS, "The Creative kit applied with Machine Creative off (1.12 default)");
            ThermalTiers.MACHINE.creative = true;
            assertTrue(ThermalExpansionLegacyGameTests.useKit(helper, pos, ThermalExpansionLegacyGameTests.kit("creative_conversion_kit")).consumesAction() && tile.isCreativeTier(), "The Creative kit did not apply with Machine Creative on");
            assertTrue(tile.getEnergyStorage().isCreative(), "A creative machine's energy is not creative");
        } finally {
            ThermalTiers.MACHINE.creative = creative;
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void machinesKeepTheirLevelWhenBroken(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        Item furnace = item("thermal", "machine_smelter");
        AugmentableBlockEntity tile = place(helper, pos, furnace);
        tile.setTier(3, false);
        tile.getEnergyStorage().setEnergyStored(12345);
        int first = tile.invSize() - tile.augSize();
        tile.getSlot(first + 2).setItemStack(new ItemStack(item("thermal", "machine_speed_augment")));
        BlockPos abs = helper.absolutePos(pos);
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), abs, tile);
        assertTrue(drops.size() == 1 && drops.get(0).getItem() == furnace, "The smelter dropped " + drops);
        ItemStack drop = drops.get(0);
        assertTrue(Levels.getLevel(drop) == 3 && drop.getHoverName().getString().contains("(Signalum)"), "The dropped smelter is " + drop.getHoverName().getString() + " " + drop.getTag());
        assertTrue(((BlockItemAugmentable) furnace).getAugmentSlots(drop) == 3, "The Signalum smelter item has " + ((BlockItemAugmentable) furnace).getAugmentSlots(drop) + " augment slots");

        helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        BlockPos other = new BlockPos(3, 2, 1);
        Player player = helper.makeMockPlayer();
        // Clicking an air block replaces it: the smelter goes where the click lands.
        BlockPos at = helper.absolutePos(other);
        InteractionResult placed = ((BlockItem) furnace).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop.copy(), new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        assertTrue(placed.consumesAction(), "Could not place the dropped smelter: " + placed);
        AugmentableBlockEntity again = (AugmentableBlockEntity) helper.getBlockEntity(other);
        assertTrue(again.getTier() == 3 && again.getEnergyStorage().getEnergyStored() == 12345, "The placed smelter is level " + again.getTier() + " with " + again.getEnergyStorage().getEnergyStored() + " RF");
        assertTrue(!again.getSlot(again.invSize() - again.augSize()).isEmpty() || !again.getSlot(again.invSize() - again.augSize() + 2).isEmpty(), "The placed smelter lost its augment");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void integralComponentsBecomeLevels(GameTestHelper helper) {

        Item[] legacy = {item("thermal", "upgrade_augment_1"), item("thermal", "upgrade_augment_2"), item("thermal", "upgrade_augment_3")};
        ItemStack speed = new ItemStack(item("thermal", "machine_speed_augment"));
        assertTrue(!cofh.core.util.helpers.AugmentDataHelper.hasAugmentData(new ItemStack(legacy[0])), "Integral Components are still augments");
        var recipes = helper.getLevel().getRecipeManager();
        for (int i = 1; i <= 3; ++i) {
            assertTrue(recipes.byKey(new ResourceLocation("thermal", "augments/upgrade_augment_" + i)).isEmpty(), "Integral Component " + i + " still has a recipe");
        }

        // A machine saved before levels existed, holding a Reinforced Integral Component and a speed augment.
        BlockPos pos = new BlockPos(1, 2, 1);
        AugmentableBlockEntity tile = place(helper, pos, item("thermal", "machine_furnace"));
        int first = tile.invSize() - tile.augSize();
        tile.getSlot(first).setItemStack(new ItemStack(legacy[1]));
        tile.getSlot(first + 1).setItemStack(speed.copy());
        CompoundTag tag = tile.saveWithoutMetadata();
        tag.remove(AugmentableBlockEntity.TAG_TIER);
        tile.load(tag);
        assertTrue(tile.getTier() == 2, "A Reinforced Integral Component made level " + tile.getTier());
        assertTrue(tile.getSlot(first).getItemStack().getItem() == speed.getItem() && tile.getSlot(first + 1).isEmpty(), "The augments were not kept and moved down");

        // Three augments and a Hardened Integral Component: the level rises until the augments fit (Signalum).
        AugmentableBlockEntity crowded = place(helper, new BlockPos(3, 2, 1), item("thermal", "machine_sawmill"));
        int base = crowded.invSize() - crowded.augSize();
        crowded.getSlot(base).setItemStack(new ItemStack(legacy[0]));
        crowded.getSlot(base + 1).setItemStack(speed.copy());
        crowded.getSlot(base + 2).setItemStack(new ItemStack(item("thermal", "rf_coil_augment")));
        crowded.getSlot(base + 3).setItemStack(new ItemStack(item("thermal", "machine_output_augment")));
        tag = crowded.saveWithoutMetadata();
        tag.remove(AugmentableBlockEntity.TAG_TIER);
        crowded.load(tag);
        assertTrue(crowded.getTier() == 3 && crowded.getActiveAugmentSlots() == 3, "Three augments made level " + crowded.getTier());

        // A machine item from before levels existed (augments in its block entity tag, no Level) placed in the world.
        ItemStack oldItem = new ItemStack(item("thermal", "machine_crucible"));
        net.minecraft.nbt.ListTag oldAugments = new net.minecraft.nbt.ListTag();
        oldAugments.add(new ItemStack(legacy[2]).save(new CompoundTag()));
        oldAugments.add(speed.save(new CompoundTag()));
        oldItem.getOrCreateTagElement("BlockEntityTag").put("Augments", oldAugments);
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        InteractionResult placedOld = ((BlockItem) oldItem.getItem()).place(new BlockPlaceContext(helper.makeMockPlayer(), InteractionHand.MAIN_HAND, oldItem, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        AugmentableBlockEntity crucible = (AugmentableBlockEntity) helper.getBlockEntity(new BlockPos(3, 2, 3));
        assertTrue(placedOld.consumesAction() && crucible != null && crucible.getTier() == 4, "An old crucible item with a Resonant Integral Component placed at level " + (crucible == null ? -1 : crucible.getTier()));
        int cb = crucible.invSize() - crucible.augSize();
        assertTrue(crucible.getSlot(cb).getItemStack().getItem() == speed.getItem(), "The old crucible lost its speed augment");

        // A device (Integral Component mapping): Resonant keeps its 4x.
        AugmentableBlockEntity device = place(helper, new BlockPos(1, 2, 3), item("thermal", "device_water_gen"));
        int dev = device.invSize() - device.augSize();
        device.getSlot(dev).setItemStack(new ItemStack(legacy[2]));
        tag = device.saveWithoutMetadata();
        tag.remove(AugmentableBlockEntity.TAG_TIER);
        device.load(tag);
        assertTrue(device.getTier() == 4 && device.getSlot(dev).isEmpty(), "A Resonant Integral Component in a device made level " + device.getTier());
        assertTrue(device.tierProfile() == ThermalTiers.INTEGRAL && ThermalTiers.INTEGRAL.scale(4) == 4.0F, "The device does not keep the Resonant Integral Component's 4x");

        // Loose ones become kits; installed ones in a tool become its level.
        Player player = helper.makeMockPlayer();
        player.getInventory().setItem(0, new ItemStack(legacy[2], 2));
        ItemStack drill = new ItemStack(item("thermal", "flux_drill"));
        ITieredAugmentableItem drillItem = (ITieredAugmentableItem) drill.getItem();
        drillItem.setAugments(drill, List.of(new ItemStack(legacy[1])));
        player.getInventory().setItem(1, drill);
        int changed = TETiers.convertLegacyUpgrades(player.getInventory());
        ItemStack kit = player.getInventory().getItem(0);
        assertTrue(changed == 2 && kit.getItem() == item("thermalfoundation", "resonant_conversion_kit") && kit.getCount() == 2, "The loose Resonant Integral Components became " + kit);
        ItemStack converted = player.getInventory().getItem(1);
        assertTrue(drillItem.getItemLevel(converted) == 2 && drillItem.getAugments(converted).stream().allMatch(ItemStack::isEmpty), "The drill's Integral Component became level " + drillItem.getItemLevel(converted) + " " + converted.getTag());
        assertTrue(getPropertyWithDefault(converted, TAG_AUGMENT_BASE_MOD, 1.0F) == 3.0F, "The Reinforced drill's base mod is " + getPropertyWithDefault(converted, TAG_AUGMENT_BASE_MOD, 1.0F));
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void toolsUpgradeWithKitsInAGrid(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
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
        for (String tool : new String[]{"flux_drill", "flux_saw", "flux_magnet", "fluid_reservoir", "potion_infuser", "potion_quiver", "watering_can", "satchel", "flux_capacitor", "energy_cell", "fluid_cell"}) {
            Item item = item("thermal", tool);
            assertTrue(item instanceof IUpgradeableItem upgradeable && upgradeable.hasLevels(), tool + " has no levels");
            grid.clearContent();
            grid.setItem(0, new ItemStack(item));
            grid.setItem(1, ThermalExpansionLegacyGameTests.kit("reinforced_conversion_kit"));
            ItemStack out = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
            assertTrue(out.getItem() == item && Levels.getLevel(out) == 2, "Kit + " + tool + " made " + out + " " + out.getTag());
            assertTrue(getPropertyWithDefault(out, TAG_AUGMENT_BASE_MOD, 1.0F) == 3.0F || item instanceof BlockItem, "The Reinforced " + tool + " has base mod " + getPropertyWithDefault(out, TAG_AUGMENT_BASE_MOD, 1.0F));
        }
        for (String cart : new String[]{"energy_cart", "fluid_cart"}) {
            Item item = Registry.ITEM.get(new ResourceLocation("thermal", cart));
            if (item instanceof IUpgradeableItem upgradeable) {
                assertTrue(upgradeable.hasLevels(), cart + " has no levels");
            }
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void creativeDynamoGeneratesWithoutFuel(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        AugmentableBlockEntity tile = place(helper, pos, item("thermal", "dynamo_stirling"));
        tile.setTier(4, true);
        helper.runAfterDelay(10, () -> {
            assertTrue(tile instanceof DynamoBlockEntity && tile.getEnergyStorage().getEnergyStored() > 0, "The creative dynamo generated " + tile.getEnergyStorage().getEnergyStored() + " RF without fuel");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void tierInformationIsShown(GameTestHelper helper) {

        Map<ResourceLocation, TELegacyEmiInfo.Page> pages = new java.util.HashMap<>();
        TELegacyEmiInfo.pages().forEach(p -> pages.put(p.id(), p));
        TELegacyEmiInfo.Page machines = pages.get(new ResourceLocation("thermalexpansion", "/info/tiers/machine"));
        assertTrue(machines != null && machines.stacks().size() >= 17, "No machine level page");
        assertTrue(machines.text().get(5).getString().contains("x3") && machines.text().get(5).getString().contains("4"), "The Resonant machine line reads " + machines.text().get(5).getString());
        assertTrue(pages.containsKey(new ResourceLocation("thermalexpansion", "/info/tiers/dynamo")) && pages.containsKey(new ResourceLocation("thermalexpansion", "/info/tiers/integral")), "Missing dynamo or Integral level pages");
        BlockItemAugmentable furnace = (BlockItemAugmentable) item("thermal", "machine_furnace");
        assertTrue(furnace.create(4, false).getHoverName().getString().contains("(Resonant)"), "The Resonant furnace is named " + furnace.create(4, false).getHoverName().getString());
        assertTrue(furnace.create(0, false).getHoverName().getString().contains("(Basic)"), "The Basic furnace is named " + furnace.create(0, false).getHoverName().getString());
        net.minecraft.core.NonNullList<ItemStack> tab = net.minecraft.core.NonNullList.create();
        furnace.fillItemCategory(net.minecraft.world.item.CreativeModeTab.TAB_SEARCH, tab);
        assertTrue(tab.size() >= 5, "The furnace shows " + tab.size() + " levels in the search tab");
        BlockState state = helper.getBlockState(new BlockPos(0, 1, 0));
        assertTrue(state != null, "unreachable");
        helper.succeed();
    }

}
