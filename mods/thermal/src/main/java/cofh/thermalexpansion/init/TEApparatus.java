package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.apparatus.BlockApparatus;
import cofh.thermalexpansion.block.apparatus.ItemBlockApparatus;
import cofh.thermalexpansion.block.apparatus.TileCollector;
import cofh.thermalexpansion.gui.container.apparatus.ContainerCollector;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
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
 * Thermal Expansion 1.12's apparatus ({@code block/apparatus}) that modern Thermal lacks: the Acquisition Apparatus
 * ({@code thermalexpansion:apparatus_collector}). The 1.12 Breaker is the single Terrain Smasher block of the 1.7.10
 * port ({@code thermalexpansion:device_breaker}).
 */
public final class TEApparatus {

    public static final RegistryObject<Block> COLLECTOR = BLOCKS.register(id(TileCollector.TYPE), () -> new BlockApparatus(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).requiresCorrectToolForDrops(), TileCollector.TYPE, TileCollector.class, () -> TEApparatus.COLLECTOR_TILE.get()));
    public static final RegistryObject<Item> COLLECTOR_ITEM = ITEMS.register(id(TileCollector.TYPE), (Supplier<Item>) () -> new ItemBlockApparatus((BlockApparatus) COLLECTOR.get(), new Item.Properties().tab(TELegacyParts.TAB)));

    public static final RegistryObject<BlockEntityType<?>> COLLECTOR_TILE = TILE_ENTITIES.register(id(TileCollector.TYPE), () -> BlockEntityType.Builder.of(TileCollector::new, COLLECTOR.get()).build(null));
    public static final RegistryObject<MenuType<ContainerCollector>> COLLECTOR_CONTAINER = CONTAINERS.register(id(TileCollector.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerCollector(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TEApparatus() {

    }

    static String id(String type) {

        return "apparatus_" + type;
    }

    public static List<RegistryObject<Block>> apparatus() {

        return List.of(COLLECTOR);
    }

    public static void register() {

        cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.add(cofh.thermalexpansion.compat.emi.TEApparatusEmiInfo::pages);

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(COLLECTOR_CONTAINER.get(), cofh.thermalexpansion.gui.client.apparatus.GuiCollector::new);
                for (RegistryObject<Block> block : apparatus()) {
                    String type = ((BlockApparatus) block.get()).getType();
                    cofh.thermalexpansion.render.LegacyModels.register(block.getId(), cofh.thermalexpansion.render.ApparatusModel.sprites(type), cofh.thermalexpansion.render.ApparatusModel.factory(type));
                }
            }
        });
    }

}
