package moze_intel.projecte.gameObjs.registration;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import org.jetbrains.annotations.NotNull;

public class DoubleDeferredRegister<PRIMARY, SECONDARY> {

	@NotNull
	protected final PEDeferredRegister<PRIMARY> primaryRegister;
	@NotNull
	protected final PEDeferredRegister<SECONDARY> secondaryRegister;

	public DoubleDeferredRegister(Registry<PRIMARY> primaryRegistry, Registry<SECONDARY> secondaryRegistry, String modid) {
		primaryRegister = PEDeferredRegister.create(primaryRegistry, modid);
		secondaryRegister = PEDeferredRegister.create(secondaryRegistry, modid);
	}

	public <P extends PRIMARY, S extends SECONDARY, W extends DoubleWrappedRegistryObject<P, S>> W register(String name, Supplier<? extends P> primarySupplier,
			Supplier<? extends S> secondarySupplier, BiFunction<RegistryEntry<P>, RegistryEntry<S>, W> objectWrapper) {
		return objectWrapper.apply(primaryRegister.register(name, primarySupplier), secondaryRegister.register(name, secondarySupplier));
	}

	public <P extends PRIMARY, S extends SECONDARY, W extends DoubleWrappedRegistryObject<P, S>> W register(String name, Supplier<? extends P> primarySupplier,
			Function<P, S> secondarySupplier, BiFunction<RegistryEntry<P>, RegistryEntry<S>, W> objectWrapper) {
		RegistryEntry<P> primaryObject = primaryRegister.register(name, primarySupplier);
		return objectWrapper.apply(primaryObject, secondaryRegister.register(name, () -> secondarySupplier.apply(primaryObject.get())));
	}

	public void register() {
		primaryRegister.register();
		secondaryRegister.register();
	}
}