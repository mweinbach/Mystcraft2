package cofh.thermal.lib.common;

import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.thermal.core.ThermalCore.ITEMS;
import static cofh.thermal.lib.common.ThermalIDs.*;

public class ThermalItemGroups {

    private ThermalItemGroups() {

    }

    public static final Comparator<ItemStack> MOD_ID_COMPARISON = (stackA, stackB) -> {

        String modA = net.minecraft.core.Registry.ITEM.getKey(stackA.getItem()).getNamespace();
        String modB = net.minecraft.core.Registry.ITEM.getKey(stackB.getItem()).getNamespace();
        return modA == null || modB == null ? 0 : modA.compareTo(modB);
    };

    public static final CreativeModeTab THERMAL_BLOCKS = sortedTab("blocks", ID_ENDERIUM_BLOCK);

    public static final CreativeModeTab THERMAL_DEVICES = sortedTab("devices", ID_TINKER_BENCH);

    public static final CreativeModeTab THERMAL_ITEMS = sortedTab("items", "signalum_gear");

    public static final CreativeModeTab THERMAL_FOODS = sortedTab("foods", ID_APPLE_BLOCK);

    public static final CreativeModeTab THERMAL_TOOLS = sortedTab("tools", ID_WRENCH);

    public static CreativeModeTab THERMAL_MISC; // TODO: Florbs, Morbs


    /**
     * Fabric replacement for Forge's index-less CreativeModeTab constructor: Fabric API grows the tab array,
     * and the tab lists its items sorted by mod id like upstream's fillItemList override.
     */
    private static CreativeModeTab sortedTab(String name, String iconId) {

        return FabricItemGroupBuilder.create(new ResourceLocation(ID_THERMAL, name))
                .icon(() -> new ItemStack(ITEMS.get(iconId)))
                .appendItems((stacks, tab) -> {
                    NonNullList<ItemStack> list = NonNullList.create();
                    for (Item item : Registry.ITEM) {
                        item.fillItemCategory(tab, list);
                    }
                    list.sort(MOD_ID_COMPARISON);
                    stacks.addAll(list);
                })
                .build();
    }

}
