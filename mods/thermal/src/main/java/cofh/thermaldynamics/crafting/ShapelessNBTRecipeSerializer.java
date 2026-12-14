package cofh.thermaldynamics.crafting;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * {@code thermaldynamics:crafting_shapeless_nbt}: a vanilla shapeless recipe whose result may carry an {@code "nbt"}
 * string, as Forge's crafting results could. Used for 1.12's Dense and Vacuum itemduct recipes.
 */
public class ShapelessNBTRecipeSerializer implements RecipeSerializer<ShapelessRecipe> {

    public static final ShapelessNBTRecipeSerializer INSTANCE = new ShapelessNBTRecipeSerializer();

    @Override
    public ShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {

        ShapelessRecipe base = RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json);
        ItemStack result = base.getResultItem().copy();
        JsonObject resultJson = GsonHelper.getAsJsonObject(json, "result");
        if (resultJson.has("nbt")) {
            try {
                result.setTag(TagParser.parseTag(GsonHelper.getAsString(resultJson, "nbt")));
            } catch (CommandSyntaxException e) {
                throw new JsonParseException("Invalid result nbt in " + id + ": " + e.getMessage());
            }
        }
        return new NBTRecipe(id, base.getGroup(), result, base);
    }

    @Override
    public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {

        ShapelessRecipe base = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buffer);
        return new NBTRecipe(id, base.getGroup(), base.getResultItem(), base);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, ShapelessRecipe recipe) {

        RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, recipe);
    }

    public static class NBTRecipe extends ShapelessRecipe {

        NBTRecipe(ResourceLocation id, String group, ItemStack result, ShapelessRecipe base) {

            super(id, group, result, base.getIngredients());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {

            return INSTANCE;
        }

    }

}
