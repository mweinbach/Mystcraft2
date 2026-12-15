package cofh.thermalfoundation.crafting;

import cofh.lib.api.upgrade.IUpgradeableItem;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * CoFH Core 1.12's {@code ShapedUpgradeRecipe} (Thermal Expansion's "classic" upgrade recipes, e.g. a Basic Energy
 * Cell surrounded by Invar makes a Hardened one): a shaped recipe whose result copies the leveled item in the grid
 * (energy, fluid, settings) and gives it the recipe's level.
 */
public class ShapedUpgradeRecipe extends ShapedRecipe {

    public static final Serializer SERIALIZER = new Serializer();

    private final int level;
    /** Level the leveled ingredient must have (1.12 named a cell of one level), or -1 for any. */
    private final int from;

    public ShapedUpgradeRecipe(ShapedRecipe base, int level, int from) {

        super(base.getId(), base.getGroup(), base.getWidth(), base.getHeight(), base.getIngredients(), leveled(base.getResultItem(), level));
        this.level = level;
        this.from = from;
    }

    @Override
    public boolean matches(CraftingContainer craft, net.minecraft.world.level.Level world) {

        if (!super.matches(craft, world)) {
            return false;
        }
        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.getItem() instanceof IUpgradeableItem item && stack.getItem() == getResultItem().getItem()) {
                return !item.isItemCreative(stack) && (from < 0 || item.getItemLevel(stack) == from);
            }
        }
        return true;
    }

    private static ItemStack leveled(ItemStack result, int level) {

        ItemStack stack = result.copy();
        if (stack.getItem() instanceof IUpgradeableItem item) {
            item.setItemLevel(stack, level, false);
        }
        return stack;
    }

    @Override
    public ItemStack assemble(CraftingContainer craft) {

        for (int i = 0; i < craft.getContainerSize(); i++) {
            ItemStack stack = craft.getItem(i);
            if (stack.getItem() instanceof IUpgradeableItem item && stack.getItem() == getResultItem().getItem()) {
                ItemStack out = stack.copy();
                out.setCount(getResultItem().getCount());
                item.setItemLevel(out, level, false);
                return out;
            }
        }
        return super.assemble(craft);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {

        return SERIALIZER;
    }

    public static class Serializer implements RecipeSerializer<ShapedUpgradeRecipe> {

        @Override
        public ShapedUpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            // Key entries may carry "nbt" (e.g. the level of the leveled ingredient) for recipe viewers; matching
            // still checks the level through "from".
            com.google.gson.JsonObject key = GsonHelper.getAsJsonObject(json, "key");
            com.google.gson.JsonArray pattern = GsonHelper.getAsJsonArray(json, "pattern");
            net.minecraft.core.NonNullList<net.minecraft.world.item.crafting.Ingredient> ingredients = base.getIngredients();
            for (int y = 0; y < pattern.size(); y++) {
                String row = pattern.get(y).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String c = String.valueOf(row.charAt(x));
                    if (key.has(c) && key.get(c).isJsonObject() && key.getAsJsonObject(c).has("nbt")) {
                        ingredients.set(y * base.getWidth() + x, net.minecraft.world.item.crafting.Ingredient.of(cofh.lib.util.crafting.CraftingHelper.getItemStack(key.getAsJsonObject(c), true)));
                    }
                }
            }
            // The result may carry NBT (e.g. 1.12's Void Satchel variant), which vanilla's shaped result ignores.
            ItemStack result = cofh.lib.util.crafting.CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true);
            base = new ShapedRecipe(id, base.getGroup(), base.getWidth(), base.getHeight(), ingredients, result);
            return new ShapedUpgradeRecipe(base, GsonHelper.getAsInt(json, "level"), GsonHelper.getAsInt(json, "from", -1));
        }

        @Override
        public ShapedUpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            return new ShapedUpgradeRecipe(base, buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ShapedUpgradeRecipe recipe) {

            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeVarInt(recipe.level);
            buf.writeVarInt(recipe.from);
        }

    }

}
