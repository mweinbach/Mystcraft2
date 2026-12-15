package cofh.thermalexpansion.init;

import cofh.core.block.TileBlockCoFH;
import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.ender.ItemBlockTesseract;
import cofh.thermalexpansion.block.ender.TesseractRegistry;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.compat.emi.TELegacyEmiInfo;
import cofh.thermalexpansion.gui.container.ender.ContainerTesseract;
import cofh.thermalexpansion.network.TesseractPackets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.List;
import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * The Tesseract ({@code thermalexpansion:tesseract}) and its frames ({@code frame_tesseract_empty},
 * {@code frame_tesseract_full}) from Thermal Expansion 4 (1.7.10); 1.12 had no Tesseract.
 */
public final class TETesseract {

    public static final String ID_TESSERACT = "tesseract";

    public static final RegistryObject<Block> TESSERACT = BLOCKS.register(ID_TESSERACT, () -> new TileBlockCoFH(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 2000.0F).noOcclusion().requiresCorrectToolForDrops(), TileTesseract.class, () -> TETesseract.TESSERACT_TILE.get()) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.ender.tesseract.name";
        }
    });
    public static final RegistryObject<Item> TESSERACT_ITEM = ITEMS.register(ID_TESSERACT, (Supplier<Item>) () -> new ItemBlockTesseract(TESSERACT.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<Item> FRAME_EMPTY = ITEMS.register("frame_tesseract_empty", (Supplier<Item>) () -> frame("tile.thermalexpansion.frame.tesseractEmpty.name"));
    public static final RegistryObject<Item> FRAME_FULL = ITEMS.register("frame_tesseract_full", (Supplier<Item>) () -> frame("tile.thermalexpansion.frame.tesseractFull.name"));
    public static final RegistryObject<BlockEntityType<?>> TESSERACT_TILE = TILE_ENTITIES.register(ID_TESSERACT, () -> BlockEntityType.Builder.of(TileTesseract::new, TESSERACT.get()).build(null));
    public static final RegistryObject<MenuType<ContainerTesseract>> TESSERACT_CONTAINER = CONTAINERS.register(ID_TESSERACT, () -> MenuHelper.create((windowId, inv, data) -> new ContainerTesseract(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TETesseract() {

    }

    /** 1.7.10's Tesseract Frames were frame blocks; here they are items (they were only crafting components). */
    private static Item frame(String key) {

        return new Item(new Item.Properties().tab(TELegacyParts.TAB).rarity(Rarity.UNCOMMON)) {

            @Override
            public String getDescriptionId() {

                return key;
            }
        };
    }

    public static void register() {

        TesseractPackets.register();
        TELegacyEmiInfo.add(TETesseract::emiPages);
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @SuppressWarnings ("unchecked")
            public void commonSetup() {

                // The Tesseract takes part in Fabric transactions itself rather than through cofh.lib's journal.
                BlockEntityType<TileTesseract> type = (BlockEntityType<TileTesseract>) TESSERACT_TILE.get();
                team.reborn.energy.api.EnergyStorage.SIDED.registerForBlockEntity((tile, dir) -> tile.fabricEnergy, type);
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity((tile, dir) -> tile.fabricFluid, type);
                net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.registerForBlockEntity((tile, dir) -> tile.fabricItems, type);
                ServerLifecycleEvents.SERVER_STOPPED.register(server -> TesseractRegistry.clear());
                ServerLifecycleEvents.SERVER_STARTING.register(server -> TesseractRegistry.clear());
            }

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                cofh.thermalexpansion.render.TesseractClient.register();
            }
        });
    }

    /** Three short pages (EMI cuts long information text). */
    static void emiPages(List<TELegacyEmiInfo.Page> pages) {

        List<ItemStack> stacks = List.of(new ItemStack(TESSERACT_ITEM.get()), new ItemStack(FRAME_EMPTY.get()), new ItemStack(FRAME_FULL.get()));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation(MOD_ID, "/info/tesseract"), stacks,
                List.of(Component.translatable("info.thermalexpansion.ender.tesseract.0"),
                        Component.translatable("info.thermalexpansion.ender.tesseract.1"),
                        Component.translatable("info.thermalexpansion.emi.tesseract.0"))));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation(MOD_ID, "/info/tesseract_modes"), stacks,
                List.of(Component.translatable("info.thermalexpansion.emi.tesseract.1"))));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation(MOD_ID, "/info/tesseract_frequencies"), stacks,
                List.of(Component.translatable("info.thermalexpansion.emi.tesseract.2"))));
    }

}
