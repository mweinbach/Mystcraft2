package cofh.lib.api.upgrade;

/**
 * Thermal Foundation 1.12's {@code IUpgradeItem.UpgradeType}: how an upgrade or conversion kit changes a block's level.
 */
public enum UpgradeType {
    /** Upgrade Kit: raises the level by exactly one. */
    INCREMENTAL,
    /** Conversion Kit: raises any lower level straight to the kit's level. */
    FULL,
    /** Creative Conversion Kit: makes the block creative. */
    CREATIVE
}
