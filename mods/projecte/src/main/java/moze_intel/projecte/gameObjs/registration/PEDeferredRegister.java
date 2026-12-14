package moze_intel.projecte.gameObjs.registration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Declares entries of one registry up front and creates and registers them, in declaration order, when
 * {@link #register()} runs from ProjectE's initializer. Replaces Forge's {@code DeferredRegister}.
 */
public class PEDeferredRegister<T> {

	private final String modid;
	private final BiFunction<ResourceLocation, T, ? extends T> registrar;
	private final List<Pending<? extends T>> pending = new ArrayList<>();
	private boolean registered;

	private record Pending<I>(RegistryEntry<I> entry, Supplier<? extends I> supplier) {
	}

	/**
	 * @param registrar Registers a created value under its id and returns the registered value.
	 */
	public PEDeferredRegister(String modid, BiFunction<ResourceLocation, T, ? extends T> registrar) {
		this.modid = modid;
		this.registrar = registrar;
	}

	public static <T> PEDeferredRegister<T> create(Registry<T> registry, String modid) {
		return new PEDeferredRegister<>(modid, (id, value) -> Registry.register(registry, id, value));
	}

	public <I extends T> RegistryEntry<I> register(String name, Supplier<? extends I> supplier) {
		if (registered) {
			throw new IllegalStateException("Cannot declare " + modid + ":" + name + " after the entries were registered");
		}
		RegistryEntry<I> entry = new RegistryEntry<>(new ResourceLocation(modid, name));
		pending.add(new Pending<>(entry, supplier));
		return entry;
	}

	/**
	 * Creates and registers every declared entry. Runs once.
	 */
	public void register() {
		if (registered) {
			throw new IllegalStateException("The " + modid + " entries were already registered");
		}
		registered = true;
		for (Pending<? extends T> entry : pending) {
			registerEntry(entry);
		}
	}

	private <I extends T> void registerEntry(Pending<I> pending) {
		I value = pending.supplier().get();
		registrar.apply(pending.entry().getId(), value);
		pending.entry().set(value);
	}
}
