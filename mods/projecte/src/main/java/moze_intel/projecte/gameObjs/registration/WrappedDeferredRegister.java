package moze_intel.projecte.gameObjs.registration;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import org.jetbrains.annotations.NotNull;

public class WrappedDeferredRegister<T> {

	@NotNull
	protected final PEDeferredRegister<T> internal;

	protected WrappedDeferredRegister(@NotNull PEDeferredRegister<T> internal) {
		this.internal = internal;
	}

	protected WrappedDeferredRegister(Registry<T> registry, String modid) {
		this(PEDeferredRegister.create(registry, modid));
	}

	protected <I extends T, W extends WrappedRegistryObject<I>> W register(String name, Supplier<? extends I> sup, Function<RegistryEntry<I>, W> objectWrapper) {
		return objectWrapper.apply(internal.register(name, sup));
	}

	public void register() {
		internal.register();
	}
}