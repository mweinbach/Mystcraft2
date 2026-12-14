package cofh.thermaldynamics.init;

import cofh.thermaldynamics.ThermalDynamics;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * Thermal Dynamics 1.12's sounds: the Viaduct woosh ({@code assets/thermaldynamics/sounds.json}).
 */
public final class TDSounds {

    public static final ResourceLocation ID_DUCT_TRANSPORT_WOOSH = new ResourceLocation(ThermalDynamics.MOD_ID, "duct_transport_woosh");

    public static SoundEvent ductTransportWoosh;

    private TDSounds() {

    }

    public static void register() {

        if (ductTransportWoosh == null) {
            ductTransportWoosh = Registry.register(Registry.SOUND_EVENT, ID_DUCT_TRANSPORT_WOOSH, new SoundEvent(ID_DUCT_TRANSPORT_WOOSH));
        }
    }

}
