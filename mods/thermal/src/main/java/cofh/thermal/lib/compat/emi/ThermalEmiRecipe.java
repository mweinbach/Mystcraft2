package cofh.thermal.lib.compat.emi;

import cofh.core.util.helpers.FluidHelper;
import cofh.core.util.helpers.RenderHelper;
import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.StringHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static cofh.lib.util.Constants.BASE_CHANCE;
import static cofh.lib.util.Constants.BUCKET_VOLUME;
import static cofh.lib.util.helpers.StringHelper.getTextComponent;
import static cofh.lib.util.helpers.StringHelper.localize;
import static cofh.thermal.core.config.ThermalClientConfig.jeiBucketTanks;

/**
 * Base of the Thermal EMI recipes. Each subclass mirrors one of upstream's JEI categories: it fills
 * {@link #inputs}, {@link #catalysts} and {@link #outputs} in its constructor and lays out the same background, slots,
 * tanks and animations in {@link #addWidgets}.
 * <p>
 * Coordinates passed to the helpers are upstream's JEI coordinates: a JEI ingredient sits where EMI draws the inside
 * of an 18x18 slot, so slots and tanks are placed one pixel up and left of them.
 */
public abstract class ThermalEmiRecipe<T extends Recipe<?>> implements EmiRecipe {

    /**
     * JEI's {@code IDrawableAnimated.StartDirection}.
     */
    public enum Direction {
        TOP, BOTTOM, LEFT, RIGHT
    }

    protected final EmiRecipeCategory category;
    protected final T recipe;
    @Nullable
    protected ResourceLocation id;
    protected final int width;
    protected final int height;

    protected final List<EmiIngredient> inputs = new ArrayList<>();
    protected final List<EmiIngredient> catalysts = new ArrayList<>();
    protected final List<EmiStack> outputs = new ArrayList<>();

    protected ThermalEmiRecipe(EmiRecipeCategory category, T recipe, int width, int height) {

        this.category = category;
        this.recipe = recipe;
        this.id = recipe.getId();
        this.width = width;
        this.height = height;
    }

    /**
     * Marks a recipe that is not in the recipe manager (converted vanilla recipes, potion recipes) with an EMI
     * synthetic id ({@code namespace:/kind/path}), so it cannot clash with a datapack recipe.
     */
    public ThermalEmiRecipe<T> synthetic(String kind) {

        if (id != null) {
            id = new ResourceLocation(id.getNamespace(), "/" + kind + "/" + id.getPath());
        }
        return this;
    }

    // region EmiRecipe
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

        return inputs;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {

        return catalysts;
    }

    @Override
    public List<EmiStack> getOutputs() {

        return outputs;
    }

    @Override
    public int getDisplayWidth() {

        return width;
    }

    @Override
    public int getDisplayHeight() {

        return height;
    }

    @Nullable
    @Override
    public Recipe<?> getBackingRecipe() {

        return recipe;
    }
    // endregion

    // region INGREDIENTS
    public static EmiIngredient ingredient(@Nullable Ingredient ingredient) {

        return ingredient == null ? EmiStack.EMPTY : EmiIngredient.of(ingredient);
    }

    public static EmiStack stack(ItemStack stack) {

        return EmiStack.of(stack);
    }

    public static EmiStack fluid(FluidStack stack) {

        if (stack == null || stack.isEmpty()) {
            return EmiStack.EMPTY;
        }
        return EmiStack.of(stack.getFluid(), stack.hasTag() ? stack.getTag().copy() : null, FluidStack.toDroplets(stack.getAmount()));
    }

    public static EmiIngredient fluid(@Nullable FluidIngredient ingredient) {

        if (ingredient == null) {
            return EmiStack.EMPTY;
        }
        return EmiIngredient.of(Arrays.stream(ingredient.getFluids()).map(ThermalEmiRecipe::fluid).filter(s -> !s.isEmpty()).toList());
    }

    public static EmiIngredient stacks(List<ItemStack> stacks) {

        return EmiIngredient.of(stacks.stream().map(EmiStack::of).toList());
    }

    /**
     * Upstream shows item outputs whose chance is above 100% with the guaranteed count.
     */
    public static ItemStack displayedOutput(ItemStack output, float chance) {

        ItemStack stack = output.copy();
        if (chance > 1.0F) {
            stack.setCount((int) chance);
        }
        return stack;
    }

    @Nullable
    public static FluidStack firstFluid(List<FluidIngredient> fluids) {

        if (fluids.isEmpty()) {
            return null;
        }
        FluidStack[] stacks = fluids.get(0).getFluids();
        return stacks.length == 0 ? null : stacks[0];
    }
    // endregion

    // region TOOLTIPS (upstream TCoreJeiPlugin)
    public static List<Component> catalystTooltip() {

        return List.of(getTextComponent("info.cofh.optional_catalyst"));
    }

    public static List<Component> defaultOutputTooltip(float baseChance) {

        return catalyzedOutputTooltip(baseChance, true);
    }

    public static List<Component> catalyzedOutputTooltip(float baseChance, boolean catalyzable) {

        List<Component> tooltip = new ArrayList<>();
        float chance = Math.abs(baseChance);
        if (chance < BASE_CHANCE) {
            tooltip.add(getTextComponent("info.cofh.chance").append(": " + (int) (100 * chance) + "%"));
        } else {
            chance -= (int) chance;
            if (chance > 0) {
                tooltip.add(getTextComponent("info.cofh.chance_additional").append(": " + (int) (100 * chance) + "%"));
            }
        }
        if (catalyzable && baseChance >= 0) {
            tooltip.add(getTextComponent("info.cofh.boostable").withStyle(ChatFormatting.GOLD));
        }
        return tooltip;
    }

    public static List<Component> defaultFluidTooltip(@Nullable FluidStack fluid) {

        List<Component> tooltip = new ArrayList<>();
        if (fluid != null && FluidHelper.hasPotionTag(fluid)) {
            FluidHelper.addPotionTooltipStrings(fluid, tooltip);
        }
        return tooltip;
    }

    public static int tankSize(int size) {

        return jeiBucketTanks.get() ? BUCKET_VOLUME : size;
    }

    public static Component energyTooltip(int energy) {

        return getTextComponent("info.cofh.energy").append(": " + StringHelper.format(energy) + " " + localize("info.cofh.unit_rf"));
    }
    // endregion

    // region WIDGETS
    protected static SlotWidget withTooltip(SlotWidget slot, List<Component> tooltip) {

        for (Component line : tooltip) {
            slot.appendTooltip(line);
        }
        return slot;
    }

    /**
     * A JEI {@code drawableBuilder(texture, u, v, width, height).addPadding(0, 0, padLeft, ...)} background.
     */
    protected void background(WidgetHolder widgets, ResourceLocation texture, int u, int v, int bgWidth, int bgHeight, int padLeft) {

        widgets.addTexture(texture, padLeft, 0, bgWidth, bgHeight, u, v);
    }

    protected SlotWidget slot(WidgetHolder widgets, EmiIngredient ingredient, int x, int y) {

        return widgets.addSlot(ingredient, x - 1, y - 1).drawBack(false);
    }

    protected SlotWidget catalystSlot(WidgetHolder widgets, int x, int y) {

        SlotWidget slot = slot(widgets, catalysts.isEmpty() ? EmiStack.EMPTY : catalysts.get(0), x, y);
        if (!catalysts.isEmpty()) {
            withTooltip(slot, catalystTooltip());
        }
        return slot;
    }

    protected SlotWidget outputSlot(WidgetHolder widgets, EmiIngredient output, int x, int y, List<Component> tooltip) {

        return withTooltip(slot(widgets, output, x, y).recipeContext(this), tooltip);
    }

    /**
     * A JEI fluid slot at ({@code x}, {@code y}) of {@code tankWidth} x {@code tankHeight}.
     */
    protected SlotWidget tank(WidgetHolder widgets, EmiIngredient fluid, int x, int y, int tankWidth, int tankHeight, int capacity, boolean output, @Nullable FluidStack tooltipFluid) {

        SlotWidget tank = widgets.addTank(fluid, x - 1, y - 1, tankWidth + 2, tankHeight + 2, (int) FluidStack.toDroplets(capacity)).drawBack(false);
        if (output) {
            tank.recipeContext(this);
        }
        withTooltip(tank, defaultFluidTooltip(tooltipFluid));
        return tank;
    }

    /**
     * The tank's graduations, drawn over the fluid unless tanks are shown as one bucket (upstream's {@code tankOverlay}).
     */
    protected void tankOverlay(WidgetHolder widgets, int type, int x, int y) {

        if (!jeiBucketTanks.get()) {
            widgets.addTexture(Drawables.getTankOverlay(type), x, y);
        }
    }

    protected void drawable(WidgetHolder widgets, EmiTexture texture, int x, int y) {

        widgets.addTexture(texture, x, y);
    }

    /**
     * A JEI {@code createAnimatedDrawable(texture, ticks, direction, inverted)}: not inverted, the texture is revealed
     * starting from {@code direction}; inverted, it starts full and disappears starting from {@code direction}.
     */
    protected void animated(WidgetHolder widgets, EmiTexture texture, int x, int y, int ticks, Direction direction, boolean inverted) {

        boolean horizontal = direction == Direction.LEFT || direction == Direction.RIGHT;
        boolean fromEnd = direction == Direction.RIGHT || direction == Direction.BOTTOM;
        boolean endToStart = inverted != fromEnd;
        widgets.addAnimatedTexture(texture, x, y, ticks * 50, horizontal, endToStart, inverted);
    }

    /**
     * Upstream's {@code RenderHelper.drawFluid} of a 24x16 progress arrow filled with the fluid.
     */
    protected void fluidFill(WidgetHolder widgets, int x, int y, FluidStack fluid, int fillWidth, int fillHeight) {

        widgets.addDrawable(x, y, fillWidth, fillHeight, (matrices, mouseX, mouseY, delta) -> {
            RenderHelper.drawFluid(matrices, 0, 0, fluid, fillWidth, fillHeight);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        });
    }

    /**
     * The machine progress arrow: filled with the recipe's fluid when there is one, as upstream's categories draw it.
     */
    protected void progress(WidgetHolder widgets, int type, int x, int y, @Nullable FluidStack fluid) {

        drawable(widgets, Drawables.getProgress(type), x, y);
        if (fluid != null && !fluid.isEmpty()) {
            fluidFill(widgets, x, y, fluid, 24, 16);
            drawable(widgets, Drawables.getProgressFill(fluidOutline(type)), x, y);
            animated(widgets, Drawables.getProgress(fluidOutline(type)), x, y, 200, Direction.LEFT, true);
        } else {
            animated(widgets, Drawables.getProgressFill(type), x, y, 200, Direction.LEFT, false);
        }
    }

    /**
     * Upstream draws fluid arrows with {@code PROGRESS_ARROW_FLUID} for arrows and {@code PROGRESS_DROP} for drops.
     */
    private static int fluidOutline(int type) {

        return type == Drawables.PROGRESS_ARROW ? Drawables.PROGRESS_ARROW_FLUID : type;
    }

    /**
     * The energy bar with its RF tooltip. Machines drain it from the top; dynamos fill it from the bottom.
     */
    protected void energy(WidgetHolder widgets, int x, int y, int energy, Direction direction, boolean inverted) {

        drawable(widgets, Drawables.getEnergyEmpty(), x, y);
        animated(widgets, Drawables.getEnergyFill(), x, y, 400, direction, inverted);
        // Upstream's tooltip area excludes the bar's one-pixel border.
        widgets.addTooltipText(List.of(energyTooltip(energy)), x + 1, y + 1, 12, 40);
    }

    protected void speed(WidgetHolder widgets, int scale, int x, int y) {

        drawable(widgets, Drawables.getScale(scale), x, y);
        animated(widgets, Drawables.getScaleFill(scale), x, y, 400, Direction.TOP, true);
    }
    // endregion
}
