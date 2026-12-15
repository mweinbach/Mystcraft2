package cofh.thermalexpansion.compat.emi;

import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.ItemBlockCell;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.init.TECells;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Text of the EMI information pages of the legacy modules (free of EMI types so GameTests can check it). Parts add
 * their pages with {@link #add}.
 */
public final class TELegacyEmiInfo {

    public record Page(ResourceLocation id, List<ItemStack> stacks, List<Component> text) {

    }

    public interface Source {

        void pages(List<Page> pages);

    }

    private static final List<Source> SOURCES = new ArrayList<>();

    static {
        add(TELegacyEmiInfo::cells);
        add(TELegacyEmiInfo::kits);
    }

    private TELegacyEmiInfo() {

    }

    public static void add(Source source) {

        SOURCES.add(source);
    }

    public static List<Page> pages() {

        List<Page> pages = new ArrayList<>();
        SOURCES.forEach(s -> s.pages(pages));
        return pages;
    }

    /** One line per level: "Resonant: 50M RF, 25,000 RF/t". */
    public static Component levelStats(int level, String stats) {

        return Component.translatable("info.thermalexpansion.level." + level).append(": " + stats);
    }

    static void cells(List<Page> pages) {

        ItemBlockCell item = (ItemBlockCell) TECells.CELL_ITEM.get();
        List<ItemStack> stacks = new ArrayList<>();
        List<Component> text = new ArrayList<>();
        text.add(Component.translatable("info.thermalexpansion.storage.cell"));
        text.add(Component.translatable("info.thermalexpansion.emi.leveled"));
        for (int level = 0; level <= Levels.MAX; level++) {
            stacks.add(item.create(level, false));
            text.add(levelStats(level, StringHelper.getScaledNumber(TileCell.capacity(level)) + " RF, " + StringHelper.format(TileCell.transfer(level)) + " RF/t"));
        }
        stacks.add(item.create(Levels.MAX, true));
        text.add(Component.translatable("info.thermalexpansion.level.creative").append(": ").append(Component.translatable("info.thermalexpansion.emi.cell_creative")));
        pages.add(new Page(new ResourceLocation("thermalexpansion", "/info/cell"), stacks, text));
    }

    static void kits(List<Page> pages) {

        List<ItemStack> stacks = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof IUpgradeItem) {
                stacks.add(new ItemStack(item));
            }
        }
        pages.add(new Page(new ResourceLocation("thermalfoundation", "/info/kits"), stacks, List.of(
                Component.translatable("info.thermalfoundation.upgrade.incremental.0"),
                Component.translatable("info.thermalfoundation.upgrade.incremental.1"),
                Component.translatable("info.thermalfoundation.upgrade.full.0"),
                Component.translatable("info.thermalfoundation.upgrade.full.1"),
                Component.translatable("info.thermalfoundation.upgrade.creative.0"),
                Component.translatable("info.thermalfoundation.emi.kits"))));
    }

}
