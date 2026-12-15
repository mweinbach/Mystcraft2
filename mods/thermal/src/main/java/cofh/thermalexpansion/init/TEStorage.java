package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.storage.*;
import cofh.thermalexpansion.gui.container.storage.ContainerStrongbox;
import cofh.thermalexpansion.block.storage.BlockTank;
import cofh.thermalexpansion.block.storage.ItemBlockTank;
import cofh.thermalexpansion.block.storage.TileTank;
import cofh.thermalexpansion.gui.container.storage.ContainerTank;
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
 * Thermal Expansion 1.12's tiered storage: Portable Tank ({@code thermalexpansion:tank}), Cache
 * ({@code thermalexpansion:cache}) and Strongbox ({@code thermalexpansion:strongbox}) blocks, one block for every level
 * as in 1.12, and the Flux Capacitor, Reservoir and Satchel items ({@link TEStorageItems}).
 */
public final class TEStorage {

    public static final String ID_TANK = "tank";

    public static final RegistryObject<Block> TANK = BLOCKS.register(ID_TANK, () -> new BlockTank(of(Material.GLASS).sound(SoundType.GLASS).strength(15.0F, 25.0F).noOcclusion().requiresCorrectToolForDrops(), () -> TEStorage.TANK_TILE.get()));
    public static final RegistryObject<Item> TANK_ITEM = ITEMS.register(ID_TANK, (Supplier<Item>) () -> new ItemBlockTank(TANK.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<BlockEntityType<?>> TANK_TILE = TILE_ENTITIES.register(ID_TANK, () -> BlockEntityType.Builder.of(TileTank::new, TANK.get()).build(null));
    public static final RegistryObject<MenuType<ContainerTank>> TANK_CONTAINER = CONTAINERS.register(ID_TANK, () -> MenuHelper.create((windowId, inv, data) -> new ContainerTank(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    public static final String ID_CACHE = "cache";

    public static final RegistryObject<Block> CACHE = BLOCKS.register(ID_CACHE, () -> new BlockCache(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).requiresCorrectToolForDrops(), () -> TEStorage.CACHE_TILE.get()));
    public static final RegistryObject<Item> CACHE_ITEM = ITEMS.register(ID_CACHE, (Supplier<Item>) () -> new ItemBlockCache(CACHE.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<BlockEntityType<?>> CACHE_TILE = TILE_ENTITIES.register(ID_CACHE, () -> BlockEntityType.Builder.of(TileCache::new, CACHE.get()).build(null));
    public static final RegistryObject<MenuType<cofh.thermalexpansion.gui.container.storage.ContainerCache>> CACHE_CONTAINER = CONTAINERS.register(ID_CACHE, () -> MenuHelper.create((windowId, inv, data) -> new cofh.thermalexpansion.gui.container.storage.ContainerCache(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    public static final String ID_STRONGBOX = "strongbox";

    public static final RegistryObject<Block> STRONGBOX = BLOCKS.register(ID_STRONGBOX, () -> new BlockStrongbox(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).noOcclusion().requiresCorrectToolForDrops(), () -> TEStorage.STRONGBOX_TILE.get()));
    public static final RegistryObject<Item> STRONGBOX_ITEM = ITEMS.register(ID_STRONGBOX, (Supplier<Item>) () -> new ItemBlockStrongbox(STRONGBOX.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    public static final RegistryObject<BlockEntityType<?>> STRONGBOX_TILE = TILE_ENTITIES.register(ID_STRONGBOX, () -> BlockEntityType.Builder.of(TileStrongbox::new, STRONGBOX.get()).build(null));
    public static final RegistryObject<MenuType<ContainerStrongbox>> STRONGBOX_CONTAINER = CONTAINERS.register(ID_STRONGBOX, () -> MenuHelper.create((windowId, inv, data) -> new ContainerStrongbox(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    static {
        cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.add(cofh.thermalexpansion.compat.emi.TEStorageEmiInfo::pages);
    }

    private TEStorage() {

    }

    public static void register() {

        TEConfig.addServer(TileTank.CONFIG);
        TEConfig.addServer(TileCache.CONFIG);
        TEConfig.addServer(TileStrongbox.CONFIG);
        TEStorageItems.register();
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            public void commonSetup() {

                BlockCache.registerAttack();
            }

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                cofh.thermalexpansion.render.TEStorageClient.setup();
            }
        });
    }

}
