package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermal.lib.block.StorageCellBlock;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.storage.ItemBlockCell;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.gui.container.storage.ContainerCell;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Energy Cells ({@code thermalexpansion:cell}): one block for every level, as in 1.12.
 */
public final class TECells {

    public static final String ID_CELL = "cell";

    public static final RegistryObject<Block> CELL = BLOCKS.register(ID_CELL, () -> new StorageCellBlock(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).noOcclusion().requiresCorrectToolForDrops(), TileCell.class, () -> TECells.CELL_TILE.get()) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.storage.cell.name";
        }
    });
    public static final RegistryObject<Item> CELL_ITEM = ITEMS.register(ID_CELL, (Supplier<Item>) () -> new ItemBlockCell(CELL.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<Item> FRAME_CELL = ITEMS.register("frame_cell", (Supplier<Item>) () -> new Item(new Item.Properties().tab(TELegacyParts.TAB)) {

        @Override
        public String getDescriptionId() {

            return "item.thermalexpansion.frame.frameCell.name";
        }
    });
    /** 1.12 classic-crafting frames: Hardened (frameCell1), Reinforced/Signalum/Resonant empty and filled. */
    public static final String[] CLASSIC_FRAMES = {"frame_cell_hardened", "frame_cell_reinforced", "frame_cell_reinforced_filled", "frame_cell_signalum", "frame_cell_signalum_filled", "frame_cell_resonant", "frame_cell_resonant_filled"};
    private static final String[] CLASSIC_KEYS = {"frameCell1", "frameCell2", "frameCell2Filled", "frameCell3", "frameCell3Filled", "frameCell4", "frameCell4Filled"};
    private static final int[] CLASSIC_TIERS = {1, 2, 2, 3, 3, 4, 4};

    static {
        for (int i = 0; i < CLASSIC_FRAMES.length; i++) {
            String key = "item.thermalexpansion.frame." + CLASSIC_KEYS[i] + ".name";
            net.minecraft.world.item.Rarity rarity = CLASSIC_TIERS[i] == 4 ? net.minecraft.world.item.Rarity.RARE : CLASSIC_TIERS[i] >= 2 ? net.minecraft.world.item.Rarity.UNCOMMON : net.minecraft.world.item.Rarity.COMMON;
            ITEMS.register(CLASSIC_FRAMES[i], (Supplier<Item>) () -> new Item(new Item.Properties().tab(TELegacyParts.TAB).rarity(rarity)) {

                @Override
                public String getDescriptionId() {

                    return key;
                }
            });
        }
    }

    public static final RegistryObject<BlockEntityType<?>> CELL_TILE = TILE_ENTITIES.register(ID_CELL, () -> BlockEntityType.Builder.of(TileCell::new, CELL.get()).build(null));
    public static final RegistryObject<MenuType<ContainerCell>> CELL_CONTAINER = CONTAINERS.register(ID_CELL, () -> MenuHelper.create((windowId, inv, data) -> new ContainerCell(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TECells() {

    }

    public static void register() {

        TEConfig.addServer(TileCell.CONFIG);
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(CELL_CONTAINER.get(), cofh.thermalexpansion.gui.client.storage.GuiCell::new);
                cofh.thermalexpansion.render.LegacyModels.register(CELL.getId(), cofh.thermalexpansion.render.CellModel.sprites(), cofh.thermalexpansion.render.CellModel::new);
                cofh.thermalexpansion.render.LegacyModels.register(FRAME_CELL.getId(), cofh.thermalexpansion.render.CellModel.sprites(), cofh.thermalexpansion.render.CellModel::frame);
                for (int i = 0; i < CLASSIC_FRAMES.length; i++) {
                    cofh.thermalexpansion.render.LegacyModels.register(new net.minecraft.resources.ResourceLocation(MOD_ID, CLASSIC_FRAMES[i]), cofh.thermalexpansion.render.CellModel.sprites(),
                            cofh.thermalexpansion.render.CellModel.frame(CLASSIC_TIERS[i], CLASSIC_FRAMES[i].endsWith("_filled")));
                }
            }
        });
    }

}
