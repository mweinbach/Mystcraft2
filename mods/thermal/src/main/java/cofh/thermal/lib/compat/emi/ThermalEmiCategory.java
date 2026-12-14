package cofh.thermal.lib.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * An EMI category titled like upstream's JEI category (the machine's name), not with EMI's {@code emi.category.*} key.
 */
public class ThermalEmiCategory extends EmiRecipeCategory {

    protected final Component name;

    public ThermalEmiCategory(ResourceLocation id, ItemStack icon, Component name) {

        super(id, EmiStack.of(icon));
        this.name = name;
    }

    @Override
    public Component getName() {

        return name;
    }

}
