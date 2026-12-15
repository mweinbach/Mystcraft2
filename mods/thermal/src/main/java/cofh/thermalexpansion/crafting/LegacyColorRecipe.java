package cofh.thermalexpansion.crafting;

import cofh.thermalexpansion.item.ItemLegacyMulti;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * CoFH Core 1.12's {@code ShapelessColorRecipe} and {@code ShapelessColorRemoveRecipe} for the Thermal Expansion 1.12
 * tools: a colourable item with one dye takes its colour (a two-colour item - the Satchel - colours its first layer
 * when the dye comes before it in the grid and its second layer otherwise; two dyes colour both), and the item alone
 * loses its colours.
 */
public class LegacyColorRecipe extends CustomRecipe {

    public static final SimpleRecipeSerializer<LegacyColorRecipe> SERIALIZER = new SimpleRecipeSerializer<>(LegacyColorRecipe::new);

    public LegacyColorRecipe(ResourceLocation id) {

        super(id);
    }

    @Override
    public boolean matches(CraftingContainer craft, Level level) {

        return !assemble(craft).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer craft) {

        ItemStack item = ItemStack.EMPTY;
        int itemIndex = -1;
        ItemStack dye0 = ItemStack.EMPTY;
        ItemStack dye1 = ItemStack.EMPTY;
        int dyeIndex = -1;
        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof DyeItem) {
                if (dye0.isEmpty()) {
                    dye0 = stack;
                    dyeIndex = i;
                } else if (dye1.isEmpty()) {
                    dye1 = stack;
                } else {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof ItemLegacyMulti && item.isEmpty()) {
                item = stack;
                itemIndex = i;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (item.isEmpty() || cofh.thermalexpansion.block.Levels.isCreative(item) || item.getTag() != null && item.getTag().getBoolean("Void")) {
            // 1.12 added colour recipes for the Basic .. Resonant variants only.
            return ItemStack.EMPTY;
        }
        ItemLegacyMulti colorable = (ItemLegacyMulti) item.getItem();
        ItemStack output = item.copy();
        output.setCount(1);
        if (dye0.isEmpty()) {
            if (!ItemLegacyMulti.hasColor(item, 0) && !ItemLegacyMulti.hasColor(item, 1)) {
                return ItemStack.EMPTY;
            }
            ItemLegacyMulti.removeColors(output);
            return output;
        }
        if (!dye1.isEmpty() && colorable.getMaxColors() < 2) {
            return ItemStack.EMPTY;
        }
        int color0 = ((DyeItem) dye0.getItem()).getDyeColor().getFireworkColor();
        if (dye1.isEmpty()) {
            ItemLegacyMulti.setColor(output, color0, colorable.getMaxColors() > 1 && dyeIndex > itemIndex ? 1 : 0);
        } else {
            ItemLegacyMulti.setColor(output, color0, 0);
            ItemLegacyMulti.setColor(output, ((DyeItem) dye1.getItem()).getDyeColor().getFireworkColor(), 1);
        }
        return output;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {

        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {

        return SERIALIZER;
    }

}
