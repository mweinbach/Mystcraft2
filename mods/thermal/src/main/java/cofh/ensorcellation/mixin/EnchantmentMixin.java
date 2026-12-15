package cofh.ensorcellation.mixin;

import cofh.ensorcellation.enchantment.override.FrostWalkerEnchantmentImp;
import cofh.ensorcellation.enchantment.override.MendingEnchantmentAlt;
import cofh.ensorcellation.enchantment.override.SoulSpeedEnchantmentImp;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.enchantment.Enchantments;
import java.util.EnumMap;
import java.util.Map;
import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla enchantments with an Ensorcellation override ({@link VanillaOverrides}): the item check and names, for the
 * enchantments whose class does not declare these methods.
 */
@Mixin (Enchantment.class)
public abstract class EnchantmentMixin {

    @Inject (method = "canEnchant", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override != null) {
            cir.setReturnValue(override.canEnchant(stack));
        }
    }

    @Inject (method = "getDescriptionId", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$descriptionId(CallbackInfoReturnable<String> cir) {

        Enchantment override = VanillaOverrides.get((Enchantment) (Object) this);
        if (override instanceof FrostWalkerEnchantmentImp || override instanceof MendingEnchantmentAlt) {
            cir.setReturnValue(override.getDescriptionId());
        }
    }

    /**
     * Soul Speed on Horse Armor (finished by the port, from upstream's unregistered {@code SoulSpeedEnchantmentImp}):
     * horses wear their armor in the CHEST slot, vanilla reads Soul Speed from FEET; every Soul Speed lookup in
     * {@code EnchantmentHelper} and {@code LivingEntity} goes through this method.
     */
    @ModifyReturnValue (method = "getSlotItems", at = @At ("RETURN"))
    private Map<EquipmentSlot, ItemStack> ensorcellation$horseSoulSpeed(Map<EquipmentSlot, ItemStack> items, LivingEntity entity) {

        if ((Object) this != Enchantments.SOUL_SPEED || !(entity instanceof AbstractHorse)
                || !(VanillaOverrides.get(Enchantments.SOUL_SPEED) instanceof SoulSpeedEnchantmentImp soulSpeed) || !soulSpeed.worksOnHorses()) {
            return items;
        }
        ItemStack armor = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (armor.isEmpty()) {
            return items;
        }
        Map<EquipmentSlot, ItemStack> withArmor = new EnumMap<>(EquipmentSlot.class);
        withArmor.putAll(items);
        withArmor.put(EquipmentSlot.CHEST, armor);
        return withArmor;
    }

}
