package cofh.lib.util.crafting;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

/**
 * An ingredient that needs a stack of at least {@code count} items. Built by RecipeJsonUtils; use {@link #toVanilla()}
 * where an {@link Ingredient} is expected.
 */
public class IngredientWithCount implements CustomIngredient {

    private final Ingredient wrappedIngredient;
    private final int count;

    public IngredientWithCount(Ingredient ingredient, int count) {

        this.wrappedIngredient = ingredient;
        this.count = count;
    }

    public int getCount() {

        return count;
    }

    @Override
    public List<ItemStack> getMatchingStacks() {

        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : wrappedIngredient.getItems()) {
            ItemStack copy = stack.copy();
            copy.setCount(count);
            stacks.add(copy);
        }
        return stacks;
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {

        return stack != null && wrappedIngredient.test(stack) && stack.getCount() >= count;
    }

    @Override
    public boolean requiresTesting() {

        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {

        return Serializer.INSTANCE;
    }

    public static class Serializer implements CustomIngredientSerializer<IngredientWithCount> {

        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = new ResourceLocation(ID_COFH_CORE, "with_count");

        @Override
        public ResourceLocation getIdentifier() {

            return ID;
        }

        @Override
        public IngredientWithCount read(JsonObject json) {

            return new IngredientWithCount(Ingredient.fromJson(json.get("ingredient")), GsonHelper.getAsInt(json, "count", 1));
        }

        @Override
        public void write(JsonObject json, IngredientWithCount ingredient) {

            json.add("ingredient", ingredient.wrappedIngredient.toJson());
            json.addProperty("count", ingredient.count);
        }

        @Override
        public IngredientWithCount read(FriendlyByteBuf buffer) {

            return new IngredientWithCount(Ingredient.fromNetwork(buffer), buffer.readVarInt());
        }

        @Override
        public void write(FriendlyByteBuf buffer, IngredientWithCount ingredient) {

            ingredient.wrappedIngredient.toNetwork(buffer);
            buffer.writeVarInt(ingredient.count);
        }

    }

}
