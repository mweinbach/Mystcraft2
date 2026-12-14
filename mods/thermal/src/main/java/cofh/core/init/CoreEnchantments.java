package cofh.core.init;

import cofh.core.enchantment.HoldingEnchantment;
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

    }


    public static final RegistryObject<EnchantmentCoFH> HOLDING = ENCHANTMENTS.register(ID_HOLDING, HoldingEnchantment::new);

}
