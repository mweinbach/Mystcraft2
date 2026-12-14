package moze_intel.projecte.gameObjs.registration;

import java.util.function.Supplier;
import org.jetbrains.annotations.NotNull;

public class WrappedRegistryObject<T> implements Supplier<T>, INamedEntry {

	@NotNull
	protected RegistryEntry<T> registryObject;

	protected WrappedRegistryObject(@NotNull RegistryEntry<T> registryObject) {
		this.registryObject = registryObject;
	}

	@NotNull
	@Override
	public T get() {
		return registryObject.get();
	}

	@Override
	public String getInternalRegistryName() {
		return registryObject.getId().getPath();
	}
}