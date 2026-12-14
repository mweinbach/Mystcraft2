package cofh.thermaldynamics.init;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.block.ItemBlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers one block, block item and block entity type per duct ({@code thermaldynamics:<name>}).
 */
public class TDBlocks {

    public static final List<BlockDuct> blockDuct = new ArrayList<>();

    private TDBlocks() {

    }

    public static void register() {

        for (Duct duct : TDDucts.getSortedDucts()) {
            ResourceLocation id = new ResourceLocation(ThermalDynamics.MOD_ID, duct.name);
            BlockDuct block = Registry.register(Registry.BLOCK, id, new BlockDuct(duct));
            duct.block = block;
            blockDuct.add(block);
            Registry.register(Registry.ITEM, id, new ItemBlockDuct(block, new Item.Properties().tab(TDItems.tabCommon)));
            duct.tileType = Registry.register(Registry.BLOCK_ENTITY_TYPE, id, FabricBlockEntityTypeBuilder.<TileGrid>create((pos, state) -> duct.factory.createTileEntity(duct, pos, state), block).build());
        }
    }

}
