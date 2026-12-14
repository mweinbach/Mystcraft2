package moze_intel.projecte.gameObjs.registration;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A ProjectE registry entry: its id is known when it is declared, its value once {@link PEDeferredRegister#register()} has
 * created and registered it. Replaces Forge's {@code RegistryObject}.
 */
public final class RegistryEntry<T> implements Supplier<T> {

	private final ResourceLocation id;
	@Nullable
	private T value;

	RegistryEntry(ResourceLocation id) {
		this.id = id;
	}

	public ResourceLocation getId() {
		return id;
	}

	public boolean isPresent() {
		return value != null;
	}

	@NotNull
	@Override
	public T get() {
		return Objects.requireNonNull(value, () -> "Registry entry " + id + " is not registered yet");
	}

	void set(T value) {
		if (this.value != null) {
			throw new IllegalStateException("Registry entry " + id + " is already registered");
		}
		this.value = value;
	}
}
