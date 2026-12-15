package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.device.BlockDevice1710;
import cofh.thermalexpansion.block.device.TileActivator;
import cofh.thermalexpansion.block.device.TileBreaker;
import cofh.thermalexpansion.gui.container.device.ContainerDevice1710;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Thermal Expansion 1.7.10's Autonomous Activator and Terrain Smasher ({@code BlockDevice} types ACTIVATOR and
 * BREAKER). Blocks {@code thermalexpansion:device_activator} and {@code thermalexpansion:device_breaker}.
 */
public final class TE1710Devices {

    public static final Map<BlockDevice1710.Type, RegistryObject<Block>> DEVICES = new EnumMap<>(BlockDevice1710.Type.class);
    public static final Map<BlockDevice1710.Type, RegistryObject<Item>> DEVICE_ITEMS = new EnumMap<>(BlockDevice1710.Type.class);

    public static final RegistryObject<BlockEntityType<?>> ACTIVATOR_TILE;
    public static final RegistryObject<BlockEntityType<?>> BREAKER_TILE;

    static {
        for (BlockDevice1710.Type type : BlockDevice1710.Type.values()) {
            String id = "device_" + type.id;
            // 1.7.10 BlockDevice: hardness 15, resistance 25 (1.7.10 doubled blast resistance internally; 1.19 does not).
            RegistryObject<Block> block = BLOCKS.register(id, () -> new BlockDevice1710(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).requiresCorrectToolForDrops(),
                    type, () -> (type == BlockDevice1710.Type.ACTIVATOR ? TE1710Devices.ACTIVATOR_TILE : TE1710Devices.BREAKER_TILE).get()));
            DEVICES.put(type, block);
            DEVICE_ITEMS.put(type, ITEMS.register(id, (Supplier<Item>) () -> new BlockItem(block.get(), new Item.Properties().tab(TELegacyParts.TAB))));
        }
        ACTIVATOR_TILE = TILE_ENTITIES.register("device_activator", () -> BlockEntityType.Builder.of(TileActivator::new, DEVICES.get(BlockDevice1710.Type.ACTIVATOR).get()).build(null));
        BREAKER_TILE = TILE_ENTITIES.register("device_breaker", () -> BlockEntityType.Builder.of(TileBreaker::new, DEVICES.get(BlockDevice1710.Type.BREAKER).get()).build(null));
    }

    public static final RegistryObject<MenuType<ContainerDevice1710>> DEVICE_CONTAINER = CONTAINERS.register("device_1710", () -> MenuHelper.create((windowId, inv, data) -> new ContainerDevice1710(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TE1710Devices() {

    }

    public static void register() {

        TEConfig.addServer(TileActivator.CONFIG);
        TEConfig.addServer(TileBreaker.CONFIG);
        TEConfig.addCondition("DeviceBreakerRequireDiamondPickaxe", () -> TileBreaker.requireDiamondPickaxe);
        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(DEVICE_CONTAINER.get(), cofh.thermalexpansion.gui.client.device.GuiDevice1710::new);
                for (BlockDevice1710.Type type : BlockDevice1710.Type.values()) {
                    cofh.thermalexpansion.render.Device1710Model.register(DEVICES.get(type).getId(), type);
                }
            }
        });
    }

}
