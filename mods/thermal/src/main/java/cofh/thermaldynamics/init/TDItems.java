package cofh.thermaldynamics.init;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Thermal Dynamics' items and creative tab. 1.12's metadata items (servo, filter, retriever in five tiers) are
 * separate items here.
 */
public class TDItems {

    /** Items listed after the ducts in the creative tab, in registration order. */
    public static final List<Item> TAB_ITEMS = new ArrayList<>();

    public static final CreativeModeTab tabCommon = FabricItemGroupBuilder.create(new ResourceLocation(ThermalDynamics.MOD_ID, "creative_tab"))
            .icon(() -> TDDucts.structure == null ? ItemStack.EMPTY : TDDucts.structure.getItemStack())
            .appendItems(stacks -> {
                for (Duct duct : TDDucts.getSortedDucts()) {
                    if (duct instanceof DuctItem ductItem) {
                        stacks.add(ductItem.getVacuumItemStack());
                        stacks.add(ductItem.getDenseItemStack());
                    }
                    stacks.add(duct.getItemStack());
                }
                for (Item item : TAB_ITEMS) {
                    stacks.add(new ItemStack(item));
                }
            })
            .build();

    public static Item itemRelay;
    public static Item itemCover;

    private TDItems() {

    }

    public static void register() {

    }

}
