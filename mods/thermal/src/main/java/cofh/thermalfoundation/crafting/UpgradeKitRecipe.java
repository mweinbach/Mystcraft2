package cofh.thermalfoundation.crafting;

import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.12's shapeless upgrade kit recipes ({@code addShapelessUpgradeKitRecipe}) as one special recipe:
 * an {@link IUpgradeableItem} and a kit make the item at the kit's level, keeping everything else on the item. Each
 * block kind decides whether its items may be upgraded this way (1.12's per-block UpgradeKitCrafting option).
 */
public class UpgradeKitRecipe extends CustomRecipe {

    public static final SimpleRecipeSerializer<UpgradeKitRecipe> SERIALIZER = new SimpleRecipeSerializer<>(UpgradeKitRecipe::new);

    public UpgradeKitRecipe(ResourceLocation id) {

        super(id);
    }

    private static ItemStack[] find(CraftingContainer craft) {

        ItemStack target = ItemStack.EMPTY;
        ItemStack kit = ItemStack.EMPTY;
        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof IUpgradeItem && kit.isEmpty()) {
                kit = stack;
            } else if (stack.getItem() instanceof IUpgradeableItem && target.isEmpty()) {
                target = stack;
            } else {
                return null;
            }
        }
        return target.isEmpty() || kit.isEmpty() ? null : new ItemStack[]{target, kit};
    }

    @Override
    public boolean matches(CraftingContainer craft, Level level) {

        return !assemble(craft).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer craft) {

        ItemStack[] found = find(craft);
        if (found == null) {
            return ItemStack.EMPTY;
        }
        return ((IUpgradeableItem) found[0].getItem()).upgradeItem(found[0], found[1]);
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
