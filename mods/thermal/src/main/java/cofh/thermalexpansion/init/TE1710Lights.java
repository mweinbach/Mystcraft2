package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.light.BlockLight;
import cofh.thermalexpansion.block.light.ItemBlockLight;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.gui.container.light.ContainerLight;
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
 * Thermal Expansion 1.7.10's lights (Glowstone Illuminator, Lumium Lamp, Radiant Lumium Lamp; also 1.12's unfinished
 * {@code BlockLight}) and the Illuminator Frame.
 */
public final class TE1710Lights {

    public static final Map<BlockLight.Type, RegistryObject<Block>> LIGHTS = new EnumMap<>(BlockLight.Type.class);
    public static final Map<BlockLight.Type, RegistryObject<Item>> LIGHT_ITEMS = new EnumMap<>(BlockLight.Type.class);

    static {
        for (BlockLight.Type type : BlockLight.Type.values()) {
            RegistryObject<Block> block = BLOCKS.register(type.id, () -> new BlockLight(of(Material.BUILDABLE_GLASS).sound(SoundType.GLASS).strength(3.0F, 150.0F).noOcclusion(), type, () -> TE1710Lights.LIGHT_TILE.get()));
            LIGHTS.put(type, block);
            LIGHT_ITEMS.put(type, ITEMS.register(type.id, (Supplier<Item>) () -> new ItemBlockLight(block.get(), new Item.Properties().tab(TELegacyParts.TAB))));
        }
    }

    public static final RegistryObject<Item> FRAME_ILLUMINATOR = ITEMS.register("frame_illuminator", (Supplier<Item>) () -> new Item(new Item.Properties().tab(TELegacyParts.TAB)) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.frame.illuminator.name";
        }
    });

    public static final RegistryObject<BlockEntityType<?>> LIGHT_TILE = TILE_ENTITIES.register("light", () -> BlockEntityType.Builder.of(TileLight::new,
            LIGHTS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<MenuType<ContainerLight>> LIGHT_CONTAINER = CONTAINERS.register("light", () -> MenuHelper.create((windowId, inv, data) -> new ContainerLight(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TE1710Lights() {

    }

    public static void register() {

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(LIGHT_CONTAINER.get(), cofh.thermalexpansion.gui.client.light.GuiLight::new);
                for (BlockLight.Type type : BlockLight.Type.values()) {
                    cofh.thermalexpansion.render.LightModel.register(LIGHTS.get(type).getId(), type);
                }
            }
        });
    }

}
