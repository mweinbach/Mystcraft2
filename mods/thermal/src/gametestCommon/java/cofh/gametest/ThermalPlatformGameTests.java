package cofh.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/**
 * Server checks for the Fabric replacements of Forge platform hooks the Thermal modules relied on.
 */
public class ThermalPlatformGameTests implements FabricGameTest {

    private static ResourceLocation id(String path) {

        return new ResourceLocation(path);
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

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
