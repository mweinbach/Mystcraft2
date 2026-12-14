package cofh.thermal.lib.item;

import cofh.lib.api.item.IEnergyContainerItem;

/**
 * Upstream let these items pick Forge Energy or standalone Redstone Flux. On Fabric energy is always Team Reborn
 * Energy, so this only marks the items.
 */
public interface IFlexibleEnergyContainerItem extends IEnergyContainerItem {

}
