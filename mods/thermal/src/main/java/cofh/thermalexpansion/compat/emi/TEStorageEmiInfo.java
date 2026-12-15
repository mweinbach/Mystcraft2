package cofh.thermalexpansion.compat.emi;

import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.*;
import cofh.thermalexpansion.init.TEStorage;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemCapacitor;
import cofh.thermalexpansion.item.ItemReservoir;
import cofh.thermalexpansion.item.ItemSatchel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import static cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.levelStats;

/**
 * EMI information pages of the Thermal Expansion 1.12 storage (EMI-free text): what each level holds and how the
 * blocks and tools are used.
 */
public final class TEStorageEmiInfo {

    private TEStorageEmiInfo() {

    }

    public static void pages(List<TELegacyEmiInfo.Page> pages) {

        ItemBlockTank tank = (ItemBlockTank) TEStorage.TANK_ITEM.get();
        kind(pages, "tank", tank::create, tank.create(Levels.MAX, true, new FluidStack(Fluids.WATER, 1000)), true,
                List.of(Component.translatable("info.thermalexpansion.storage.tank"), Component.translatable("info.thermalexpansion.emi.tank")),
                level -> StringHelper.format(TileTank.capacity(level, 0)) + " mB, " + StringHelper.format(TileTank.transfer(level)) + " mB/t");
        ItemBlockCache cache = (ItemBlockCache) TEStorage.CACHE_ITEM.get();
        kind(pages, "cache", cache::create, cache.create(Levels.MAX, true), true,
                List.of(Component.translatable("info.thermalexpansion.storage.cache"), Component.translatable("info.thermalexpansion.emi.cache")),
                level -> StringHelper.format(TileCache.capacity(level, 0)));
        ItemBlockStrongbox box = (ItemBlockStrongbox) TEStorage.STRONGBOX_ITEM.get();
        kind(pages, "strongbox", box::create, box.create(Levels.MAX, true), true,
                List.of(Component.translatable("info.thermalexpansion.storage.strongbox"), Component.translatable("info.thermalexpansion.emi.strongbox")),
                level -> TileStrongbox.capacity(level, 0, false) + " slots");
        ItemCapacitor capacitor = (ItemCapacitor) TEStorageItems.CAPACITOR.get();
        kind(pages, "capacitor", (level, creative) -> capacitor.create(level, creative, creative), capacitor.create(Levels.MAX, true, true), false,
                List.of(Component.translatable("info.thermalexpansion.capacitor.a.0"), Component.translatable("info.thermalexpansion.emi.capacitor")),
                level -> StringHelper.getScaledNumber(ItemCapacitor.capacity(level, 0)) + " RF, in " + StringHelper.format(ItemCapacitor.receive(level, false)) + ", out "
                        + StringHelper.format(ItemCapacitor.send(level, false)) + " RF/t");
        ItemReservoir reservoir = (ItemReservoir) TEStorageItems.RESERVOIR.get();
        kind(pages, "reservoir", reservoir::create, reservoir.create(Levels.MAX, true), false,
                List.of(Component.translatable("info.thermalexpansion.reservoir.a.0"), Component.translatable("info.thermalexpansion.emi.reservoir")),
                level -> StringHelper.format(ItemReservoir.capacity(level, 0)) + " mB");
        ItemSatchel satchel = (ItemSatchel) TEStorageItems.SATCHEL.get();
        kind(pages, "satchel", satchel::create, satchel.create(Levels.MAX, true), false,
                List.of(Component.translatable("info.thermalexpansion.satchel.a.0"), Component.translatable("info.thermalexpansion.emi.satchel")),
                level -> ItemSatchel.getSizeInventory(satchel.create(level, false)) + " slots, filter " + ItemSatchel.getFilterSize(satchel.create(level, false)));
        // The Void Satchel shares the satchel's levels page and has its own line there.
        TELegacyEmiInfo.Page levels = pages.get(pages.size() - 1);
        List<ItemStack> stacks = new ArrayList<>(levels.stacks());
        stacks.add(stacks.size() - 1, satchel.createVoid());
        List<Component> text = new ArrayList<>(levels.text());
        text.add(text.size() - 1, Component.translatable("info.thermalexpansion.emi.void").append(": ").append(Component.translatable("info.thermalexpansion.emi.satchel_void")));
        pages.set(pages.size() - 1, new TELegacyEmiInfo.Page(levels.id(), stacks, text));
    }

    interface Creator {

        ItemStack create(int level, boolean creative);

    }

    /** Three pages per kind (EMI does not scroll long text): how it is used, how it is upgraded, and what each level holds. */
    private static void kind(List<TELegacyEmiInfo.Page> pages, String name, Creator creator, ItemStack creativeStack, boolean block, List<Component> usage, IntFunction<String> stats) {

        List<ItemStack> stacks = new ArrayList<>();
        for (int level = 0; level <= Levels.MAX; level++) {
            stacks.add(creator.create(level, false));
        }
        stacks.add(creativeStack);
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/" + name), stacks, new ArrayList<>(usage)));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/" + name + "_upgrades"), stacks,
                List.of(Component.translatable(block ? "info.thermalexpansion.emi.leveled" : "info.thermalexpansion.emi.tools"))));
        List<Component> levels = new ArrayList<>();
        for (int level = 0; level <= Levels.MAX; level++) {
            levels.add(levelStats(level, stats.apply(level)));
        }
        levels.add(creative(name + "_creative"));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/" + name + "_levels"), stacks, levels));
    }

    private static Component creative(String key) {

        return Component.translatable("info.thermalexpansion.level.creative").append(": ").append(Component.translatable("info.thermalexpansion.emi." + key));
    }

}
