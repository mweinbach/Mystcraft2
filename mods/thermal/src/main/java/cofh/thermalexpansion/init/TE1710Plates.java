package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.block.plate.ItemBlockPlate;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import cofh.thermalexpansion.block.plate.TilePlateCharge;
import cofh.thermalexpansion.block.plate.TilePlateExcursion;
import cofh.thermalexpansion.block.plate.TilePlateImpulse;
import cofh.thermalexpansion.block.plate.TilePlateSignal;
import cofh.thermalexpansion.block.plate.TilePlateTeleporter;
import cofh.thermalexpansion.block.plate.TilePlateTranslocate;
import cofh.thermalexpansion.block.simple.BlockAirForce;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.inventory.MenuType;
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
 * Thermal Expansion 1.7.10's Plates (Frame, Redstone, Impulse, Translocation, Charge, Excursion, Teleport) and the
 * Excursion Plate's force beam block.
 */
public final class TE1710Plates {

    public static final RegistryObject<Block> AIR_FORCE = BLOCKS.register("air_force", () -> new BlockAirForce(of(Material.STRUCTURAL_AIR).noCollission().noLootTable().air()));

    public static final Map<BlockPlate.Type, RegistryObject<Block>> PLATES = new EnumMap<>(BlockPlate.Type.class);
    public static final Map<BlockPlate.Type, RegistryObject<Item>> PLATE_ITEMS = new EnumMap<>(BlockPlate.Type.class);

    public static final RegistryObject<BlockEntityType<?>> PLATE_FRAME_TILE = tile(BlockPlate.Type.FRAME, (pos, state) -> new TilePlateBase(TE1710Plates.PLATE_FRAME_TILE.get(), pos, state));
    public static final RegistryObject<BlockEntityType<?>> PLATE_SIGNAL_TILE = tile(BlockPlate.Type.SIGNAL, TilePlateSignal::new);
    public static final RegistryObject<BlockEntityType<?>> PLATE_IMPULSE_TILE = tile(BlockPlate.Type.IMPULSE, TilePlateImpulse::new);
    public static final RegistryObject<BlockEntityType<?>> PLATE_TRANSLOCATE_TILE = tile(BlockPlate.Type.TRANSLOCATE, TilePlateTranslocate::new);
    public static final RegistryObject<BlockEntityType<?>> PLATE_CHARGE_TILE = tile(BlockPlate.Type.CHARGE, TilePlateCharge::new);
    public static final RegistryObject<BlockEntityType<?>> PLATE_EXCURSION_TILE = tile(BlockPlate.Type.EXCURSION, TilePlateExcursion::new);
    public static final RegistryObject<BlockEntityType<?>> PLATE_TELEPORT_TILE = tile(BlockPlate.Type.TELEPORT, TilePlateTeleporter::new);

    public static final RegistryObject<MenuType<ContainerPlate>> PLATE_CONTAINER = CONTAINERS.register("plate", () -> MenuHelper.create((windowId, inv, data) -> new ContainerPlate(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    static {
        tileClass(BlockPlate.Type.FRAME, TilePlateBase.class, () -> PLATE_FRAME_TILE.get());
        tileClass(BlockPlate.Type.SIGNAL, TilePlateSignal.class, () -> PLATE_SIGNAL_TILE.get());
        tileClass(BlockPlate.Type.IMPULSE, TilePlateImpulse.class, () -> PLATE_IMPULSE_TILE.get());
        tileClass(BlockPlate.Type.TRANSLOCATE, TilePlateTranslocate.class, () -> PLATE_TRANSLOCATE_TILE.get());
        tileClass(BlockPlate.Type.CHARGE, TilePlateCharge.class, () -> PLATE_CHARGE_TILE.get());
        tileClass(BlockPlate.Type.EXCURSION, TilePlateExcursion.class, () -> PLATE_EXCURSION_TILE.get());
        tileClass(BlockPlate.Type.TELEPORT, TilePlateTeleporter.class, () -> PLATE_TELEPORT_TILE.get());
    }

    private TE1710Plates() {

    }

    private static RegistryObject<BlockEntityType<?>> tile(BlockPlate.Type type, BlockEntityType.BlockEntitySupplier<?> factory) {

        return TILE_ENTITIES.register("plate_" + type.id(), () -> BlockEntityType.Builder.of(factory, PLATES.get(type).get()).build(null));
    }

    private static void tileClass(BlockPlate.Type type, Class<?> tileClass, Supplier<BlockEntityType<?>> tileType) {

        String id = "plate_" + type.id();
        RegistryObject<Block> block = BLOCKS.register(id, () -> new BlockPlate(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).noOcclusion().noCollission().requiresCorrectToolForDrops(), type, tileClass, tileType));
        PLATES.put(type, block);
        PLATE_ITEMS.put(type, ITEMS.register(id, (Supplier<Item>) () -> new ItemBlockPlate(block.get(), new Item.Properties().tab(TELegacyParts.TAB))));
    }

    public static void register() {

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(PLATE_CONTAINER.get(), cofh.thermalexpansion.gui.client.plate.GuiPlate::create);
                for (BlockPlate.Type type : BlockPlate.Type.values()) {
                    cofh.thermalexpansion.render.PlateModel.register(PLATES.get(type).getId(), type);
                }
            }
        });
    }

}
