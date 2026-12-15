package cofh.thermalexpansion.compat.emi;

import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import cofh.thermalexpansion.init.TE1710Sponges;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * EMI information pages of the Thermal Expansion 1.7.10 blocks (EMI-free text, added to {@link TELegacyEmiInfo}).
 */
public final class TE1710EmiInfo {

    private TE1710EmiInfo() {

    }

    public static void register() {

        TELegacyEmiInfo.add(pages -> pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/sponge"),
                List.of(new ItemStack(TE1710Sponges.SPONGE_BASIC_ITEM.get()), new ItemStack(TE1710Sponges.SPONGE_MAGMATIC_ITEM.get()), new ItemStack(TE1710Sponges.SPONGE_CREATIVE_ITEM.get())),
                List.of(Component.translatable("info.thermalexpansion.emi.sponge")))));
        TELegacyEmiInfo.add(pages -> {
            for (BlockPlate.Type type : BlockPlate.Type.values()) {
                if (type == BlockPlate.Type.FRAME) {
                    continue;
                }
                pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/plate_" + type.id()), List.of(new ItemStack(TE1710Plates.PLATE_ITEMS.get(type).get())),
                        List.of(Component.translatable("info.thermalexpansion.emi.plate." + type.id()), Component.translatable("info.thermalexpansion.emi.plate"))));
            }
        });
        TELegacyEmiInfo.add(pages -> {
            List<ItemStack> stacks = new java.util.ArrayList<>();
            for (cofh.thermalexpansion.block.light.BlockLight.Type type : cofh.thermalexpansion.block.light.BlockLight.Type.values()) {
                for (int style = 0; style < cofh.thermalexpansion.block.light.LightShapes.STYLES; style++) {
                    stacks.add(cofh.thermalexpansion.block.light.ItemBlockLight.setDefaultTag(new ItemStack(cofh.thermalexpansion.init.TE1710Lights.LIGHT_ITEMS.get(type).get()), style));
                }
            }
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/light"), stacks,
                    List.of(Component.translatable("info.thermalexpansion.emi.light"), Component.translatable("info.thermalexpansion.emi.light_styles"))));
        });
        TELegacyEmiInfo.add(pages -> {
            List<ItemStack> stacks = new java.util.ArrayList<>();
            cofh.thermalexpansion.init.TE1710Workbenches.WORKBENCH_ITEMS.values().forEach(item -> stacks.add(new ItemStack(item.get())));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/workbench"), stacks, List.of(Component.translatable("info.thermalexpansion.emi.workbench"))));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/schematic"), List.of(new ItemStack(cofh.thermalexpansion.init.TE1710Workbenches.SCHEMATIC.get())),
                    List.of(Component.translatable("info.thermalexpansion.emi.schematic"))));
        });
        TELegacyEmiInfo.add(pages -> {
            for (cofh.thermalexpansion.block.device.BlockDevice1710.Type type : cofh.thermalexpansion.block.device.BlockDevice1710.Type.values()) {
                pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/device_" + type.id), List.of(new ItemStack(cofh.thermalexpansion.init.TE1710Devices.DEVICE_ITEMS.get(type).get())),
                        List.of(Component.translatable("info.thermalexpansion.emi." + type.id))));
            }
        });
    }

}
