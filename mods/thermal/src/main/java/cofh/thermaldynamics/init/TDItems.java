package cofh.thermaldynamics.init;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.item.ItemAttachment;
import cofh.thermaldynamics.item.ItemCover;
import net.minecraft.world.level.block.Blocks;
import cofh.thermaldynamics.item.ItemFilter;
import cofh.thermaldynamics.item.ItemRelay;
import cofh.thermaldynamics.item.ItemRetriever;
import cofh.thermaldynamics.item.ItemServo;
import net.minecraft.core.Registry;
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

    /** 1.12's covers tab: a cover of every valid block. */
    /** Null when the {@code ItemsInCommonTab} client option is off (as in 1.12, covers then have no tab). */
    public static final CreativeModeTab tabCovers = !TDProps.enableCoverCreativeTab ? null : FabricItemGroupBuilder.create(new ResourceLocation(ThermalDynamics.MOD_ID, "covers"))
            .icon(() -> CoverHelper.getCoverStack(Blocks.STONE))
            .appendItems(stacks -> stacks.addAll(CoverHelper.getCoverList()))
            .build();

    public static Item[] itemServo;
    public static Item[] itemFilter;
    public static Item[] itemRetriever;
    public static Item itemRelay;
    public static Item itemCover;

    private TDItems() {

    }

    public static void register() {

        int tiers = ItemAttachment.TIER_NAMES.length;
        itemServo = new Item[tiers];
        itemFilter = new Item[tiers];
        itemRetriever = new Item[tiers];
        for (int i = 0; i < tiers; i++) {
            itemServo[i] = register("servo_" + ItemAttachment.TIER_NAMES[i], new ItemServo(props(), i));
        }
        for (int i = 0; i < tiers; i++) {
            itemFilter[i] = register("filter_" + ItemAttachment.TIER_NAMES[i], new ItemFilter(props(), i));
        }
        for (int i = 0; i < tiers; i++) {
            itemRetriever[i] = register("retriever_" + ItemAttachment.TIER_NAMES[i], new ItemRetriever(props(), i));
        }
        itemRelay = register("relay", new ItemRelay(props()));
        itemCover = Registry.register(Registry.ITEM, new ResourceLocation(ThermalDynamics.MOD_ID, "cover"), new ItemCover(new Item.Properties().tab(tabCovers)));
    }

    static Item.Properties props() {

        return new Item.Properties().tab(tabCommon);
    }

    static Item register(String name, Item item) {

        Registry.register(Registry.ITEM, new ResourceLocation(ThermalDynamics.MOD_ID, name), item);
        TAB_ITEMS.add(item);
        return item;
    }

}
