package cofh.thermalexpansion.compat.emi;

import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.lib.api.upgrade.UpgradeType;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiWorldInteractionRecipe;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI support of the 1.12 legacy modules (1.12 used JEI): leveled items (Energy Cells and every other block with 1.12
 * levels) are told apart by level, kits show what they upgrade (applied in the world, or in a crafting grid where the
 * block kind allows it), and the legacy blocks have information pages ({@link TELegacyEmiInfo}).
 */
public class TELegacyEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        Comparison levels = Comparison.compareData(stack -> {
            ItemStack item = stack.getItemStack();
            return item.getItem() instanceof IUpgradeableItem u ? u.getItemVariant(item) * 16 + u.getItemLevel(item) * 2 + (u.isItemCreative(item) ? 1 : 0) : 0;
        });
        List<Item> leveled = new ArrayList<>();
        List<Item> kits = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof IUpgradeableItem u && u.hasLevels()) {
                leveled.add(item);
                registry.setDefaultComparison(EmiStack.of(item), levels);
            }
            if (item instanceof IUpgradeItem) {
                kits.add(item);
            }
        }
        for (Item item : leveled) {
            // Kits upgrade placed blocks (and their items in a grid where allowed); leveled tools are crafted up instead.
            if (item instanceof net.minecraft.world.item.BlockItem) {
                addKitRecipes(registry, (IUpgradeableItem) item, item, kits);
            }
        }
        TEStorageEmi.register(registry);
        // Deprecated Integral Components (levels and kits replace them) are hidden.
        registry.removeEmiStacks(stack -> stack.getItemStack().getItem() instanceof cofh.thermal.lib.item.LegacyUpgradeAugmentItem);
        for (TELegacyEmiInfo.Page page : TELegacyEmiInfo.pages()) {
            List<EmiIngredient> stacks = page.stacks().stream().map(s -> (EmiIngredient) EmiStack.of(s)).toList();
            List<Component> text = page.text().stream().map(c -> (Component) Component.literal(c.getString())).toList();
            registry.addRecipe(new EmiInfoRecipe(stacks, text, page.id()));
        }
    }

    /** Kit + level-n item -> upgraded item, for every level each kit applies to (1.12 IUpgradeable rules). */
    static void addKitRecipes(EmiRegistry registry, IUpgradeableItem upgradeable, Item item, List<Item> kits) {

        ResourceLocation id = Registry.ITEM.getKey(item);
        for (Item kitItem : kits) {
            ItemStack kit = new ItemStack(kitItem);
            IUpgradeItem upgrade = (IUpgradeItem) kitItem;
            for (int level = 0; level <= 4; level++) {
                if (upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE && !upgradeable.allowsCreative(new ItemStack(item))) {
                    break;
                }
                if (upgrade.getUpgradeType(kit) != UpgradeType.CREATIVE) {
                    int kitLevel = upgrade.getUpgradeLevel(kit);
                    boolean applies = upgrade.getUpgradeType(kit) == UpgradeType.INCREMENTAL ? kitLevel == level + 1 : kitLevel > level;
                    if (!applies) {
                        continue;
                    }
                }
                ItemStack input = leveled(upgradeable, item, level, false);
                ItemStack output = leveled(upgradeable, item, upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE ? 4 : upgrade.getUpgradeLevel(kit), upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE);
                registry.addRecipe(EmiWorldInteractionRecipe.builder()
                        .id(new ResourceLocation("thermalfoundation", "/kits/" + id.getNamespace() + "/" + id.getPath() + "/" + level + "/" + Registry.ITEM.getKey(kitItem).getPath()))
                        .leftInput(EmiStack.of(input))
                        .rightInput(EmiStack.of(kit), false)
                        .output(EmiStack.of(output))
                        .build());
            }
        }
    }

    static ItemStack leveled(IUpgradeableItem upgradeable, Item item, int level, boolean creative) {

        ItemStack stack = new ItemStack(item);
        upgradeable.setItemLevel(stack, level, creative);
        return stack;
    }

}
