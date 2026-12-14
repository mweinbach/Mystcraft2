package cofh.core.init;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataSerializer;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.RegistryObject;

import static cofh.core.CoFHCore.ENTITY_DATA_SERIALIZERS;

public class CoreEntityDataSerializers {

    private CoreEntityDataSerializers() {

    }

    public static void register() {

    }

    public static final RegistryObject<EntityDataSerializer<FluidStack>> FLUID_STACK_DATA_SERIALIZER = ENTITY_DATA_SERIALIZERS.register("fluid_stack_eds",
            () -> new EntityDataSerializer<>() {

                @Override
                public void write(FriendlyByteBuf buf, FluidStack fluid) {

                    fluid.writeToPacket(buf);
                }

                @Override
                public FluidStack read(FriendlyByteBuf buf) {

                    return FluidStack.readFromPacket(buf);
                }

                @Override
                public FluidStack copy(FluidStack stack) {

                    return stack.copy();
                }
            }
    );

}
