package moze_intel.projecte.gameObjs.registration.impl;

import moze_intel.projecte.gameObjs.registration.RegistryEntry;
import moze_intel.projecte.gameObjs.registration.WrappedRegistryObject;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public class ContainerTypeRegistryObject<CONTAINER extends AbstractContainerMenu> extends WrappedRegistryObject<MenuType<CONTAINER>> {

	public ContainerTypeRegistryObject(RegistryEntry<MenuType<CONTAINER>> registryObject) {
		super(registryObject);
	}
}