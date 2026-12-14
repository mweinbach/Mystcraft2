package cofh.ensorcellation.mixin;

import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Calls an override's (protected) compatibility rule from {@code CompatibilityEnchantmentsMixin}.
 */
@Mixin (Enchantment.class)
public interface EnchantmentInvoker {

    @Invoker ("checkCompatibility")
    boolean ensorcellation$checkCompatibility(Enchantment other);

}
