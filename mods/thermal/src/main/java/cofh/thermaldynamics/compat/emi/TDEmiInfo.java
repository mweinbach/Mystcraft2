package cofh.thermaldynamics.compat.emi;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.ItemBlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergyWarp;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.init.TDConfig;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.item.ItemAttachment;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The text of the EMI information pages for ducts and attachments: a short description (lang keys
 * {@code info.thermaldynamics.emi.*}), the 1.12 shift-tooltip details (transfer per tier, servo/filter/retriever tier
 * stats) and the stats 1.12 kept in code (fluid throughput, item speed, Warp energy cost). Free of EMI types so the
 * pages can be checked on a dedicated server; {@link TDEmiPlugin} turns them into {@code EmiInfoRecipe}s.
 */
public final class TDEmiInfo {

    /** Water's throughput in a Fluiduct (1.12's {@code FluidTankGrid}: 120,000 / viscosity, clamped to 80 - 600 mB/t). */
    public static final int FLUID_THROUGHPUT_WATER = 120;
    public static final int FLUID_THROUGHPUT_MIN = 80;
    public static final int FLUID_THROUGHPUT_MAX = 600;

    public record Page(ResourceLocation id, List<ItemStack> stacks, List<Component> text) {

    }

    private TDEmiInfo() {

    }

    public static List<Page> pages() {

        List<Page> pages = new ArrayList<>();
        // Windowed and opaque variants share 1.12's unlocalized name and one page.
        Map<String, List<Duct>> groups = new LinkedHashMap<>();
        for (Duct duct : TDDucts.getSortedDucts()) {
            groups.computeIfAbsent(duct.unlocalizedName, k -> new ArrayList<>()).add(duct);
        }
        for (List<Duct> group : groups.values()) {
            Duct duct = group.get(0);
            List<ItemStack> stacks = new ArrayList<>();
            for (Duct d : group) {
                stacks.add(d.getItemStack());
            }
            List<Component> text = new ArrayList<>();
            text.add(Component.translatable("info.thermaldynamics.emi." + intro(duct)));
            ItemBlockDuct.addDetails(duct, duct.getItemStack(), text);
            addStats(duct, text);
            pages.add(new Page(id("duct/" + duct.name), stacks, text));
        }
        // Dense and vacuum item ducts.
        List<ItemStack> dense = new ArrayList<>();
        List<ItemStack> vacuum = new ArrayList<>();
        for (Duct duct : TDDucts.getSortedDucts()) {
            if (duct instanceof DuctItem item) {
                dense.add(item.getDenseItemStack());
                vacuum.add(item.getVacuumItemStack());
            }
        }
        pages.add(new Page(id("duct/dense"), dense, List.of(Component.translatable("info.thermaldynamics.emi.dense"), Component.translatable("info.thermaldynamics.duct.dense"))));
        pages.add(new Page(id("duct/vacuum"), vacuum, List.of(Component.translatable("info.thermaldynamics.emi.vacuum"), Component.translatable("info.thermaldynamics.duct.vacuum"))));
        // Attachments, one page per tier.
        for (int i = 0; i < ItemAttachment.TIER_NAMES.length; i++) {
            pages.add(attachment("servo", TDItems.itemServo[i]));
            pages.add(attachment("filter", TDItems.itemFilter[i]));
            pages.add(attachment("retriever", TDItems.itemRetriever[i]));
        }
        pages.add(attachment("relay", TDItems.itemRelay));
        pages.add(new Page(id("cover"), List.of(CoverHelper.getCoverStack(Blocks.STONE)), List.of(Component.translatable("info.thermaldynamics.emi.cover"))));
        return pages;
    }

    // region COVERS AND SUBTYPES
    /**
     * Every block a cover can be made of, in item registry order (1.12's {@code ItemCover.getCoverList}). Computed
     * each time instead of using {@code CoverHelper}'s cached list, so the blacklist tag of the current world applies.
     */
    public static List<Block> coverBlocks() {

        List<Block> blocks = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof BlockItem blockItem && CoverHelper.isValid(blockItem.getBlock())) {
                blocks.add(blockItem.getBlock());
            }
        }
        return blocks;
    }

    public static List<ItemStack> coverStacks() {

        List<ItemStack> stacks = new ArrayList<>();
        for (Block block : coverBlocks()) {
            stacks.add(CoverHelper.getCoverStack(block));
        }
        return stacks;
    }

    /** What tells covers apart in EMI (1.12's subtype interpreter): the cover's block id, empty for a cover of nothing. */
    public static String coverKey(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(CoverHelper.NBT_BLOCK);
    }

    /** What tells plain, dense and vacuum item ducts apart in EMI. */
    public static int denseKey(ItemStack stack) {

        return DuctItem.getPathWeightType(stack);
    }
    // endregion

    private static Page attachment(String kind, Item item) {

        List<Component> text = new ArrayList<>();
        text.add(Component.translatable("info.thermaldynamics.emi." + kind));
        ((ItemAttachment) item).addDetails(text);
        return new Page(id(Registry.ITEM.getKey(item).getPath()), List.of(new ItemStack(item)), text);
    }

    static String intro(Duct duct) {

        return switch (duct.ductType) {
            case ENERGY -> duct == TDDucts.energySuperCond ? "energy_super" : "energy";
            case FLUID -> duct.type == 3 ? "fluid_super" : duct.type == 0 ? "fluid_basic" : "fluid";
            case ITEM -> duct == TDDucts.itemEnder || duct == TDDucts.itemEnderOpaque ? "item_warp"
                    : duct == TDDucts.itemOmni || duct == TDDucts.itemOmniOpaque ? "item_omni" : "item";
            case STRUCTURAL -> duct == TDDucts.lightDuct ? "light" : "structure";
            case TRANSPORT -> duct == TDDucts.transportFrame ? "transport_frame" : duct == TDDucts.transportLinking ? "transport_linking"
                    : duct == TDDucts.transportLongRange ? "transport_long_range" : "transport";
            case CRAFTING -> TDConfig.useFluidTransposer ? "crafting" : "crafting_bucket";
            case ENDER -> "structure";
        };
    }

    private static void addStats(Duct duct, List<Component> text) {

        switch (duct.ductType) {
            case FLUID -> {
                if (duct.type != 3) {
                    text.add(throughput());
                }
            }
            case ITEM -> {
                if (duct == TDDucts.itemEnder || duct == TDDucts.itemEnderOpaque) {
                    text.add(Component.translatable("info.thermaldynamics.emi.warp_cost", TDProps.ENDER_TRANSMIT_COST));
                    text.add(Component.translatable("info.thermaldynamics.emi.warp_energy", DuctUnitEnergyWarp.CAPACITY, DuctUnitEnergyWarp.TRANSFER));
                    text.add(Component.translatable("info.thermaldynamics.emi.warp_unpowered", seconds(60)));
                } else {
                    text.add(Component.translatable("info.thermaldynamics.emi.item_speed", seconds(DuctUnitItem.ductLength(Math.max(0, duct.type)))));
                    if (duct == TDDucts.itemOmni || duct == TDDucts.itemOmniOpaque) {
                        text.add(throughput());
                    }
                }
            }
            default -> {
            }
        }
    }

    private static Component throughput() {

        return Component.translatable("info.thermaldynamics.emi.fluid_throughput", FLUID_THROUGHPUT_WATER, FLUID_THROUGHPUT_MIN, FLUID_THROUGHPUT_MAX);
    }

    /** Seconds per duct at a servo's base speed for a duct of the given length in ticks. */
    private static String seconds(int ticks) {

        return ticks % 20 == 0 ? Integer.toString(ticks / 20) : Float.toString(ticks / 20F);
    }

    private static ResourceLocation id(String path) {

        return new ResourceLocation(ThermalDynamics.MOD_ID, "/info/" + path);
    }

}
