package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.workbench.BlockWorkbench;
import cofh.thermalexpansion.block.workbench.TileWorkbench;
import cofh.thermalexpansion.gui.container.workbench.ContainerWorkbench;
import cofh.thermalexpansion.item.ItemSchematic;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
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
 * Thermal Expansion 1.7.10's Machinist's Workbenches (Basic, Hardened, Reinforced, Resonant, Creative) and the
 * Schematic.
 */
public final class TE1710Workbenches {

    public static final Map<BlockWorkbench.Type, RegistryObject<Block>> WORKBENCHES = new EnumMap<>(BlockWorkbench.Type.class);
    public static final Map<BlockWorkbench.Type, RegistryObject<Item>> WORKBENCH_ITEMS = new EnumMap<>(BlockWorkbench.Type.class);

    static {
        for (BlockWorkbench.Type type : BlockWorkbench.Type.values()) {
            String id = "workbench_" + type.id();
            RegistryObject<Block> block = BLOCKS.register(id, () -> new BlockWorkbench(of(Material.METAL).sound(SoundType.METAL).strength(type.hardness, type.resistance).requiresCorrectToolForDrops(), type, () -> TE1710Workbenches.WORKBENCH_TILE.get()));
            WORKBENCHES.put(type, block);
            WORKBENCH_ITEMS.put(type, ITEMS.register(id, (Supplier<Item>) () -> new BlockItem(block.get(), new Item.Properties().tab(TELegacyParts.TAB).rarity(type == BlockWorkbench.Type.CREATIVE ? Rarity.EPIC : type == BlockWorkbench.Type.RESONANT ? Rarity.RARE : type == BlockWorkbench.Type.BASIC ? Rarity.COMMON : Rarity.UNCOMMON)) {

                @Override
                public void appendHoverText(ItemStack stack, @javax.annotation.Nullable net.minecraft.world.level.Level level, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {

                    tooltip.add(net.minecraft.network.chat.Component.translatable("info.thermalexpansion.workbench").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }));
        }
    }

    public static final RegistryObject<Item> SCHEMATIC = ITEMS.register("schematic", (Supplier<Item>) () -> new ItemSchematic(new Item.Properties().tab(TELegacyParts.TAB)));

    public static final RegistryObject<BlockEntityType<?>> WORKBENCH_TILE = TILE_ENTITIES.register("workbench", () -> BlockEntityType.Builder.of(TileWorkbench::new,
            WORKBENCHES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<MenuType<ContainerWorkbench>> WORKBENCH_CONTAINER = CONTAINERS.register("workbench", () -> MenuHelper.create((windowId, inv, data) -> new ContainerWorkbench(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TE1710Workbenches() {

    }

    public static void register() {

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(WORKBENCH_CONTAINER.get(), cofh.thermalexpansion.gui.client.workbench.GuiWorkbench::new);
            }
        });
    }

}
