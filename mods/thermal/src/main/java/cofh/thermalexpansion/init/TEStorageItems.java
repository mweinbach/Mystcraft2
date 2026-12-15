package cofh.thermalexpansion.init;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.crafting.LegacyColorRecipe;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchel;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchelFilter;
import cofh.thermalexpansion.item.ItemCapacitor;
import cofh.thermalexpansion.item.ItemReservoir;
import cofh.thermalexpansion.item.ItemSatchel;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

import static cofh.thermalexpansion.ThermalExpansionLegacy.CONTAINERS;
import static cofh.thermalexpansion.ThermalExpansionLegacy.ITEMS;

/**
 * Thermal Expansion 1.12's tiered storage items: Flux Capacitor ({@code thermalexpansion:capacitor}), Reservoir
 * ({@code thermalexpansion:reservoir}) and Satchel ({@code thermalexpansion:satchel}), one item each with the 1.12
 * metadata variants as NBT (higher levels are crafted with {@code thermalfoundation:shaped_upgrade}), and their dye
 * recipe ({@code thermalexpansion:color}).
 */
public final class TEStorageItems {

    public static final RegistryObject<Item> CAPACITOR = ITEMS.register("capacitor", (Supplier<Item>) () -> new ItemCapacitor(new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<Item> RESERVOIR = ITEMS.register("reservoir", (Supplier<Item>) () -> new ItemReservoir(new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<Item> SATCHEL = ITEMS.register("satchel", (Supplier<Item>) () -> new ItemSatchel(new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));

    public static final RegistryObject<MenuType<ContainerSatchel>> SATCHEL_CONTAINER = CONTAINERS.register("satchel", () -> cofh.lib.util.helpers.MenuHelper.create((windowId, inv, data) -> new ContainerSatchel(windowId, inv, inv.player, data.readVarInt())));
    public static final RegistryObject<MenuType<ContainerSatchelFilter>> SATCHEL_FILTER_CONTAINER = CONTAINERS.register("satchel_filter", () -> cofh.lib.util.helpers.MenuHelper.create((windowId, inv, data) -> new ContainerSatchelFilter(windowId, inv, inv.player, data.readVarInt())));

    private TEStorageItems() {

    }

    public static void register() {

        TEConfig.addServer(CONFIG);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "color"), LegacyColorRecipe.SERIALIZER);
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            public void commonSetup() {

                cofh.thermal.core.event.TCoreCommonEvents.addPickupHandler(ItemSatchel::handlePickup);
            }
        });
    }

    /** 1.12 {@code [Item.Capacitor]}, {@code [Item.Reservoir]} and {@code [Item.Satchel]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Integer> capacitorCapacity;
        private Supplier<Integer> capacitorReceive;
        private Supplier<Integer> capacitorSend;
        private Supplier<Integer> reservoirCapacity;
        private Supplier<Boolean> satchelSecurity;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Item").push("Capacitor");
            capacitorCapacity = builder.comment("Adjust this value to change the amount of Energy (in RF) stored by a Basic Flux Capacitor. This base value will scale with item level.").defineInRange("BaseCapacity", 1000000, 100000, 10000000);
            capacitorReceive = builder.comment("Adjust this value to change the amount of Energy (in RF/t) that can be received by a Basic Flux Capacitor. This base value will scale with item level.").defineInRange("BaseReceive", 2000, 100, 10000);
            capacitorSend = builder.comment("Adjust this value to change the amount of Energy (in RF/t) that can be sent by a Basic Flux Capacitor. This base value will scale with item level.").defineInRange("BaseSend", 1000, 100, 10000);
            builder.pop();
            builder.push("Reservoir");
            reservoirCapacity = builder.comment("Adjust this value to change the amount of Fluid (in mB) stored by a Basic Reservoir. This base value will scale with item level.").defineInRange("BaseCapacity", 10000, 2000, 100000);
            builder.pop();
            builder.push("Satchel");
            satchelSecurity = builder.comment("If TRUE, Satchels are securable.").define("Securable", true);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            ItemCapacitor.CAPACITY_BASE = capacitorCapacity.get();
            ItemCapacitor.RECV_BASE = capacitorReceive.get();
            ItemCapacitor.SEND_BASE = capacitorSend.get();
            ItemReservoir.CAPACITY_BASE = reservoirCapacity.get();
            ItemSatchel.enableSecurity = satchelSecurity.get();
        }
    };

}
