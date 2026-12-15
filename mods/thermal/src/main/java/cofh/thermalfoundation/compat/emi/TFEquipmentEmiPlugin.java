package cofh.thermalfoundation.compat.emi;

import cofh.thermalfoundation.ThermalFoundationLegacy;
import cofh.thermalfoundation.init.TFEquipment;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;

/**
 * EMI support of the Thermal Foundation 1.12 equipment: the aluminum and platinum items, whose recipes load only when
 * a mod provides that ingot ({@code forge:ingots/aluminum}, {@code forge:ingots/platinum}), are hidden without it, as
 * they are from the creative tabs. Every other item and recipe shows through EMI's crafting support.
 */
public class TFEquipmentEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        for (String id : TFEquipment.ids()) {
            String metal = TFEquipment.metalOf(id);
            if (TFEquipment.isOptional(metal) && !TFEquipment.hasIngot(metal)) {
                registry.removeEmiStacks(EmiStack.of(ThermalFoundationLegacy.ITEMS.get(id)));
            }
        }
    }

}
