package cofh.thermal.lib.util;

import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeable;
import cofh.lib.api.upgrade.UpgradeType;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port: Thermal Expansion 1.12's block levels (Basic, Hardened, Reinforced, Signalum, Resonant, plus Creative) on
 * modern Thermal's machines, dynamos and every other block or item that took modern's Integral Components. Each kind of
 * block or item uses one {@link Profile}; its level scales the kind like a base-mod augment, and Thermal Foundation's
 * Upgrade and Conversion Kits raise it in place. {@code cofh.thermalexpansion.init.TETiers} fills the profiles from
 * {@code thermalexpansion-server.toml}.
 * <p>
 * Modern's Integral Components ({@code thermal:upgrade_augment_1..3}) are the same idea as a removable augment; they
 * are deprecated: an installed one becomes the matching level ({@link #legacyUpgradeLevel}) and a loose one becomes the
 * matching kit ({@link #legacyUpgradeKit}).
 */
public final class ThermalTiers {

    public static final int LEVEL_MAX = IUpgradeable.LEVEL_MAX;

    /** Per-kind level rules (1.12's per-block "Machine"/"Dynamo" config categories). */
    public static final class Profile {

        public final String name;
        /** Base-mod scale of each level. */
        public final float[] scale;
        /** Augment slots of each level, or {@code null} to keep the block's own slot count at every level. */
        public final int[] augments;
        /** Whether this profile is 1.12's (machines, dynamos) rather than the port's Integral Component mapping. */
        public final boolean classic;

        public boolean upgradable = true;
        public boolean creative;
        public boolean classicRecipes = false;
        public boolean kitCrafting;

        Profile(String name, float[] scale, int[] augments, boolean classic, boolean creative, boolean kitCrafting) {

            this.name = name;
            this.scale = scale;
            this.augments = augments;
            this.classic = classic;
            this.creative = creative;
            this.kitCrafting = kitCrafting;
        }

        public float scale(int level) {

            return scale[Math.max(0, Math.min(LEVEL_MAX, level))];
        }

        /** Active augment slots at {@code level} for a block with {@code physical} slots. */
        public int augmentSlots(int level, int physical) {

            if (augments == null) {
                return physical;
            }
            return Math.min(physical, augments[Math.max(0, Math.min(LEVEL_MAX, level))]);
        }

        /** Whether kits may raise an item of this kind in a crafting grid (1.12 UpgradeKitCrafting/ClassicCrafting). */
        public boolean allowsGridUpgrade(ItemStack kit) {

            boolean creativeKit = kit.getItem() instanceof IUpgradeItem upgrade && upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE;
            if (!upgradable || creativeKit && !creative) {
                return false;
            }
            return kitCrafting && (creativeKit || !classicRecipes);
        }

    }

    /**
     * 1.12 {@code TileMachineBase}: RF/t (and so speed) x {@code POWER_SCALING} = 100/150/200/250/300 percent, total RF
     * per operation unchanged ({@code ENERGY_SCALING} 100), energy storage x the same factor (1.12 storage was
     * 1,000 x power), augment slots {@code NUM_AUGMENTS} = 0/1/2/3/4. Creative, ClassicCrafting and UpgradeKitCrafting
     * default to 1.12's {@code [Machine]} values.
     */
    public static final Profile MACHINE = new Profile("Machine", new float[]{1.0F, 1.5F, 2.0F, 2.5F, 3.0F}, new int[]{0, 1, 2, 3, 4}, true, false, false);

    /** 1.12 {@code TileDynamoBase}: the same power and augment progression as machines. */
    public static final Profile DYNAMO = new Profile("Dynamo", new float[]{1.0F, 1.5F, 2.0F, 2.5F, 3.0F}, new int[]{0, 1, 2, 3, 4}, true, false, false);

    /**
     * The port's mapping of modern Integral Components onto levels for every other block or item that took them
     * (devices, modern storage cells, benches, tools, minecarts): Hardened, Reinforced and Resonant keep their Integral
     * Component factors (2x, 3x, 4x), Signalum sits between (3.5x), and the slot count stays modern's.
     */
    public static final Profile INTEGRAL = new Profile("Integral", new float[]{1.0F, 2.0F, 3.0F, 3.5F, 4.0F}, null, false, false, true);

    private static final String[] LEGACY_UPGRADES = {"upgrade_augment_1", "upgrade_augment_2", "upgrade_augment_3"};
    /** Level each Integral Component stood for: Hardened, Reinforced, Resonant. */
    private static final int[] LEGACY_UPGRADE_LEVELS = {1, 2, 4};
    /** The kit each loose Integral Component becomes. */
    private static final String[] LEGACY_UPGRADE_KITS = {"hardened_upgrade_kit", "reinforced_conversion_kit", "resonant_conversion_kit"};

    private ThermalTiers() {

    }

    /** The level a (deprecated) Integral Component stands for, or -1. */
    public static int legacyUpgradeLevel(ItemStack stack) {

        if (stack.isEmpty()) {
            return -1;
        }
        ResourceLocation id = Registry.ITEM.getKey(stack.getItem());
        if (!"thermal".equals(id.getNamespace())) {
            return -1;
        }
        for (int i = 0; i < LEGACY_UPGRADES.length; i++) {
            if (LEGACY_UPGRADES[i].equals(id.getPath())) {
                return LEGACY_UPGRADE_LEVELS[i];
            }
        }
        return -1;
    }

    /** The Thermal Foundation kit that replaces Integral Component {@code index} (1-3). */
    public static ItemStack legacyUpgradeKit(int index, int count) {

        Item kit = Registry.ITEM.get(new ResourceLocation("thermalfoundation", LEGACY_UPGRADE_KITS[index - 1]));
        return new ItemStack(kit, count);
    }

    public static String legacyUpgradeId(int index) {

        return LEGACY_UPGRADES[index - 1];
    }

}
