package cofh.core.mixin;

import cofh.core.compat.capable.CapableContainers;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Capable Cauldrons / Capable Composters: dispensers fill and empty buckets at cauldrons and compost items into
 * composters ({@link CapableContainers}). Droppers override {@code getDispenseMethod} and are unaffected.
 */
@Mixin (DispenserBlock.class)
public abstract class DispenserBlockMixin {

    @ModifyReturnValue (method = "getDispenseMethod", at = @At ("RETURN"))
    private DispenseItemBehavior cofh$wrapCapableContainers(DispenseItemBehavior original, ItemStack stack) {

        return CapableContainers.wrap(stack, original);
    }

}
