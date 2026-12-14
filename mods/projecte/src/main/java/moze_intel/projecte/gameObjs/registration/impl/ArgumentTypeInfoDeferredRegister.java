package moze_intel.projecte.gameObjs.registration.impl;

import com.mojang.brigadier.arguments.ArgumentType;
import java.util.function.Function;
import java.util.function.Supplier;
import moze_intel.projecte.gameObjs.registration.PEDeferredRegister;
import moze_intel.projecte.gameObjs.registration.WrappedDeferredRegister;
import net.fabricmc.fabric.api.command.v2.ArgumentTypeRegistry;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Registers ProjectE's command argument types through Fabric API's {@link ArgumentTypeRegistry}, which adds each info
 * to the argument type registry and to the class lookup the command tree sync uses.
 */
public class ArgumentTypeInfoDeferredRegister extends WrappedDeferredRegister<ArgumentTypeInfo<?, ?>> {

	private final String modid;

	public ArgumentTypeInfoDeferredRegister(String modid) {
		//The supplier below registers each info itself, with its argument class; the registry lookup only confirms it
		super(new PEDeferredRegister<>(modid, (id, info) -> Registry.COMMAND_ARGUMENT_TYPE.get(id)));
		this.modid = modid;
	}

	public <TYPE extends ArgumentType<?>> ArgumentTypeInfoRegistryObject<TYPE> registerContextFree(String name, Class<TYPE> argumentClass, Supplier<TYPE> constructor) {
		return register(name, argumentClass, () -> SingletonArgumentInfo.contextFree(constructor));
	}

	public <TYPE extends ArgumentType<?>> ArgumentTypeInfoRegistryObject<TYPE> registerContextAware(String name, Class<TYPE> argumentClass,
			Function<CommandBuildContext, TYPE> constructor) {
		return register(name, argumentClass, () -> SingletonArgumentInfo.contextAware(constructor));
	}

	public <TYPE extends ArgumentType<?>, TEMPLATE extends ArgumentTypeInfo.Template<TYPE>> ArgumentTypeInfoRegistryObject<TYPE> register(String name,
			Class<TYPE> argumentClass, Supplier<? extends ArgumentTypeInfo<TYPE, TEMPLATE>> sup) {
		ResourceLocation id = new ResourceLocation(modid, name);
		return register(name, () -> {
			ArgumentTypeInfo<TYPE, TEMPLATE> info = sup.get();
			ArgumentTypeRegistry.registerArgumentType(id, argumentClass, info);
			return info;
		}, ArgumentTypeInfoRegistryObject::new);
	}
}
