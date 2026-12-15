package cofh.lib.api.upgrade;

import net.minecraft.world.item.ItemStack;

/**
 * Thermal Expansion 1.12's {@code IUpgradeable}: a block entity with a level (0 Basic, 1 Hardened, 2 Reinforced,
 * 3 Signalum, 4 Resonant, plus creative) that Upgrade and Conversion Kits raise in place.
 */
public interface IUpgradeable {

    /** Highest level (Resonant); 1.12's {@code CoreProps.LEVEL_MAX}. */
    int LEVEL_MAX = 4;

    boolean canUpgrade(ItemStack upgrade);

    /** Applies the kit; the caller consumes it on success. */
    boolean installUpgrade(ItemStack upgrade);

    /**
     * 1.12's rule ({@code TileAugmentableSecure#canUpgrade}): an Upgrade Kit needs the level just below it, a
     * Conversion Kit any lower level, and the Creative Conversion Kit any non-creative block that may become creative.
     * With "classic crafting" only the creative kit works in the world.
     */
    static boolean canApply(ItemStack upgrade, int level, boolean creative, boolean classicRecipes, boolean creativeAllowed) {

        if (!(upgrade.getItem() instanceof IUpgradeItem kit)) {
            return false;
        }
        int kitLevel = kit.getUpgradeLevel(upgrade);
        return switch (kit.getUpgradeType(upgrade)) {
            case INCREMENTAL -> kitLevel == level + 1 && !classicRecipes && !creative;
            case FULL -> kitLevel > level && !classicRecipes && !creative;
            case CREATIVE -> !creative && creativeAllowed;
        };
    }

}
