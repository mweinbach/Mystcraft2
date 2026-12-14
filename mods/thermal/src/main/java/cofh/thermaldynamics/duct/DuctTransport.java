package cofh.thermaldynamics.duct;

/**
 * Viaducts. They always render as large octagonal tubes (frame type 4), which 1.12 set during sprite registration.
 */
public class DuctTransport extends Duct {

    public DuctTransport(int id, String name, boolean opaque, int pathWeight, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency, String frameTexture, String frameFluidTexture, int frameFluidTransparency) {

        super(id, name, opaque, pathWeight, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, frameTexture, frameFluidTexture, frameFluidTransparency);
        frameType = 4;
    }

}
