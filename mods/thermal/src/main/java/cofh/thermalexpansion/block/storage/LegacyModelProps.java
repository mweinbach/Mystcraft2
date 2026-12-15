package cofh.thermalexpansion.block.storage;

import cofh.lib.client.model.ModelProperty;

/**
 * Model data keys of the Thermal Expansion 1.12 blocks (in addition to cofh.core's {@code ModelUtils} keys).
 */
public final class LegacyModelProps {

    /** Block level 0-4, or 5 for creative (1.12's texture index). */
    public static final ModelProperty<Integer> TIER = new ModelProperty<>();

    private LegacyModelProps() {

    }

}
