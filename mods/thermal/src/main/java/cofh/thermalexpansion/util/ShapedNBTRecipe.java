package cofh.thermalexpansion.util;

import cofh.lib.util.crafting.CraftingHelper;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import javax.annotation.Nullable;

/**
 * {@code thermalexpansion:crafting_shaped_nbt}: a vanilla shaped recipe whose result may carry an {@code "nbt"} tag
 * (Forge read it, vanilla Fabric does not) and which may copy the tag of one ingredient onto the result
 * ({@code "copy_nbt": "<key>"}, as 1.7.10's {@code RecipeUpgrade} kept a Machinist's Workbench's contents when it
 * was upgraded). Used by the Thermal Expansion 1.7.10 recipes; EMI shows it as a normal shaped recipe.
 */
public class ShapedNBTRecipe extends ShapedRecipe {

    @Nullable
    protected final Ingredient copyFrom;

    public ShapedNBTRecipe(ShapedRecipe base, ItemStack result, @Nullable Ingredient copyFrom) {

        super(base.getId(), base.getGroup(), base.getWidth(), base.getHeight(), base.getIngredients(), result);
        this.copyFrom = copyFrom;
    }

    @Override
    public ItemStack assemble(CraftingContainer container) {

        ItemStack result = super.assemble(container);
        if (copyFrom != null) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty() && copyFrom.test(stack) && stack.getTag() != null) {
                    CompoundTag tag = stack.getTag().copy();
                    if (result.getTag() != null) {
                        tag.merge(result.getTag());
                    }
                    result.setTag(tag);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {

        return Serializer.INSTANCE;
    }

    public static class Serializer implements RecipeSerializer<ShapedNBTRecipe> {

        public static final Serializer INSTANCE = new Serializer();

        @Override
        public ShapedNBTRecipe fromJson(ResourceLocation id, JsonObject json) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true);
            Ingredient copy = null;
            if (json.has("copy_nbt")) {
                String key = GsonHelper.getAsString(json, "copy_nbt");
                copy = Ingredient.fromJson(GsonHelper.getAsJsonObject(GsonHelper.getAsJsonObject(json, "key"), key));
            }
            return new ShapedNBTRecipe(base, result, copy);
        }

        @Override
        public ShapedNBTRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer);
            Ingredient copy = buffer.readBoolean() ? Ingredient.fromNetwork(buffer) : null;
            return new ShapedNBTRecipe(base, base.getResultItem(), copy);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ShapedNBTRecipe recipe) {

            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
            buffer.writeBoolean(recipe.copyFrom != null);
            if (recipe.copyFrom != null) {
                recipe.copyFrom.toNetwork(buffer);
            }
        }

    }

}
