package moze_intel.projecte.gameObjs.registration.impl;

import moze_intel.projecte.gameObjs.registration.RegistryEntry;
import com.mojang.brigadier.arguments.ArgumentType;
import moze_intel.projecte.gameObjs.registration.WrappedRegistryObject;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;

public class ArgumentTypeInfoRegistryObject<TYPE extends ArgumentType<?>> extends WrappedRegistryObject<ArgumentTypeInfo<TYPE, ? extends ArgumentTypeInfo.Template<TYPE>>> {

	public ArgumentTypeInfoRegistryObject(RegistryEntry<ArgumentTypeInfo<TYPE, ? extends ArgumentTypeInfo.Template<TYPE>>> registryObject) {
		super(registryObject);
	}
}