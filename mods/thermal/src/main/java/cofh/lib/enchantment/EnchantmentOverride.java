package cofh.lib.enchantment;

import cofh.lib.api.item.IItemHooks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * Port: on Forge an override replaced a vanilla enchantment in the registry. On Fabric the vanilla enchantment stays
 * registered and delegates to an override instance (see {@code cofh.ensorcellation.enchantment.override.VanillaOverrides}).
 */
public abstract class EnchantmentOverride extends EnchantmentCoFH {

    protected EnchantmentOverride(Rarity rarityIn, EnchantmentCategory typeIn, EquipmentSlot[] slots) {

        super(rarityIn, typeIn, slots);
    }

    protected EnchantmentOverride(Rarity rarityIn, CustomEnchantmentCategory typeIn, EquipmentSlot[] slots) {

        super(rarityIn, typeIn, slots);
    }

    @Override
    public boolean isEnabled() {

        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {

        return IItemHooks.itemCanApplyAtEnchantingTable(stack, this);
    }

    @Override
    public boolean isAllowedOnBooks() {

        return allowOnBooks;
    }

    @Override
    public boolean isDiscoverable() {

        return allowGenerateInLoot;
    }

    @Override
    public boolean isTradeable() {

        return allowVillagerTrade;
    }

}
