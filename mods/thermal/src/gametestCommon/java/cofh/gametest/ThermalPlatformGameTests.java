package cofh.gametest;

import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.transfer.EntityTransfer;
import cofh.thermal.cultivation.config.ThermalCropConfig;
import cofh.thermal.cultivation.init.TCulBlocks;
import cofh.thermal.lib.block.entity.StorageCellBlockEntity;
import cofh.thermal.locomotion.entity.EnergyMinecart;
import cofh.thermal.locomotion.entity.FluidMinecart;
import cofh.thermal.locomotion.init.TLocEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

import java.lang.reflect.Method;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.AGE_0_4;

/**
 * Server checks for the Fabric replacements of Forge platform hooks the Thermal modules relied on.
 */
public class ThermalPlatformGameTests implements FabricGameTest {

    private static ResourceLocation id(String path) {

        return new ResourceLocation(path);
    }

    private static Item item(String id) {

        assertTrue(Registry.ITEM.containsKey(id(id)), "Missing item " + id);
        return Registry.ITEM.get(id(id));
    }

    private static Block block(String id) {

        assertTrue(Registry.BLOCK.containsKey(id(id)), "Missing block " + id);
        return Registry.BLOCK.get(id(id));
    }

    private static BlockState fluidSource(String id) {

        assertTrue(Registry.FLUID.containsKey(id(id)), "Missing fluid " + id);
        Fluid fluid = Registry.FLUID.get(id(id));
        return fluid.defaultFluidState().createLegacyBlock();
    }

    /**
     * Two walled pools, two blocks deep: crude oil (a boating fluid) at x 1-3 and creosote (not boating) at x 5-6.
     */
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void boatsFloatOnBoatingFluids(GameTestHelper helper) {

        BlockState oil = fluidSource("thermal:crude_oil");
        BlockState creosote = fluidSource("thermal:creosote");
        for (int x = 0; x <= 7; ++x) {
            for (int z = 0; z <= 4; ++z) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 2; ++y) {
                    boolean wall = x == 0 || x == 4 || x == 7 || z == 0 || z == 4;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE.defaultBlockState() : x < 4 ? oil : creosote);
                }
            }
        }
        Boat onOil = helper.spawn(EntityType.BOAT, new BlockPos(2, 4, 2));
        // Centred in the two-block-wide pool, clear of the walls.
        Boat onCreosote = helper.spawn(EntityType.BOAT, new Vec3(6.0D, 4.0D, 2.5D));
        double poolTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();

        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    assertTrue(onOil.getY() > poolTop + 0.25D, "A boat sank in crude oil: y " + onOil.getY());
                    assertTrue(onCreosote.getY() < poolTop + 0.5D, "A boat floated on creosote, which does not support boats: y " + onCreosote.getY());
                    assertTrue(onOil.getY() > onCreosote.getY() + 1.0D, "Boats float as high on creosote as on crude oil");
                })
                .thenSucceed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void cartsExposeEntityStorages(GameTestHelper helper) {

        EnergyMinecart energyCart = helper.spawn(TLocEntities.ENERGY_CART.get(), new BlockPos(1, 2, 1));
        FluidMinecart fluidCart = helper.spawn(TLocEntities.FLUID_CART.get(), new BlockPos(4, 2, 1));
        Minecart vanillaCart = helper.spawn(EntityType.MINECART, new BlockPos(1, 2, 4));

        EnergyStorage energy = EntityTransfer.ENERGY.find(energyCart, null);
        assertTrue(energy != null, "The energy minecart has no thermal:energy_storage");
        long inserted;
        try (Transaction tx = Transaction.openOuter()) {
            inserted = energy.insert(5000, tx);
            tx.commit();
        }
        assertTrue(inserted > 0 && energyCart.getEnergyStorage().getEnergyStored() == inserted,
                "Energy inserted through the lookup (" + inserted + ") did not reach the cart (" + energyCart.getEnergyStorage().getEnergyStored() + ")");
        try (Transaction tx = Transaction.openOuter()) {
            energy.extract(inserted, tx);
            // Aborted: the cart keeps its energy.
        }
        assertTrue(energyCart.getEnergyStorage().getEnergyStored() == inserted, "An aborted extraction drained the energy minecart");

        Storage<FluidVariant> fluid = EntityTransfer.FLUID.find(fluidCart, null);
        assertTrue(fluid != null, "The fluid minecart has no thermal:fluid_storage");
        long filled;
        try (Transaction tx = Transaction.openOuter()) {
            filled = fluid.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
            tx.commit();
        }
        assertTrue(filled == FluidConstants.BUCKET && fluidCart.getTank().getAmount() == 1000,
                "A bucket of water through the lookup filled " + filled + " droplets, tank " + fluidCart.getTank().getAmount() + " mB");

        assertTrue(EntityTransfer.ENERGY.find(fluidCart, null) == null, "The fluid minecart answered thermal:energy_storage");
        assertTrue(EntityTransfer.FLUID.find(energyCart, null) == null, "The energy minecart answered thermal:fluid_storage");
        assertTrue(EntityTransfer.ENERGY.find(vanillaCart, null) == null && EntityTransfer.FLUID.find(vanillaCart, null) == null,
                "A vanilla minecart answered a Thermal entity lookup");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxToolsJoinToolTags(GameTestHelper helper) {

        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        ItemStack saw = new ItemStack(item("thermal:flux_saw"));
        for (String tag : new String[]{"c:pickaxes", "c:shovels", "forge:tools/pickaxes", "forge:tools/shovels", "forge:tools"}) {
            assertTrue(drill.is(TagKey.create(Registry.ITEM_REGISTRY, id(tag))), "The Flux Drill is not in #" + tag);
        }
        for (String tag : new String[]{"c:axes", "forge:tools/axes", "forge:tools"}) {
            assertTrue(saw.is(TagKey.create(Registry.ITEM_REGISTRY, id(tag))), "The Flux Saw is not in #" + tag);
        }
        assertTrue(!drill.is(TagKey.create(Registry.ITEM_REGISTRY, id("c:axes"))), "The Flux Drill is in #c:axes");
        assertTrue(!saw.is(TagKey.create(Registry.ITEM_REGISTRY, id("c:pickaxes"))), "The Flux Saw is in #c:pickaxes");
        // The tags change nothing about mining, which the items decide themselves.
        ((IEnergyContainerItem) drill.getItem()).receiveEnergy(drill, Integer.MAX_VALUE, false);
        ((IEnergyContainerItem) saw.getItem()).receiveEnergy(saw, Integer.MAX_VALUE, false);
        assertTrue(drill.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "A charged Flux Drill cannot harvest stone");
        assertTrue(!saw.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "A charged Flux Saw harvests stone");
        assertTrue(saw.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) > 1.0F, "A charged Flux Saw cuts logs at hand speed");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void mushroomLightFollowsConfig(GameTestHelper helper) {

        Block glimmercap = block("thermal:glowstone_mushroom");
        Block fluxtooth = block("thermal:redstone_mushroom");
        BlockState grownGlimmercap = glimmercap.defaultBlockState().setValue(AGE_0_4, 4);
        BlockState grownFluxtooth = fluxtooth.defaultBlockState().setValue(AGE_0_4, 4);
        assertTrue(grownGlimmercap.getLightEmission() == 12 && grownFluxtooth.getLightEmission() == 7,
                "Grown mushrooms give light " + grownGlimmercap.getLightEmission() + "/" + grownFluxtooth.getLightEmission() + " with the default config");
        assertTrue(glimmercap.defaultBlockState().setValue(AGE_0_4, 3).getLightEmission() == 0, "A growing Glimmercap gives light");

        // Runs within one tick and restores the options, so no other test sees them off.
        Supplier<Boolean> glowstone = ThermalCropConfig.glowstoneMushroomLight;
        Supplier<Boolean> redstone = ThermalCropConfig.redstoneMushroomLight;
        try {
            ThermalCropConfig.glowstoneMushroomLight = () -> false;
            ThermalCropConfig.redstoneMushroomLight = () -> false;
            TCulBlocks.refreshMushroomLight();
            assertTrue(grownGlimmercap.getLightEmission() == 0 && grownFluxtooth.getLightEmission() == 0,
                    "Grown mushrooms still give light with the light options off");
        } finally {
            ThermalCropConfig.glowstoneMushroomLight = glowstone;
            ThermalCropConfig.redstoneMushroomLight = redstone;
            TCulBlocks.refreshMushroomLight();
        }
        assertTrue(grownGlimmercap.getLightEmission() == 12 && grownFluxtooth.getLightEmission() == 7, "Mushroom light did not come back");
        helper.succeed();
    }

    /**
     * An energy cell's light comes from its block entity. Changing its energy without a light check leaves the server's
     * light stale (as when the light saved with a chunk is out of date); loading the block entity, or the server-side
     * tracker update, corrects it.
     */
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void energyCellLightFollowsBlockEntity(GameTestHelper helper) {

        BlockPos pos = new BlockPos(2, 2, 2);
        // A stone shell keeps out light from neighbouring tests: the light at the cell is its own.
        for (BlockPos shell : BlockPos.betweenClosed(1, 1, 1, 3, 3, 3)) {
            helper.setBlock(shell, Blocks.STONE);
        }
        helper.setBlock(pos, block("thermal:energy_cell"));
        BlockPos abs = helper.absolutePos(pos);

        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    assertTrue(light(helper, abs) == 0, "An empty energy cell gives light " + light(helper, abs));
                    StorageCellBlockEntity cell = cell(helper, pos);
                    cell.getEnergyStorage().setEnergyStored(cell.getEnergyStorage().getMaxEnergyStored());
                    // Reloading the data updates the light tracker without a light check, as reading a chunk does.
                    cell.load(cell.saveWithoutMetadata());
                    assertTrue(cell.getLightValue() == 8, "A full energy cell tracks light " + cell.getLightValue());
                })
                .thenIdle(3)
                .thenExecute(() -> assertTrue(light(helper, abs) == 0, "The light changed without a light check"))
                .thenExecute(() -> cell(helper, pos).onLoad())
                // The server light engine runs its queued checks between ticks; under a full test batch that can take
                // longer than a fixed idle, so the checks that expect a change wait for it (within the test timeout).
                .thenWaitUntil(() -> assertTrue(light(helper, abs) == 8, "A full energy cell gives light " + light(helper, abs) + " after its block entity loads"))
                .thenExecute(() -> {
                    StorageCellBlockEntity cell = cell(helper, pos);
                    cell.getEnergyStorage().setEnergyStored(0);
                    updateTrackers(cell);
                })
                .thenWaitUntil(() -> assertTrue(light(helper, abs) == 0, "An emptied energy cell still gives light " + light(helper, abs)))
                .thenSucceed();
    }

    private static int light(GameTestHelper helper, BlockPos abs) {

        return helper.getLevel().getBrightness(LightLayer.BLOCK, abs);
    }

    private static StorageCellBlockEntity cell(GameTestHelper helper, BlockPos pos) {

        if (helper.getBlockEntity(pos) instanceof StorageCellBlockEntity cell) {
            return cell;
        }
        throw new GameTestAssertException("No storage cell block entity at " + pos);
    }

    private static void updateTrackers(StorageCellBlockEntity cell) {

        // What the cell's server tick does every few ticks.
        try {
            Method method = cell.getClass().getDeclaredMethod("updateTrackers", boolean.class);
            method.setAccessible(true);
            method.invoke(cell, true);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("Cannot update the cell's trackers: " + e);
        }
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
