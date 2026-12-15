package cofh.thermalexpansion.compat.emi;

import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.util.managers.device.CoolantManager;
import cofh.thermalexpansion.util.managers.device.FactorizerManager;
import cofh.thermalexpansion.util.managers.device.FactorizerManager.FactorizerRecipe;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;

import javax.annotation.Nullable;
import java.util.List;

/**
 * EMI counterpart of Thermal Expansion 1.12's JEI device categories: Factorizer Combine and Split
 * ({@code FactorizerRecipeCategoryCombine}/{@code Split}, on the 1.12 Factorizer background with its slots) and Coolant
 * ({@code CoolantCategory}: each Thermal Mediator coolant with its cooling RF per bucket and its factor). The
 * Factorizer recipes are rebuilt from the client's recipe manager when EMI loads, as the device builds them.
 */
public class TEDevicesEmiPlugin implements EmiPlugin {

    public static final ResourceLocation FACTORIZER_TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/device/factorizer.png");

    public static EmiRecipeCategory combine;
    public static EmiRecipeCategory split;
    public static EmiRecipeCategory coolant;

    @Override
    public void register(EmiRegistry registry) {

        EmiStack factorizer = EmiStack.of(TEDevices.FACTORIZER.get());
        EmiStack heatSink = EmiStack.of(TEDevices.HEAT_SINK.get());
        combine = new EmiRecipeCategory(new ResourceLocation("thermalexpansion", "factorizer_combine"), factorizer);
        split = new EmiRecipeCategory(new ResourceLocation("thermalexpansion", "factorizer_split"), factorizer);
        coolant = new EmiRecipeCategory(new ResourceLocation("thermalexpansion", "coolant"), heatSink);
        registry.addCategory(combine);
        registry.addCategory(split);
        registry.addCategory(coolant);
        registry.addWorkstation(combine, factorizer);
        registry.addWorkstation(split, factorizer);
        registry.addWorkstation(coolant, heatSink);

        if (Minecraft.getInstance().getConnection() != null) {
            FactorizerManager.instance().refresh(Minecraft.getInstance().getConnection().getRecipeManager());
        }
        for (FactorizerRecipe recipe : FactorizerManager.getRecipeList(false)) {
            registry.addRecipe(new FactorizerEmiRecipe(combine, recipe, "combine"));
        }
        for (FactorizerRecipe recipe : FactorizerManager.getRecipeList(true)) {
            registry.addRecipe(new FactorizerEmiRecipe(split, recipe, "split"));
        }
        for (Fluid fluid : CoolantManager.getCoolantFluids()) {
            registry.addRecipe(new CoolantEmiRecipe(fluid));
        }
    }

    static String path(ResourceLocation id) {

        return id.getNamespace() + "/" + id.getPath();
    }

    /** One Factorizer recipe on the 1.12 background (u 26, v 11, 124 x 62), input at (33, 14), output at (105, 14). */
    public static class FactorizerEmiRecipe implements EmiRecipe {

        protected final EmiRecipeCategory category;
        protected final ResourceLocation id;
        protected final EmiStack input;
        protected final EmiStack output;

        public FactorizerEmiRecipe(EmiRecipeCategory category, FactorizerRecipe recipe, String mode) {

            this.category = category;
            this.input = EmiStack.of(recipe.getInput());
            this.output = EmiStack.of(recipe.getOutput());
            this.id = new ResourceLocation("thermalexpansion", "/factorizer/" + mode + "/" + path(Registry.ITEM.getKey(recipe.getInput().getItem())));
        }

        @Override
        public EmiRecipeCategory getCategory() {

            return category;
        }

        @Nullable
        @Override
        public ResourceLocation getId() {

            return id;
        }

        @Override
        public List<EmiIngredient> getInputs() {

            return List.of(input);
        }

        @Override
        public List<EmiStack> getOutputs() {

            return List.of(output);
        }

        @Override
        public int getDisplayWidth() {

            return 124;
        }

        @Override
        public int getDisplayHeight() {

            return 44;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            widgets.addTexture(FACTORIZER_TEXTURE, 0, 0, 124, 44, 26, 11);
            widgets.addSlot(input, 17, 14);
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 50, 15);
            widgets.addSlot(output, 85, 10).large(true).recipeContext(this);
        }

    }

    /** One coolant: the fluid, its cooling RF per 1,000 mB and its factor (1.12 {@code CoolantWrapper}). */
    public static class CoolantEmiRecipe implements EmiRecipe {

        protected final EmiStack fluid;
        protected final int rf;
        protected final int factor;
        protected final ResourceLocation id;

        public CoolantEmiRecipe(Fluid fluid) {

            this.fluid = EmiStack.of(fluid, 81000);
            this.rf = CoolantManager.getCoolantRF(fluid);
            this.factor = CoolantManager.getCoolantFactor(fluid);
            this.id = new ResourceLocation("thermalexpansion", "/coolant/" + path(Registry.FLUID.getKey(fluid)));
        }

        @Override
        public EmiRecipeCategory getCategory() {

            return coolant;
        }

        @Nullable
        @Override
        public ResourceLocation getId() {

            return id;
        }

        @Override
        public List<EmiIngredient> getInputs() {

            return List.of(fluid);
        }

        @Override
        public List<EmiStack> getOutputs() {

            return List.of();
        }

        @Override
        public int getDisplayWidth() {

            return 164;
        }

        @Override
        public int getDisplayHeight() {

            return 40;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            widgets.addTank(fluid, 2, 2, 18, 34, 81000);
            widgets.addText(Component.translatable("info.thermalexpansion.emi.coolant_rf", StringHelper.format(rf)), 28, 8, 0xFF0A76D0, false);
            widgets.addText(Component.translatable("info.thermalexpansion.emi.coolant_factor", factor), 28, 22, 0xFFD0650B, false);
        }

    }

}
