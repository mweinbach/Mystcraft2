package cofh.redstonearsenal.capability;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Implement this interface as a capability for an equippable item with a flux shield.
 * Flux shields use up a charge to negate a single instance of damage.
 * Charges regenerate under certain circumstances, such as a certain period of time passing.
 * <p>
 * Port: upstream exposed this as a Forge item capability ({@code CapabilityFluxShielding}); on Fabric the item
 * implements it and receives the stack.
 *
 * @author Hekera
 * why am i here
 */

public interface IFluxShieldedItem {

    /**
     * @param stack  The shielded stack.
     * @param entity Entity with the item equipped.
     * @return Number of charges available to use.
     */
    int currCharges(ItemStack stack, LivingEntity entity);

    /**
     * @param stack  The shielded stack.
     * @param entity Entity with the item equipped.
     * @return Maximum number of charges.
     */
    int maxCharges(ItemStack stack, LivingEntity entity);

    /**
     * Uses up a charge.
     *
     * @param stack  The shielded stack.
     * @param entity Entity with the item equipped.
     * @return Returns false if there are no charges to use or the operation otherwise fails.
     */
    boolean useCharge(ItemStack stack, LivingEntity entity);

}
