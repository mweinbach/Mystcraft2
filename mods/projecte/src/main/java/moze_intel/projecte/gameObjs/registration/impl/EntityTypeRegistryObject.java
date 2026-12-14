package moze_intel.projecte.gameObjs.registration.impl;

import moze_intel.projecte.gameObjs.registration.RegistryEntry;
import moze_intel.projecte.gameObjs.registration.WrappedRegistryObject;
import moze_intel.projecte.utils.text.IHasTranslationKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class EntityTypeRegistryObject<ENTITY extends Entity> extends WrappedRegistryObject<EntityType<ENTITY>> implements IHasTranslationKey {

	public EntityTypeRegistryObject(RegistryEntry<EntityType<ENTITY>> registryObject) {
		super(registryObject);
	}

	@Override
	public String getTranslationKey() {
		return get().getDescriptionId();
	}
}