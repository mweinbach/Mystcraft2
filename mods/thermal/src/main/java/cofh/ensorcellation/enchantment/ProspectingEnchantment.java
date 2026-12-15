package cofh.ensorcellation.enchantment;

import cofh.core.init.CoreEnchantments;
import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;

/**
 * Prospecting: mining natural stone with the pickaxe sometimes turns up a small find.
 * <p>
 * Port (finished by the port): upstream's {@code nyi.ProspectingEnchantment} is a commented-out 1.16 stub with only its
 * costs, pickaxe check and Silk Touch exclusion, and no description. The port's design: breaking a block in
 * {@code #minecraft:base_stone_overworld} (or {@code #minecraft:base_stone_nether}) without Silk Touch has a
 * {@link #chance} percent chance per level to also drop one roll of the loot table {@link #LOOT_OVERWORLD} (or
 * {@link #LOOT_NETHER}): nuggets, coal, flint, redstone, lapis, raw ores and, rarely, a gem. Applied by
 * {@link cofh.ensorcellation.event.HarvestEvents}.
 */
public class ProspectingEnchantment extends EnchantmentCoFH {

    public static final ResourceLocation LOOT_OVERWORLD = new ResourceLocation(ID_ENSORCELLATION, "gameplay/prospecting");
    public static final ResourceLocation LOOT_NETHER = new ResourceLocation(ID_ENSORCELLATION, "gameplay/prospecting_nether");

    public static int chance = 2;

    public ProspectingEnchantment() {

        super(Rarity.RARE, CoreEnchantments.Types.PICKAXE, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        maxLevel = 3;
    }

    @Override
    public int getMinCost(int level) {

        return 15 + (level - 1) * 9;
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
