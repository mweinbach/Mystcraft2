package cofh.ensorcellation.enchantment;

import cofh.core.init.CoreEnchantments;
import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Smashing: ores harvested with the pickaxe are smashed to pieces, improving yield.
 * <p>
 * Port (finished by the port): upstream's {@code nyi.SmashingEnchantment} is a commented-out 1.16 stub whose ore table
 * is still 1.12's ore dictionary scan (CoFH Core 1.12 {@code EnchantmentSmashing}: an ore drops two of its dust or gem,
 * three for nether and end ores). 1.19 has no ore dictionary and ores drop raw materials, so the port takes the table
 * from Thermal's Pulverizer: a block in {@code #c:ores} or {@code #forge:ores} with a Pulverizer recipe drops that
 * recipe's primary output, at its chance (two dusts for a metal ore, 2.5 diamonds for diamond ore), instead of its loot
 * drops. By-products are not given. Applied by {@link cofh.ensorcellation.event.HarvestEvents}, before Smelting, as
 * 1.12 did.
 */
public class SmashingEnchantment extends EnchantmentCoFH {

    public SmashingEnchantment() {

        super(Rarity.RARE, CoreEnchantments.Types.PICKAXE, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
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
