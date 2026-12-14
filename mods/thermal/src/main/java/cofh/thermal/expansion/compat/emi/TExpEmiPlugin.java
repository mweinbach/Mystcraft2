package cofh.thermal.expansion.compat.emi;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.RegistryObject;
import cofh.lib.util.recipes.SerializableRecipe;
import cofh.lib.util.recipes.SerializableRecipeType;
import cofh.thermal.core.compat.emi.TCoreEmiPlugin;
import cofh.thermal.core.util.managers.dynamo.DisenchantmentFuelManager;
import cofh.thermal.core.util.managers.dynamo.GourmandFuelManager;
import cofh.thermal.core.util.managers.dynamo.StirlingFuelManager;
import cofh.thermal.core.util.managers.machine.BottlerRecipeManager;
import cofh.thermal.core.util.managers.machine.BrewerRecipeManager;
import cofh.thermal.core.util.managers.machine.FurnaceRecipeManager;
import cofh.thermal.core.util.recipes.machine.BottlerRecipe;
import cofh.thermal.expansion.compat.emi.dynamo.*;
import cofh.thermal.expansion.compat.emi.machine.*;
import cofh.thermal.lib.compat.emi.EmiIds;
import cofh.thermal.lib.compat.emi.ThermalCatalystEmiRecipe;
import cofh.thermal.lib.compat.emi.ThermalEmiCategory;
import cofh.thermal.lib.compat.emi.ThermalEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalCatalyst;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

import static cofh.core.fluid.PotionFluid.getPotionAsFluid;
import static cofh.lib.util.Constants.BOTTLE_VOLUME;
import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.lib.util.helpers.StringHelper.getTextComponent;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.core.ThermalCore.ITEMS;
import static cofh.thermal.core.init.TCoreRecipeTypes.*;
import static cofh.thermal.lib.common.ThermalIDs.*;

/**
 * EMI counterpart of upstream's {@code TExpJeiPlugin}: every machine, catalyst and dynamo fuel category with the
 * machine or dynamo as its workstation, the converted (vanilla-derived) recipes the machines accept, the bottler's
 * potion recipes (upstream's {@code PotionFluidRecipeManagerPlugin}), and the Sequential Fabricator as a crafting
 * workstation.
 */
public class TExpEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        RecipeManager recipeManager = registry.getRecipeManager();
        EmiIds ids = new EmiIds();

        EmiRecipeCategory furnace = machine(registry, FURNACE_RECIPE, ID_MACHINE_FURNACE);
        add(registry, recipeManager, FURNACE_RECIPE, furnace, FurnaceEmiRecipe::new);
        addConverted(registry, FurnaceRecipeManager.instance().getConvertedRecipes(), furnace, FurnaceEmiRecipe::new, r -> ids.recipe(ID_THERMAL, "furnace", r));

        EmiRecipeCategory sawmill = machine(registry, SAWMILL_RECIPE, ID_MACHINE_SAWMILL);
        add(registry, recipeManager, SAWMILL_RECIPE, sawmill, SawmillEmiRecipe::new);

        EmiRecipeCategory pulverizer = machine(registry, PULVERIZER_RECIPE, ID_MACHINE_PULVERIZER);
        add(registry, recipeManager, PULVERIZER_RECIPE, pulverizer, PulverizerEmiRecipe::new);
        add(registry, recipeManager, PULVERIZER_RECYCLE_RECIPE, pulverizer, PulverizerEmiRecipe::new);

        EmiRecipeCategory smelter = machine(registry, SMELTER_RECIPE, ID_MACHINE_SMELTER);
        add(registry, recipeManager, SMELTER_RECIPE, smelter, SmelterEmiRecipe::new);
        add(registry, recipeManager, SMELTER_RECYCLE_RECIPE, smelter, SmelterEmiRecipe::new);

        EmiRecipeCategory insolator = machine(registry, INSOLATOR_RECIPE, ID_MACHINE_INSOLATOR);
        add(registry, recipeManager, INSOLATOR_RECIPE, insolator, InsolatorEmiRecipe::new);

        EmiRecipeCategory centrifuge = machine(registry, CENTRIFUGE_RECIPE, ID_MACHINE_CENTRIFUGE);
        add(registry, recipeManager, CENTRIFUGE_RECIPE, centrifuge, CentrifugeEmiRecipe::new);

        EmiRecipeCategory press = machine(registry, PRESS_RECIPE, ID_MACHINE_PRESS);
        add(registry, recipeManager, PRESS_RECIPE, press, PressEmiRecipe::new);

        EmiRecipeCategory crucible = machine(registry, CRUCIBLE_RECIPE, ID_MACHINE_CRUCIBLE);
        add(registry, recipeManager, CRUCIBLE_RECIPE, crucible, CrucibleEmiRecipe::new);

        EmiRecipeCategory chiller = machine(registry, CHILLER_RECIPE, ID_MACHINE_CHILLER);
        add(registry, recipeManager, CHILLER_RECIPE, chiller, ChillerEmiRecipe::new);

        EmiRecipeCategory refinery = machine(registry, REFINERY_RECIPE, ID_MACHINE_REFINERY);
        add(registry, recipeManager, REFINERY_RECIPE, refinery, RefineryEmiRecipe::new);

        EmiRecipeCategory pyrolyzer = machine(registry, PYROLYZER_RECIPE, ID_MACHINE_PYROLYZER);
        add(registry, recipeManager, PYROLYZER_RECIPE, pyrolyzer, PyrolyzerEmiRecipe::new);

        EmiRecipeCategory bottler = machine(registry, BOTTLER_RECIPE, ID_MACHINE_BOTTLER);
        add(registry, recipeManager, BOTTLER_RECIPE, bottler, BottlerEmiRecipe::new);
        addConverted(registry, BottlerRecipeManager.instance().getConvertedRecipes(), bottler, BottlerEmiRecipe::new, r -> ids.recipe(ID_THERMAL, "bottler", r));
        addPotionBottling(registry, bottler, ids);

        EmiRecipeCategory brewer = machine(registry, BREWER_RECIPE, ID_MACHINE_BREWER);
        add(registry, recipeManager, BREWER_RECIPE, brewer, BrewerEmiRecipe::new);
        addConverted(registry, BrewerRecipeManager.instance().getConvertedRecipes(), brewer, BrewerEmiRecipe::new, r -> ids.recipe(ID_THERMAL, "brewer", r));

        EmiRecipeCategory crystallizer = machine(registry, CRYSTALLIZER_RECIPE, ID_MACHINE_CRYSTALLIZER);
        add(registry, recipeManager, CRYSTALLIZER_RECIPE, crystallizer, CrystallizerEmiRecipe::new);

        catalyst(registry, recipeManager, PULVERIZER_CATALYST, ID_MACHINE_PULVERIZER, "basalz_powder");
        catalyst(registry, recipeManager, SMELTER_CATALYST, ID_MACHINE_SMELTER, "cinnabar");
        catalyst(registry, recipeManager, INSOLATOR_CATALYST, ID_MACHINE_INSOLATOR, "phytogro");

        EmiRecipeCategory stirling = machine(registry, STIRLING_FUEL, ID_DYNAMO_STIRLING);
        add(registry, recipeManager, STIRLING_FUEL, stirling, StirlingFuelEmiRecipe::new);
        addConverted(registry, StirlingFuelManager.instance().getConvertedFuels(), stirling, StirlingFuelEmiRecipe::new, r -> ids.fuel(ID_THERMAL, "stirling", r));

        EmiRecipeCategory compression = machine(registry, COMPRESSION_FUEL, ID_DYNAMO_COMPRESSION);
        add(registry, recipeManager, COMPRESSION_FUEL, compression, CompressionFuelEmiRecipe::new);

        EmiRecipeCategory magmatic = machine(registry, MAGMATIC_FUEL, ID_DYNAMO_MAGMATIC);
        add(registry, recipeManager, MAGMATIC_FUEL, magmatic, MagmaticFuelEmiRecipe::new);

        EmiRecipeCategory numismatic = machine(registry, NUMISMATIC_FUEL, ID_DYNAMO_NUMISMATIC);
        add(registry, recipeManager, NUMISMATIC_FUEL, numismatic, NumismaticFuelEmiRecipe::new);

        EmiRecipeCategory lapidary = machine(registry, LAPIDARY_FUEL, ID_DYNAMO_LAPIDARY);
        add(registry, recipeManager, LAPIDARY_FUEL, lapidary, LapidaryFuelEmiRecipe::new);

        EmiRecipeCategory disenchantment = machine(registry, DISENCHANTMENT_FUEL, ID_DYNAMO_DISENCHANTMENT);
        add(registry, recipeManager, DISENCHANTMENT_FUEL, disenchantment, DisenchantmentFuelEmiRecipe::new);
        addConverted(registry, DisenchantmentFuelManager.instance().getConvertedFuels(), disenchantment, DisenchantmentFuelEmiRecipe::new, r -> ids.fuel(ID_THERMAL, "disenchantment", r));

        EmiRecipeCategory gourmand = machine(registry, GOURMAND_FUEL, ID_DYNAMO_GOURMAND);
        add(registry, recipeManager, GOURMAND_FUEL, gourmand, GourmandFuelEmiRecipe::new);
        addConverted(registry, GourmandFuelManager.instance().getConvertedFuels(), gourmand, GourmandFuelEmiRecipe::new, r -> ids.fuel(ID_THERMAL, "gourmand", r));

        registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(BLOCKS.get(ID_MACHINE_CRAFTER)));
    }

    // region HELPERS
    private static EmiRecipeCategory machine(EmiRegistry registry, RegistryObject<? extends SerializableRecipeType<?>> type, String machineId) {

        return TCoreEmiPlugin.category(registry, type.getId(), BLOCKS.get(machineId));
    }

    private static <T extends SerializableRecipe> void add(EmiRegistry registry, RecipeManager recipeManager, RegistryObject<SerializableRecipeType<T>> type,
                                                           EmiRecipeCategory category, BiFunction<EmiRecipeCategory, ? super T, ? extends ThermalEmiRecipe<?>> factory) {

        for (T recipe : recipeManager.getAllRecipesFor(type.get())) {
            registry.addRecipe(factory.apply(category, recipe));
        }
    }

    private static <R> void addConverted(EmiRegistry registry, Collection<? extends R> recipes, EmiRecipeCategory category,
                                         BiFunction<EmiRecipeCategory, ? super R, ? extends ThermalEmiRecipe<?>> factory, Function<R, ResourceLocation> id) {

        for (R recipe : recipes) {
            registry.addRecipe(factory.apply(category, recipe).withId(id.apply(recipe)));
        }
    }

    private static <T extends ThermalCatalyst> void catalyst(EmiRegistry registry, RecipeManager recipeManager, RegistryObject<SerializableRecipeType<T>> type, String machineId, String iconId) {

        Block machine = BLOCKS.get(machineId);
        ThermalEmiCategory category = new ThermalEmiCategory(type.getId(), new ItemStack(ITEMS.get(iconId)),
                getTextComponent(machine.getDescriptionId()).append(": ").append(getTextComponent("info.thermal.catalysts")));
        registry.addCategory(category);
        registry.addWorkstation(category, EmiStack.of(machine));
        for (T recipe : recipeManager.getAllRecipesFor(type.get())) {
            registry.addRecipe(new ThermalCatalystEmiRecipe<>(category, recipe));
        }
    }

    /**
     * Upstream's {@code PotionFluidRecipeManagerPlugin}: filling a glass bottle with 250 mB of each potion fluid.
     */
    private static void addPotionBottling(EmiRegistry registry, EmiRecipeCategory bottler, EmiIds ids) {

        for (Potion potion : Registry.POTION) {
            if (potion == null || potion == Potions.WATER || potion == Potions.EMPTY) {
                continue;
            }
            FluidStack fluid = getPotionAsFluid(BOTTLE_VOLUME, potion);
            if (fluid.isEmpty()) {
                continue;
            }
            ItemStack item = new ItemStack(Items.POTION);
            item.setTag(fluid.getTag().copy());
            ResourceLocation potionId = Registry.POTION.getKey(potion);
            BottlerRecipe recipe = new BottlerRecipe(new ResourceLocation(ID_THERMAL, "bottler_potion/" + potionId.getNamespace() + "/" + potionId.getPath()),
                    BottlerRecipeManager.instance().getDefaultEnergy(), 0.0F,
                    List.of(Ingredient.of(Items.GLASS_BOTTLE)),
                    List.of(FluidIngredient.of(fluid).setAmount(BOTTLE_VOLUME)),
                    List.of(item),
                    List.of(1.0F),
                    List.of());
            registry.addRecipe(new BottlerEmiRecipe(bottler, recipe).withId(ids.recipe(ID_THERMAL, "bottler_potion", recipe)));
        }
    }
    // endregion
}
