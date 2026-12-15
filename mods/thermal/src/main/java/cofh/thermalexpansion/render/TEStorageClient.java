package cofh.thermalexpansion.render;

import cofh.lib.fluid.FluidStack;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.init.TEStorage;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemCapacitor;
import cofh.thermalexpansion.item.ItemLegacyMulti;
import cofh.thermalexpansion.item.ItemReservoir;
import cofh.thermalexpansion.item.ItemSatchel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;

/**
 * Client setup of the Thermal Expansion 1.12 storage blocks and items: screens, legacy models, block entity renderers
 * and item colors.
 */
@Environment (EnvType.CLIENT)
public final class TEStorageClient {

    private TEStorageClient() {

    }

    @SuppressWarnings ("unchecked")
    public static void setup() {

        MenuScreens.register(TEStorage.TANK_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiTank::new);
        MenuScreens.register(TEStorage.STRONGBOX_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiStrongbox::new);
        MenuScreens.register(TEStorage.CACHE_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiCache::new);
        LegacyModels.register(TEStorage.TANK.getId(), TankModel.sprites(), TankModel::new);
        LegacyModels.register(TEStorage.CACHE.getId(), CacheModel.sprites(), CacheModel::new);
        BlockEntityRenderers.register((BlockEntityType<cofh.thermalexpansion.block.storage.TileCache>) TEStorage.CACHE_TILE.get(), RenderCache::new);
        BlockEntityRenderers.register((BlockEntityType<cofh.thermalexpansion.block.storage.TileStrongbox>) TEStorage.STRONGBOX_TILE.get(), RenderStrongbox::new);
        RenderStrongbox.registerItemRenderer(TEStorage.STRONGBOX_ITEM.get());

        MenuScreens.register(TEStorageItems.SATCHEL_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiSatchel::new);
        MenuScreens.register(TEStorageItems.SATCHEL_FILTER_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiSatchelFilter::new);
        registerItemModels();
    }

    private static final String ITEM = "thermalexpansion:item/";
    private static final String[] TIERS = {"0", "1", "2", "3", "4", "c"};

    private static int tint(ItemStack stack, int index) {

        return ItemLegacyMulti.hasColor(stack, index) ? 0xFF000000 | ItemLegacyMulti.getColor(stack, index) : 0xFFFFFFFF;
    }

    private static String tier(ItemStack stack) {

        return Levels.isCreative(stack) ? "c" : TIERS[Levels.getLevel(stack)];
    }

    /** 1.12 {@code blockstates/capacitor.json}, {@code satchel.json} and {@code ModelReservoir}. */
    private static void registerItemModels() {

        List<ResourceLocation> capacitor = new ArrayList<>();
        for (String t : TIERS) {
            capacitor.add(new ResourceLocation(ITEM + "capacitor/capacitor_" + t));
        }
        for (int active = 0; active < 2; active++) {
            for (int mode = 0; mode < 3; mode++) {
                capacitor.add(new ResourceLocation(ITEM + "capacitor/capacitor_mode_" + active + "_" + mode));
            }
        }
        capacitor.add(new ResourceLocation(ITEM + "capacitor/capacitor_color_0"));
        LegacyItemModel.register(TEStorageItems.CAPACITOR.getId(), capacitor, stack -> {
            ItemCapacitor item = (ItemCapacitor) stack.getItem();
            List<LegacyItemModel.Layer> layers = new ArrayList<>();
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "capacitor/capacitor_" + tier(stack))));
            int active = item.getEnergyStored(stack) > 0 && item.isActive(stack) ? 1 : 0;
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "capacitor/capacitor_mode_" + active + "_" + Math.min(item.getMode(stack), 2))));
            if (ItemLegacyMulti.hasColor(stack, 0)) {
                layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "capacitor/capacitor_color_0"), tint(stack, 0)));
            }
            return new LegacyItemModel.Look(layers, FluidStack.EMPTY, null);
        });

        List<ResourceLocation> reservoir = new ArrayList<>();
        for (String t : TIERS) {
            reservoir.add(new ResourceLocation(ITEM + "reservoir/reservoir_" + t));
        }
        for (int active = 0; active < 2; active++) {
            for (int mode = 0; mode < 2; mode++) {
                reservoir.add(new ResourceLocation(ITEM + "reservoir/reservoir_mode_" + active + "_" + mode));
            }
        }
        reservoir.add(new ResourceLocation(ITEM + "reservoir/reservoir_color_0"));
        reservoir.add(new ResourceLocation(ITEM + "reservoir/reservoir_mask"));
        LegacyItemModel.register(TEStorageItems.RESERVOIR.getId(), reservoir, stack -> {
            ItemReservoir item = (ItemReservoir) stack.getItem();
            List<LegacyItemModel.Layer> layers = new ArrayList<>();
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "reservoir/reservoir_" + tier(stack))));
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "reservoir/reservoir_mode_" + (item.isActive(stack) ? 1 : 0) + "_" + Math.min(item.getMode(stack), 1))));
            if (ItemLegacyMulti.hasColor(stack, 0)) {
                layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "reservoir/reservoir_color_0"), tint(stack, 0)));
            }
            return new LegacyItemModel.Look(layers, item.getFluid(stack), new ResourceLocation(ITEM + "reservoir/reservoir_mask"));
        });

        List<ResourceLocation> satchel = new ArrayList<>();
        for (String t : new String[]{"0", "1", "2", "3", "4", "c", "v"}) {
            satchel.add(new ResourceLocation(ITEM + "satchel/satchel_" + t));
        }
        for (String access : new String[]{"public", "friends", "team", "private"}) {
            satchel.add(new ResourceLocation(ITEM + "satchel/satchel_access_" + access));
        }
        satchel.add(new ResourceLocation(ITEM + "satchel/satchel_color_0"));
        satchel.add(new ResourceLocation(ITEM + "satchel/satchel_color_1"));
        LegacyItemModel.register(TEStorageItems.SATCHEL.getId(), satchel, stack -> {
            List<LegacyItemModel.Layer> layers = new ArrayList<>();
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "satchel/satchel_" + (ItemSatchel.isVoid(stack) ? "v" : tier(stack)))));
            layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "satchel/satchel_access_" + ItemSatchel.access(stack).name().toLowerCase(java.util.Locale.ROOT))));
            if (ItemLegacyMulti.hasColor(stack, 0)) {
                layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "satchel/satchel_color_0"), tint(stack, 0)));
            }
            if (ItemLegacyMulti.hasColor(stack, 1)) {
                layers.add(new LegacyItemModel.Layer(new ResourceLocation(ITEM + "satchel/satchel_color_1"), tint(stack, 1)));
            }
            return new LegacyItemModel.Look(layers, FluidStack.EMPTY, null);
        });
    }

}
