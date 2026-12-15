package cofh.ensorcellation.enchantment.override;

import cofh.lib.enchantment.EnchantmentOverride;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.HorseArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * Soul Speed, also for Horse Armor.
 * <p>
 * Port (finished by the port): upstream's {@code nyi.SoulSpeedEnchantmentImp} lets Soul Speed onto horse armor but is
 * not one of upstream's overrides and nothing applies it to horses. The port installs it like the other overrides
 * ({@link VanillaOverrides}; config {@code Soul Speed} in {@code ensorcellation-server.toml}), lets it onto horse armor
 * at the anvil too ({@link #canEnchant}), and, since horses wear their armor in the CHEST slot while vanilla reads Soul
 * Speed from the FEET slot, {@code cofh.ensorcellation.mixin.EnchantmentMixin} adds a horse's armor to the items
 * vanilla asks about Soul Speed. Vanilla's own Soul Speed logic in {@code LivingEntity} (the speed boost on soul sand and
 * soul soil, no slowdown there, the particles) then works for horses unchanged.
 */
public class SoulSpeedEnchantmentImp extends EnchantmentOverride {

    public SoulSpeedEnchantmentImp() {

        super(Rarity.VERY_RARE, EnchantmentCategory.ARMOR_FEET, new EquipmentSlot[]{EquipmentSlot.FEET});
        maxLevel = 3;
        treasureEnchantment = true;

        allowGenerateInLoot = false;
        allowVillagerTrade = false;
    }

    @Override
    public int getMinCost(int level) {

        return level * 10;
    }

    @Override
    public int getMaxCost(int level) {

        return getMinCost(level) + 15;
    }

    /**
     * Whether horses get Soul Speed from their armor (the override's config switch).
     */
    public boolean worksOnHorses() {

        return enable;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {

        return super.canEnchant(stack) || enable && stack.getItem() instanceof HorseArmorItem;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {

        if (!enable) {
            return super.canApplyAtEnchantingTable(stack);
        }
        return super.canApplyAtEnchantingTable(stack) || stack.getItem() instanceof HorseArmorItem;
    }

}
