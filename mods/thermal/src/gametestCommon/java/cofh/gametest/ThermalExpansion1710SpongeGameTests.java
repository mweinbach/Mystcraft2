package cofh.gametest;

import cofh.lib.fluid.FluidStack;
import cofh.thermalexpansion.block.sponge.BlockSponge;
import cofh.thermalexpansion.block.sponge.ItemBlockSponge;
import cofh.thermalexpansion.block.sponge.TileSponge;
import cofh.thermalexpansion.init.TE1710Sponges;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/**
 * Thermal Expansion 1.7.10 Sponges: absorption, barriers, hot fluids, breaking and the soaked item.
 */
public class ThermalExpansion1710SpongeGameTests implements FabricGameTest {

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Places a sponge the way a player does (1.7.10 onBlockPlacedBy). */
    static TileSponge placeSponge(GameTestHelper helper, BlockPos pos, Block block, ItemStack stack) {

        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().setBlock(abs, block.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(helper.getLevel(), null, net.minecraft.world.InteractionHand.MAIN_HAND, stack,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false))), 3);
        block.setPlacedBy(helper.getLevel(), abs, helper.getLevel().getBlockState(abs), null, stack);
        return (TileSponge) helper.getBlockEntity(pos);
    }

    /** A 3x1x3 pool of sources around (2, 2, 2), one block below the sponge. */
    static void pool(GameTestHelper helper, Block fluid) {

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), fluid);
            }
        }
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void plainSpongeSoaksUpWaterAndPlacesBarriers(GameTestHelper helper) {

        pool(helper, Blocks.WATER);
        TileSponge sponge = placeSponge(helper, new BlockPos(2, 2, 2), TE1710Sponges.SPONGE_BASIC.get(), new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()));
        Block barrier = TE1710Sponges.AIR_BARRIER.get();
        assertTrue(sponge.getFluid().getFluid() == Fluids.WATER && sponge.getFluid().getAmount() == 9000, "The sponge holds " + sponge.getFluid());
        assertTrue(helper.getBlockState(new BlockPos(2, 2, 2)).getValue(BlockSponge.SOAKED), "The sponge is not soaked");
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(3, 3, 3))) {
            if (!pos.equals(new BlockPos(2, 2, 2))) {
                assertTrue(helper.getBlockState(pos).is(barrier), "No barrier at " + pos.immutable());
            }
        }
        // Water poured next to the cube does not flow into it.
        helper.setBlock(new BlockPos(0, 2, 2), Blocks.WATER);
        helper.runAfterDelay(20, () -> {
            assertTrue(helper.getBlockState(new BlockPos(1, 2, 2)).is(barrier), "Water flowed into the sponge's cube");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void plainSpongeIgnoresLavaMagmaticTakesIt(GameTestHelper helper) {

        pool(helper, Blocks.LAVA);
        TileSponge plain = placeSponge(helper, new BlockPos(2, 2, 2), TE1710Sponges.SPONGE_BASIC.get(), new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()));
        assertTrue(plain.getFluid().isEmpty(), "The Plain Sponge took lava");
        assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.LAVA), "The Plain Sponge removed a lava source");
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
        TileSponge magmatic = placeSponge(helper, new BlockPos(2, 2, 2), TE1710Sponges.SPONGE_MAGMATIC.get(), new ItemStack(TE1710Sponges.SPONGE_MAGMATIC_ITEM.get()));
        assertTrue(magmatic.getFluid().getFluid() == Fluids.LAVA && magmatic.getFluid().getAmount() == 9000, "The Magmatic Sponge holds " + magmatic.getFluid());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void brokenSpongeReleasesItsCubeAndKeepsItsFluid(GameTestHelper helper) {

        pool(helper, Blocks.WATER);
        BlockPos pos = new BlockPos(2, 2, 2);
        TileSponge sponge = placeSponge(helper, pos, TE1710Sponges.SPONGE_BASIC.get(), new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()));
        ItemStack drop = sponge.createItemStackTag(new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()));
        FluidStack held = ItemBlockSponge.getFluid(drop);
        assertTrue(held != null && held.getAmount() == 9000, "The dropped sponge holds " + held);
        assertTrue(drop.getHoverName().getString().startsWith("Soaked"), "The dropped sponge is named " + drop.getHoverName().getString());
        helper.getLevel().destroyBlock(helper.absolutePos(pos), false);
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(3, 3, 3))) {
            assertTrue(!helper.getBlockState(p).is(TE1710Sponges.AIR_BARRIER.get()), "A barrier stayed at " + p.immutable());
        }
        // Placed again soaked, it keeps its fluid and absorbs nothing (1.7.10 PlaceFull).
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
        TileSponge again = placeSponge(helper, pos, TE1710Sponges.SPONGE_BASIC.get(), drop);
        assertTrue(again.getFluid().getAmount() == 9000 && helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.WATER), "A soaked sponge absorbed again");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void soakedSpongeItemDrainsButNeverFills(GameTestHelper helper) {

        ItemStack stack = ItemBlockSponge.withFluid(new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()), new FluidStack(Fluids.WATER, 3000));
        ContainerItemContext ctx = ContainerItemContext.withConstant(stack);
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ctx);
        assertTrue(storage != null, "The soaked sponge is not a fluid container");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx) == 0, "A sponge item was filled");
            long drained = storage.extract(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 5, tx);
            assertTrue(drained == FluidConstants.BUCKET * 3, "Drained " + drained);
        }
        assertTrue(FluidStorage.ITEM.find(new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()), ContainerItemContext.withConstant(new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()))) == null, "A dry sponge exposes a fluid storage");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void creativeSpongeClearsAnyFluid(GameTestHelper helper) {

        pool(helper, Blocks.LAVA);
        TileSponge sponge = placeSponge(helper, new BlockPos(2, 2, 2), TE1710Sponges.SPONGE_CREATIVE.get(), new ItemStack(TE1710Sponges.SPONGE_CREATIVE_ITEM.get()));
        assertTrue(sponge.getFluid().isEmpty(), "The Creative Sponge kept fluid");
        assertTrue(helper.getBlockState(new BlockPos(1, 1, 1)).is(TE1710Sponges.AIR_BARRIER.get()), "The Creative Sponge left lava");
        helper.succeed();
    }

}
