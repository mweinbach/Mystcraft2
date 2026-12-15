package cofh.thermalexpansion.init;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermal.lib.util.ThermalTiers.Profile;

import java.util.function.Supplier;

/**
 * Levels on modern Thermal's machines, dynamos and the other blocks and items that took Integral Components
 * ({@link ThermalTiers}): 1.12's {@code [Machine]} and {@code [Dynamo]} options (Upgradable, Creative,
 * ClassicCrafting, UpgradeKitCrafting, AugmentSlots, CustomPowerScaling) plus the port's {@code [Integral]} section.
 */
public final class TETiers {

    private TETiers() {

    }

    static {
        cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.add(TETiers::emiPages);
    }

    /** EMI information pages: per-level stats of each kind, listing every block or item of that kind. */
    static void emiPages(java.util.List<cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.Page> pages) {

        for (Profile profile : new Profile[]{ThermalTiers.MACHINE, ThermalTiers.DYNAMO, ThermalTiers.INTEGRAL}) {
            java.util.List<net.minecraft.world.item.ItemStack> stacks = new java.util.ArrayList<>();
            for (net.minecraft.world.item.Item item : net.minecraft.core.Registry.ITEM) {
                if (item instanceof cofh.thermal.lib.item.ITieredAugmentableItem tiered && tiered.getTierProfile() == profile) {
                    stacks.add(new net.minecraft.world.item.ItemStack(item));
                }
            }
            if (stacks.isEmpty()) {
                continue;
            }
            String key = profile.name.toLowerCase(java.util.Locale.ROOT);
            java.util.List<net.minecraft.network.chat.Component> text = new java.util.ArrayList<>();
            text.add(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.emi.tiers.header." + key));
            for (int level = 0; level <= ThermalTiers.LEVEL_MAX; ++level) {
                net.minecraft.network.chat.MutableComponent stats = net.minecraft.network.chat.Component.literal("x" + formatScale(profile.scale(level)));
                if (profile.augments != null) {
                    stats.append(", ").append(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.emi.tiers.augments", profile.augments[level]));
                }
                text.add(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.level." + level).append(": ").append(stats));
            }
            if (profile.creative) {
                text.add(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.level.creative").append(": ").append(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.emi.tiers.creative." + key)));
            }
            pages.add(new cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.Page(new net.minecraft.resources.ResourceLocation("thermalexpansion", "/info/tiers/" + key), stacks, text));
            // The explanation on its own page (EMI does not scroll a long information page).
            pages.add(new cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.Page(new net.minecraft.resources.ResourceLocation("thermalexpansion", "/info/tiers/" + key + "/about"), stacks, java.util.List.of(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.emi.tiers." + key))));
        }
    }

    private static String formatScale(float scale) {

        return scale == (int) scale ? Integer.toString((int) scale) : Float.toString(scale);
    }

    public static void register() {

        TEConfig.addServer(new ProfileConfig(ThermalTiers.MACHINE, "Machines"));
        TEConfig.addServer(new ProfileConfig(ThermalTiers.DYNAMO, "Dynamos"));
        TEConfig.addServer(new ProfileConfig(ThermalTiers.INTEGRAL, "Devices, benches, modern storage cells, tools and minecarts"));
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            public void commonSetup() {

                net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
                    if (server.getTickCount() % 20 == 0) {
                        server.getPlayerList().getPlayers().forEach(player -> convertLegacyUpgrades(player.getInventory()));
                    }
                });
            }
        });
    }

    /**
     * Deprecated Integral Components in a player's inventory: loose ones become their kit, installed ones (in a tool,
     * minecart or block item with levels) become the item's level. Returns how many stacks changed.
     */
    public static int convertLegacyUpgrades(net.minecraft.world.entity.player.Inventory inventory) {

        int changed = 0;
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            net.minecraft.world.item.ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof cofh.thermal.lib.item.LegacyUpgradeAugmentItem legacy) {
                inventory.setItem(i, legacy.kit(stack.getCount()));
                ++changed;
            } else if (stack.getItem() instanceof cofh.thermal.lib.item.ITieredAugmentableItem tiered && tiered.getTierProfile() != null) {
                if (cofh.thermal.lib.item.BlockItemAugmentable.convertLegacyUpgrades(tiered, stack)) {
                    ++changed;
                }
            }
        }
        return changed;
    }

    private static final class ProfileConfig implements IBaseConfig {

        private final Profile profile;
        private final String what;
        private final float[] defaultScale;
        private final int[] defaultAugments;

        private Supplier<Boolean> upgradable;
        private Supplier<Boolean> creative;
        private Supplier<Boolean> classic;
        private Supplier<Boolean> kitCrafting;
        private Supplier<Boolean> customAugments;
        private Supplier<Boolean> customPower;
        @SuppressWarnings ("unchecked")
        private final Supplier<Integer>[] augments = new Supplier[ThermalTiers.LEVEL_MAX + 1];
        @SuppressWarnings ("unchecked")
        private final Supplier<Integer>[] power = new Supplier[ThermalTiers.LEVEL_MAX + 1];

        ProfileConfig(Profile profile, String what) {

            this.profile = profile;
            this.what = what;
            this.defaultScale = profile.scale.clone();
            this.defaultAugments = profile.augments == null ? null : profile.augments.clone();
        }

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push(profile.name);
            upgradable = builder.comment("If TRUE, " + what + " are upgradable with Upgrade and Conversion Kits.").define("Upgradable", profile.upgradable);
            creative = builder.comment("If TRUE, " + what + " may be turned into Creative versions using a Creative Conversion Kit.").define("Creative", profile.creative);
            classic = builder.comment("If TRUE, 'Classic' Crafting is enabled - Non-Creative Upgrade Kits WILL NOT WORK in the world or a Crafting Grid.").define("ClassicCrafting", profile.classicRecipes);
            kitCrafting = builder.comment("If TRUE, " + what + " can be upgraded in a Crafting Grid using Kits. If Classic Crafting is enabled, only the Creative Conversion Kit may be used in this fashion.").define("UpgradeKitCrafting", profile.kitCrafting);
            if (defaultAugments != null) {
                customAugments = builder.comment("If TRUE, Augment Slot scaling will use the values in AugmentSlots rather than default behavior (1/level).").define("CustomAugmentScaling", false);
                builder.push("AugmentSlots");
                for (int i = 0; i <= ThermalTiers.LEVEL_MAX; ++i) {
                    augments[i] = builder.comment("Augment Slots for Level " + i + ".").defineInRange("Level" + i, defaultAugments[i], 0, 4);
                }
                builder.pop();
            }
            customPower = builder.comment("If TRUE, the level scale factors (RF/t, energy and storage) will use the values in PowerScaling rather than default behavior.").define("CustomPowerScaling", false);
            builder.push("PowerScaling");
            for (int i = 1; i <= ThermalTiers.LEVEL_MAX; ++i) {
                power[i] = builder.comment("Scale Factor (percent) for Level " + i + ".").defineInRange("Level" + i, Math.round(defaultScale[i] * 100), 100, 100 * (i + 1) * (i + 1));
            }
            builder.pop();
            builder.pop();
        }

        @Override
        public void refresh() {

            profile.upgradable = upgradable.get();
            profile.creative = creative.get();
            profile.classicRecipes = classic.get();
            profile.kitCrafting = kitCrafting.get();
            if (defaultAugments != null) {
                boolean valid = customAugments.get();
                int[] custom = new int[ThermalTiers.LEVEL_MAX + 1];
                for (int i = 0; i <= ThermalTiers.LEVEL_MAX; ++i) {
                    custom[i] = augments[i].get();
                    // 1.12: progression must not lose slots on upgrade.
                    valid &= i == 0 || custom[i] >= custom[i - 1];
                }
                System.arraycopy(valid ? custom : defaultAugments, 0, profile.augments, 0, custom.length);
            }
            boolean valid = customPower.get();
            float[] custom = new float[ThermalTiers.LEVEL_MAX + 1];
            custom[0] = 1.0F;
            for (int i = 1; i <= ThermalTiers.LEVEL_MAX; ++i) {
                custom[i] = power[i].get() / 10 * 10 / 100.0F;
                valid &= custom[i] >= custom[i - 1];
            }
            System.arraycopy(valid ? custom : defaultScale, 0, profile.scale, 0, custom.length);
        }

    }

}
