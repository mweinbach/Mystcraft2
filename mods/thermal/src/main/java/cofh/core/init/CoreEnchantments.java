package cofh.core.init;

import cofh.core.enchantment.HoldingEnchantment;
import cofh.lib.enchantment.CustomEnchantmentCategory;
import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import cofh.lib.util.RegistryObject;

import static cofh.core.CoFHCore.ENCHANTMENTS;
import static cofh.core.util.references.CoreIDs.ID_HOLDING;

public class CoreEnchantments {

    private CoreEnchantments() {

    }

    public static void register() {

        Types.register();
    }

    /**
     * Port: Forge's {@code EnchantmentCategory.create} categories, as {@link CustomEnchantmentCategory} (Fabric cannot
     * extend the vanilla enum). The vanilla base category only decides which creative tab lists the enchanted books.
     */
    public static class Types {

        public static void register() {

        }

        public static final CustomEnchantmentCategory ENCHANTABLE = new CustomEnchantmentCategory("ENCHANTABLE", EnchantmentCategory.BREAKABLE, item -> item.getEnchantmentValue() > 0);
        public static final CustomEnchantmentCategory HOE = new CustomEnchantmentCategory("HOE", EnchantmentCategory.DIGGER, item -> item instanceof HoeItem);
        /**
         * Port: Forge's {@code getToolTypes(stack).contains(ToolType.PICKAXE)} (Ensorcellation's Prospecting and
         * Smashing): a {@code PickaxeItem}, or an item tagged {@code #c:pickaxes} (the Fluxbore).
         */
        public static final CustomEnchantmentCategory PICKAXE = new CustomEnchantmentCategory("PICKAXE", EnchantmentCategory.DIGGER, item -> item instanceof PickaxeItem || item.builtInRegistryHolder().is(net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags.PICKAXES));
        public static final CustomEnchantmentCategory PICKAXE_OR_SHOVEL = new CustomEnchantmentCategory("PICKAXE_OR_SHOVEL", EnchantmentCategory.DIGGER, item -> item instanceof PickaxeItem || item instanceof ShovelItem);
        public static final CustomEnchantmentCategory SWORD_OR_AXE = new CustomEnchantmentCategory("SWORD_OR_AXE", EnchantmentCategory.WEAPON, item -> item instanceof SwordItem || item instanceof AxeItem);
        public static final CustomEnchantmentCategory SWORD_OR_AXE_OR_CROSSBOW = new CustomEnchantmentCategory("SWORD_OR_AXE_OR_CROSSBOW", EnchantmentCategory.WEAPON, item -> item instanceof SwordItem || item instanceof AxeItem || item instanceof CrossbowItem);

    }


    public static final RegistryObject<EnchantmentCoFH> HOLDING = ENCHANTMENTS.register(ID_HOLDING, HoldingEnchantment::new);

}
