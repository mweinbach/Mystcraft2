package cofh.thermal.core.compat.emi.device;

import cofh.lib.fluid.FluidStack;
import cofh.thermal.core.client.gui.device.DeviceRockGenScreen;
import cofh.thermal.core.util.recipes.device.RockGenMapping;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

import static cofh.lib.util.Constants.BUCKET_VOLUME;

/**
 * Upstream's JEI {@code RockGenCategory}: lava, the block or fluid beside it and the block below make the result.
 */
public class RockGenEmiRecipe extends ThermalEmiRecipe<RockGenMapping> {

    protected static final FluidStack LAVA_FLUID = new FluidStack(Fluids.LAVA, BUCKET_VOLUME);

    protected final EmiIngredient lava;
    protected final EmiIngredient adjacent;
    protected final EmiIngredient below;

    public RockGenEmiRecipe(EmiRecipeCategory category, RockGenMapping recipe) {

        super(category, recipe, 164, 62);
        lava = fluid(LAVA_FLUID);
        adjacent = blockOrFluid(recipe.getAdjacent());
        below = blockOrFluid(recipe.getBelow());

        inputs.add(lava);
        if (!adjacent.isEmpty()) {
            inputs.add(adjacent);
        }
        if (!below.isEmpty()) {
            inputs.add(below);
        }
        outputs.add(stack(recipe.getResult()));
    }

    protected static EmiIngredient blockOrFluid(Block block) {

        if (block instanceof LiquidBlock liquidBlock) {
            return fluid(new FluidStack(liquidBlock.getFluidState(liquidBlock.defaultBlockState()).getType(), BUCKET_VOLUME));
        }
        if (block == Blocks.AIR) {
            return EmiStack.EMPTY;
        }
        return stack(new ItemStack(block));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, DeviceRockGenScreen.TEXTURE, 26, 11, 140, 62, 16);
        if (recipe.getBelow() != Blocks.AIR) {
            drawable(widgets, Drawables.getSlot(Drawables.SLOT), 33, 33);
        }
        fluidFill(widgets, 74, 24, LAVA_FLUID, 24, 16);
        drawable(widgets, Drawables.getProgressFill(Drawables.PROGRESS_ARROW_FLUID), 74, 24);
        animated(widgets, Drawables.getProgress(Drawables.PROGRESS_ARROW_FLUID), 74, 24, 40, Direction.LEFT, true);

        tank(widgets, lava, 23, 13, 16, 16, BUCKET_VOLUME, false, null);
        outputSlot(widgets, outputs.get(0), 115, 24, List.of());
        place(widgets, adjacent, 45, 13);
        place(widgets, below, 34, 34);
    }

    private void place(WidgetHolder widgets, EmiIngredient ingredient, int x, int y) {

        if (ingredient.isEmpty()) {
            return;
        }
        if (ingredient.getEmiStacks().get(0).getKey() instanceof Fluid) {
            tank(widgets, ingredient, x, y, 16, 16, BUCKET_VOLUME, false, null);
        } else {
            slot(widgets, ingredient, x, y);
        }
    }

}
