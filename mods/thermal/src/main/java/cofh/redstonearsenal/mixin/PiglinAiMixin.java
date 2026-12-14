package cofh.redstonearsenal.mixin;

import cofh.redstonearsenal.item.FluxArmorItem;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's {@code IForgeItem#makesPiglinsNeutral}; Flux Armor keeps piglins neutral like gold armor.
 */
@Mixin (PiglinAi.class)
public abstract class PiglinAiMixin {

    @ModifyReturnValue (method = "isWearingGold", at = @At ("RETURN"))
    private static boolean redstone_arsenal$fluxArmor(boolean wearingGold, LivingEntity entity) {

        if (wearingGold) {
            return true;
        }
        for (ItemStack stack : entity.getArmorSlots()) {
            if (stack.getItem() instanceof FluxArmorItem armor && armor.makesPiglinsNeutral(stack, entity)) {
                return true;
            }
        }
        return false;
    }

}
