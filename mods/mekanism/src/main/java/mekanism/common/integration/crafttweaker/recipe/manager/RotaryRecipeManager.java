package mekanism.common.integration.crafttweaker.recipe.manager;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import mekanism.api.recipes.RotaryRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.common.integration.crafttweaker.CrTConstants;
import mekanism.common.integration.crafttweaker.CrTUtils;
import mekanism.common.integration.crafttweaker.chemical.ICrTChemicalStack.ICrTGasStack;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.impl.RotaryIRecipe;
import net.minecraft.resources.ResourceLocation;
import org.openzen.zencode.java.ZenCodeType;

@ZenRegister
@ZenCodeType.Name(CrTConstants.CLASS_RECIPE_MANAGER_ROTARY)
public class RotaryRecipeManager extends MekanismRecipeManager<RotaryRecipe> {

    public static final RotaryRecipeManager INSTANCE = new RotaryRecipeManager();

    private RotaryRecipeManager() {
        super(MekanismRecipeType.ROTARY);
    }

    /**
     * Adds a rotary recipe that converts a fluid into a gas. Rotary Condensers set to Decondensentrating can process this recipe type.
     *
     * @param name       Name of the new recipe.
     * @param fluidInput {@link FluidStackIngredient} representing the input of the recipe.
     * @param gasOutput  {@link ICrTGasStack} representing the output of the recipe.
     *
     * @apiNote It is recommended to use {@link #addRecipe(String, FluidStackIngredient, GasStackIngredient, ICrTGasStack, IFluidStack)} over this method in combination
     * with {@link #addRecipe(String, GasStackIngredient, IFluidStack)} if the conversion will be possible in both directions.
     */
    @ZenCodeType.Method
    public void addRecipe(String name, FluidStackIngredient fluidInput, ICrTGasStack gasOutput) {
        addRecipe(makeRecipe(getAndValidateName(name), fluidInput, gasOutput));
    }

    /**
     * Creates a rotary recipe that converts a fluid into a gas.
     *
     * @param id         Name of the new recipe.
     * @param fluidInput {@link FluidStackIngredient} representing the input of the recipe.
     * @param gasOutput  {@link ICrTGasStack} representing the output of the recipe. Will be validated as not empty.
     */
    public final RotaryRecipe makeRecipe(ResourceLocation id, FluidStackIngredient fluidInput, ICrTGasStack gasOutput) {
        return new RotaryIRecipe(id, fluidInput, getAndValidateNotEmpty(gasOutput));
    }

    @Override
    protected ActionAddMekanismRecipe getAction(RotaryRecipe recipe) {
        return new ActionAddMekanismRecipe(recipe) {
            @Override
            protected String describeOutputs() {
                StringBuilder builder = new StringBuilder();
                if (recipe.hasFluidToGas()) {
                    builder.append(CrTUtils.describeOutputs(recipe.getGasOutputDefinition()))
                          .append(" for fluid to gas");
                }
                return builder.toString();
            }
        };
    }
}