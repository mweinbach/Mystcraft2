package cofh.core.util.crafting;

import cofh.lib.util.crafting.IngredientWithCount;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;

public class CustomIngredients {

    public static void setup() {

        CustomIngredientSerializer.register(IngredientWithCount.Serializer.INSTANCE);
    }

}
