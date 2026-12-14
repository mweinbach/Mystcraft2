package cofh.thermaldynamics.duct.light;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.IDuctFactory;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * The Luxduct (1.12's {@code DuctLight}, registered in Thermal Dynamics 1.7.10 as {@code structureGlow} and left
 * commented out in 1.10.2 - 1.12). Like 1.12 it is a windowless duct that is not flagged opaque: 1.12 skipped the
 * "trans" window mask when it generated the base sprite, so the base texture is the plain lumium one.
 */
public class DuctLight extends Duct {

    static {
        // 1.12 registered its light packet when the duct class loaded.
        ThermalDynamics.PACKET_HANDLER.registerPacket(PacketLight.ID, PacketLight::new);
    }

    public DuctLight(int id, String name, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency) {

        super(id, name, false, 0, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, null, null, 0);
    }

    @Nullable
    @Override
    public ResourceLocation getBaseTextureLocation(int variant) {

        return baseTexture == null ? null : new ResourceLocation("thermaldynamics", "block/duct/generated/" + baseTexture);
    }

}
