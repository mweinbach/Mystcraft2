package mekanism.client.render.armor;

import net.minecraft.world.entity.EquipmentSlot;
import ports.mekanism.fabric.client.extensions.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

public interface ISpecialGear extends IClientItemExtensions {

    @NotNull
    ICustomArmor getGearModel(EquipmentSlot slot);
}