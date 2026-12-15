package cofh.ensorcellation.enchantment;

import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Smelting: blocks harvested with the tool drop their furnace results.
 * <p>
 * Port (finished by the port): upstream's {@code nyi.SmeltingEnchantment} is a commented-out 1.16 stub (costs, digger
 * tools, not with Silk Touch, and a {@code getItemStack} furnace lookup) that is never registered. The effect is CoFH
 * Core 1.12's {@code EnchantmentSmelting} as run by its {@code handleHarvestDropsEvent}, applied by
 * {@link cofh.ensorcellation.event.HarvestEvents}, which also runs the Fluxbore's Smelting Augment so a tool with both
 * smelts its drops once.
 */
public class SmeltingEnchantment extends EnchantmentCoFH {

    public SmeltingEnchantment() {

        super(Rarity.RARE, EnchantmentCategory.DIGGER, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
    }

    @Override
    public int getMinCost(int level) {

        return 15;
    }

    @Override
    protected int maxDelegate(int level) {

        return getMinCost(level) + 50;
    }

    @Override
    public boolean checkCompatibility(Enchantment ench) {

        return super.checkCompatibility(ench) && ench != Enchantments.SILK_TOUCH;
    }

}
