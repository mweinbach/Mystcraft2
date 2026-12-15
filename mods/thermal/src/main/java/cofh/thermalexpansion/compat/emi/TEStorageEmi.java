package cofh.thermalexpansion.compat.emi;

import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemLegacyMulti;
import cofh.thermalexpansion.item.ItemSatchel;
import cofh.lib.util.helpers.SecurityHelper;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * EMI displays of the Thermal Expansion 1.12 storage tools' special crafting recipes: dyeing ({@code
 * thermalexpansion:color}, one example per tool and the two-colour Satchel), washing the colour off, and securing a
 * Satchel with a Lock ({@code cofh_core:crafting_securable}).
 */
final class TEStorageEmi {

    private TEStorageEmi() {

    }

    static void register(EmiRegistry registry) {

        for (Item item : new Item[]{TEStorageItems.CAPACITOR.get(), TEStorageItems.RESERVOIR.get(), TEStorageItems.SATCHEL.get()}) {
            ItemLegacyMulti tool = (ItemLegacyMulti) item;
            String path = Registry.ITEM.getKey(item).getPath();
            ItemStack plain = tool.create(0, false);
            ItemStack dyed = plain.copy();
            ItemLegacyMulti.setColor(dyed, DyeColor.RED.getFireworkColor(), 0);
            registry.addRecipe(new EmiCraftingRecipe(List.of(EmiIngredient.of(net.minecraft.world.item.crafting.Ingredient.of(dyes())), EmiStack.of(plain)), EmiStack.of(dyed),
                    new ResourceLocation("thermalexpansion", "/color/" + path), true));
            registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(dyed)), EmiStack.of(plain), new ResourceLocation("thermalexpansion", "/color_remove/" + path), true));
            if (tool.getMaxColors() > 1) {
                ItemStack both = dyed.copy();
                ItemLegacyMulti.setColor(both, DyeColor.BLUE.getFireworkColor(), 1);
                registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(new ItemStack(Registry.ITEM.get(new ResourceLocation("minecraft", "red_dye")))), EmiStack.of(plain),
                        EmiStack.of(new ItemStack(Registry.ITEM.get(new ResourceLocation("minecraft", "blue_dye"))))), EmiStack.of(both),
                        new ResourceLocation("thermalexpansion", "/color_two/" + path), true));
            }
        }
        ItemSatchel satchel = (ItemSatchel) TEStorageItems.SATCHEL.get();
        ItemStack plain = satchel.create(0, false);
        ItemStack secured = plain.copy();
        SecurityHelper.createSecurityTag(secured);
        SecurityHelper.setAccess(secured, cofh.lib.api.control.ISecurable.AccessMode.PUBLIC);
        registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(plain), EmiStack.of(new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "lock"))))), EmiStack.of(secured),
                new ResourceLocation("thermalexpansion", "/secure/satchel"), true));
    }

    private static ItemStack[] dyes() {

        return java.util.Arrays.stream(DyeColor.values()).map(c -> new ItemStack(DyeItem.byColor(c))).toArray(ItemStack[]::new);
    }

}
