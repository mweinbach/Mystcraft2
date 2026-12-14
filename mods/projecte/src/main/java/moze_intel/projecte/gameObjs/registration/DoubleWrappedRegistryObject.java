package moze_intel.projecte.gameObjs.registration;

import org.jetbrains.annotations.NotNull;

public class DoubleWrappedRegistryObject<PRIMARY, SECONDARY> implements INamedEntry {

	@NotNull
	private final RegistryEntry<PRIMARY> primaryRO;
	@NotNull
	private final RegistryEntry<SECONDARY> secondaryRO;

	public DoubleWrappedRegistryObject(@NotNull RegistryEntry<PRIMARY> primaryRO, @NotNull RegistryEntry<SECONDARY> secondaryRO) {
		this.primaryRO = primaryRO;
		this.secondaryRO = secondaryRO;
	}

	@NotNull
	public PRIMARY getPrimary() {
		return primaryRO.get();
	}

	@NotNull
	public SECONDARY getSecondary() {
		return secondaryRO.get();
	}

	@Override
	public String getInternalRegistryName() {
		return primaryRO.getId().getPath();
	}
}