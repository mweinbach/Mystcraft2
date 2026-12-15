package cofh.thermalfoundation.init;

import cofh.thermalfoundation.ThermalFoundationLegacy;
import cofh.thermalfoundation.item.ItemUpgradeKit;
import cofh.lib.api.upgrade.UpgradeType;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

import static cofh.thermalfoundation.ThermalFoundationLegacy.ITEMS;

/**
 * Thermal Foundation 1.12's utility items that the legacy blocks need: the Upgrade Kits (1.12 {@code upgrade} metadata
 * 0-3), Conversion Kits (33-35) and the Creative Conversion Kit (256), flattened into one item each.
 */
public final class TFLegacyItems {

    public static final CreativeModeTab TAB = FabricItemGroupBuilder.create(new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "utils"))
            .icon(() -> new ItemStack(ITEMS.get("hardened_upgrade_kit")))
            .build();

    /** Tier names of 1.12 levels 0-4. */
    public static final String[] TIERS = {"basic", "hardened", "reinforced", "signalum", "resonant"};

    private TFLegacyItems() {

    }

    public static void register() {

        for (int level = 1; level <= 4; level++) {
            int l = level;
            // 1.12: EnumRarity.values()[level / 2] - common, uncommon, uncommon, rare.
            Rarity rarity = Rarity.values()[level / 2];
            ITEMS.register(TIERS[level] + "_upgrade_kit", (Supplier<Item>) () -> new ItemUpgradeKit(new Item.Properties().tab(TAB).rarity(rarity), UpgradeType.INCREMENTAL, l) {

                @Override
                public String getDescriptionId() {

                    return "item.thermalfoundation.upgrade.incremental" + l + ".name";
                }
            });
        }
        for (int level = 2; level <= 4; level++) {
            int l = level;
            Rarity rarity = Rarity.values()[level / 2];
            ITEMS.register(TIERS[level] + "_conversion_kit", (Supplier<Item>) () -> new ItemUpgradeKit(new Item.Properties().tab(TAB).rarity(rarity), UpgradeType.FULL, l) {

                @Override
                public String getDescriptionId() {

                    return "item.thermalfoundation.upgrade.full" + l + ".name";
                }
            });
        }
        ITEMS.register("creative_conversion_kit", (Supplier<Item>) () -> new ItemUpgradeKit(new Item.Properties().tab(TAB).rarity(Rarity.EPIC), UpgradeType.CREATIVE, 4) {

            @Override
            public String getDescriptionId() {

                return "item.thermalfoundation.upgrade.creative.name";
            }
        });
        net.minecraft.core.Registry.register(net.minecraft.core.Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "upgrade_kit_crafting"), cofh.thermalfoundation.crafting.UpgradeKitRecipe.SERIALIZER);
        net.minecraft.core.Registry.register(net.minecraft.core.Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "shaped_upgrade"), cofh.thermalfoundation.crafting.ShapedUpgradeRecipe.SERIALIZER);
        ThermalFoundationLegacy.addPart(new ThermalFoundationLegacy.Part() {

            @Override
            public void commonSetup() {

                ItemUpgradeKit.registerUse();
            }
        });
    }

}
