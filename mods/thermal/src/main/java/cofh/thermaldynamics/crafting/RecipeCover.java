package cofh.thermaldynamics.crafting;

import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.init.TDItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * 1.12's {@code RecipeCover}: a Structuralduct and a block make six covers of that block; an invalid cover becomes a
 * stone cover.
 */
public class RecipeCover extends CustomRecipe {

    public static final SimpleRecipeSerializer<RecipeCover> SERIALIZER = new SimpleRecipeSerializer<>(RecipeCover::new);

    public RecipeCover(ResourceLocation id) {

        super(id);
    }

    private static boolean isStructure(ItemStack stack) {

        return TDDucts.structure != null && stack.is(TDDucts.structure.getItemStack().getItem());
    }

    private static boolean isInvalidCover(ItemStack stack) {

        return TDItems.itemCover != null && stack.is(TDItems.itemCover) && CoverHelper.getCoverItemStack(stack).isEmpty();
    }

    @Override
    public boolean matches(CraftingContainer craft, Level level) {

        if (!cofh.thermaldynamics.init.TDConfig.enableCoverRecipes) {
            return false;
        }

        boolean a = false;
        boolean b = false;
        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isStructure(stack)) {
                if (a) {
                    return false;
                }
                a = true;
            } else {
                if (isInvalidCover(stack)) {
                    return true;
                }
                if (!CoverHelper.isValid(stack) || b) {
                    return false;
                }
                b = true;
            }
        }
        return a && b;
    }

    @Override
    public ItemStack assemble(CraftingContainer craft) {

        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isInvalidCover(stack)) {
                return CoverHelper.getCoverStack(Blocks.STONE);
            }
            if (!isStructure(stack)) {
                ItemStack cover = CoverHelper.getCoverStack(stack);
                cover.setCount(6);
                return cover;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {

        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {

        return SERIALIZER;
    }

}
