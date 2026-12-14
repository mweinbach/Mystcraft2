package cofh.thermaldynamics.compat.emi;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.init.TDConfig;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.init.TDProps;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * EMI counterpart of 1.12's {@code JEIPluginTD}:
 * <ul>
 * <li>the Covers category ({@code CoverRecipeCategory}/{@code CoverRecipeWrapper}): a Structuralduct and a block make
 * six covers, for every valid cover block, with the crafting table as workstation. Its recipes are generated when EMI
 * asks for them ({@code addDeferredRecipes}) and only while the {@code Attachment.Cover.Recipe} option is on;</li>
 * <li>cover subtypes ({@code registerItemSubtypes}): covers are told apart by their block, and with the
 * {@code Interface.CoversInEmi} client option off (1.12's {@code CoversInJEI}, default off) only the stone cover is
 * listed;</li>
 * <li>new: dense and vacuum item ducts are told apart by their {@code DenseType} and listed after their duct, and
 * every duct and attachment has an information page ({@link TDEmiInfo}).</li>
 * </ul>
 * The shaped, shapeless, NBT-result and Fluid Encapsulator recipes are shown by EMI's own crafting plugin and
 * Thermal Expansion's EMI plugin.
 */
public class TDEmiPlugin implements EmiPlugin {

    public static final ResourceLocation COVERS_ID = new ResourceLocation(ThermalDynamics.MOD_ID, "covers");
    private static EmiRecipeCategory covers;

    /** The Cover Crafting category (made on first use: its icon needs Thermal Dynamics' items). */
    public static EmiRecipeCategory covers() {

        if (covers == null) {
            covers = new EmiRecipeCategory(COVERS_ID, EmiStack.of(CoverHelper.getCoverStack(Blocks.STONE)));
        }
        return covers;
    }

    @Override
    public void register(EmiRegistry registry) {

        registry.addCategory(covers());
        registry.addWorkstation(covers(), EmiStack.of(Blocks.CRAFTING_TABLE));

        registerComparisons(registry);
        registerStacks(registry);

        if (TDConfig.enableCoverRecipes) {
            registry.addDeferredRecipes(TDEmiPlugin::addCoverRecipes);
        }
        for (TDEmiInfo.Page page : TDEmiInfo.pages()) {
            registry.addRecipe(infoRecipe(page));
        }
    }

    // region COMPARISONS AND STACKS
    static void registerComparisons(EmiRegistry registry) {

        // 1.12: registerSubtypeInterpreter(itemCover, "thermaldynamics:cover|<block>").
        registry.setDefaultComparison(EmiStack.of(TDItems.itemCover), Comparison.compareData(stack -> TDEmiInfo.coverKey(stack.getItemStack())));
        Comparison denseType = Comparison.compareData(stack -> TDEmiInfo.denseKey(stack.getItemStack()));
        for (Duct duct : TDDucts.getSortedDucts()) {
            if (duct instanceof DuctItem) {
                registry.setDefaultComparison(EmiStack.of(duct.getItemStack()), denseType);
            }
        }
    }

    static void registerStacks(EmiRegistry registry) {

        // EMI lists an item's creative stack, which for covers is a cover of nothing; list real covers instead.
        // (Removals apply to every stack when EMI bakes its index, so only covers without a block are removed.)
        registry.removeEmiStacks(stack -> stack.getItemStack().is(TDItems.itemCover) && TDEmiInfo.coverKey(stack.getItemStack()).isEmpty());
        if (TDProps.showCoversInEmi) {
            for (ItemStack cover : TDEmiInfo.coverStacks()) {
                registry.addEmiStack(EmiStack.of(cover));
            }
        } else {
            registry.addEmiStack(EmiStack.of(CoverHelper.getCoverStack(Blocks.STONE)));
        }
        for (Duct duct : TDDucts.getSortedDucts()) {
            if (duct instanceof DuctItem item) {
                Item ductItem = item.getItemStack().getItem();
                registry.addEmiStackAfter(EmiStack.of(item.getDenseItemStack()), s -> isDuct(s, ductItem, 0));
                registry.addEmiStackAfter(EmiStack.of(item.getVacuumItemStack()), s -> isDuct(s, ductItem, DuctItem.PATHWEIGHT_DENSE));
            }
        }
    }
    // endregion

    // region COVERS
    static void addCoverRecipes(Consumer<EmiRecipe> consumer) {

        EmiStack structure = EmiStack.of(TDDucts.structure.getItemStack());
        for (Block block : TDEmiInfo.coverBlocks()) {
            consumer.accept(new CoverRecipe(block, structure));
        }
    }

    /** One cover recipe: the block and a Structuralduct (shapeless) make six covers of the block. */
    public static class CoverRecipe extends EmiCraftingRecipe {

        public CoverRecipe(Block block, EmiStack structure) {

            super(List.of(EmiStack.of(block), structure), EmiStack.of(cover(block)), new ResourceLocation(ThermalDynamics.MOD_ID, "/covers/" + Registry.BLOCK.getKey(block).toString().replace(':', '/')), true);
        }

        private static ItemStack cover(Block block) {

            ItemStack cover = CoverHelper.getCoverStack(block);
            cover.setCount(6);
            return cover;
        }

        @Override
        public EmiRecipeCategory getCategory() {

            return covers();
        }

    }
    // endregion

    static EmiRecipe infoRecipe(TDEmiInfo.Page page) {

        List<EmiIngredient> stacks = new ArrayList<>();
        for (ItemStack stack : page.stacks()) {
            stacks.add(EmiStack.of(stack));
        }
        // EMI draws information text in black, so the tooltip colours are dropped.
        List<Component> text = new ArrayList<>();
        for (Component line : page.text()) {
            text.add(Component.literal(line.getString()));
        }
        return new EmiInfoRecipe(stacks, text, page.id());
    }

    private static boolean isDuct(EmiStack stack, Item item, int pathWeight) {

        ItemStack itemStack = stack.getItemStack();
        return itemStack.is(item) && DuctItem.getPathWeightType(itemStack) == pathWeight;
    }

}
