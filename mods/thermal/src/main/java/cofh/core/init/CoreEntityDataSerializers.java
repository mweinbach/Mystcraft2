package cofh.core.init;

import cofh.lib.fluid.FluidStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;

/**
 * Vanilla 1.19.2 keeps entity data serializers in a plain id map rather than a registry, so they are registered in a
 * fixed order during mod initialization on both sides.
 */
public class CoreEntityDataSerializers {

    private CoreEntityDataSerializers() {

    }

    private static boolean registered;

    public static void register() {

        if (!registered) {
            registered = true;
            EntityDataSerializers.registerSerializer(FLUID_STACK_DATA_SERIALIZER);
        }
    }

    public static final EntityDataSerializer<FluidStack> FLUID_STACK_DATA_SERIALIZER = new EntityDataSerializer<>() {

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
    };

}
