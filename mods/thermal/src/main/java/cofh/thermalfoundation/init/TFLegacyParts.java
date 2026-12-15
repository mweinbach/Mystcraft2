package cofh.thermalfoundation.init;

/**
 * The parts of the Thermal Foundation 1.12 module, in registration order. Each part adds one line here.
 */
public final class TFLegacyParts {

    private TFLegacyParts() {

    }

    public static void register() {

        TFLegacyItems.register();
        TFElementals.register();
        TFEquipment.register();
        TFLexicon.register();
    }

}
