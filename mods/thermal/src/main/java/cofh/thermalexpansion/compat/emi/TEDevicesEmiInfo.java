package cofh.thermalexpansion.compat.emi;

import cofh.thermalexpansion.block.device.BlockDevice;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalfoundation.init.TFLexicon;
import cofh.lib.util.RegistryObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI information pages of the Thermal Expansion 1.12 devices, Florbs, Morbs and the Forge Lexicon (EMI-free text; see
 * {@link TELegacyEmiInfo}). Device pages repeat the device's 1.12 description and GUI information tab.
 */
public final class TEDevicesEmiInfo {

    private TEDevicesEmiInfo() {

    }

    public static void pages(List<TELegacyEmiInfo.Page> pages) {

        for (RegistryObject<Block> device : TEDevices.devices()) {
            String type = ((BlockDevice) device.get()).getType();
            List<Component> text = new ArrayList<>();
            text.add(Component.translatable("info.thermalexpansion.device." + type));
            int lines = "item_buffer".equals(type) ? 4 : 3;
            for (int i = 0; i < lines; ++i) {
                text.add(Component.translatable("tab.thermalexpansion.device." + type + "." + i));
            }
            if (TileHeatSink.TYPE.equals(type)) {
                text.add(Component.translatable("info.thermalexpansion.emi.heat_sink"));
            } else if (TileLexicon.TYPE.equals(type)) {
                text.add(Component.translatable("info.thermalexpansion.emi.lexicon"));
            }
            text.add(Component.translatable("info.thermalexpansion.emi.device"));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/device_" + type), List.of(new ItemStack(device.get())), text));
        }
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/florb"),
                List.of(new ItemStack(TEDevices.FLORB.get()), new ItemStack(TEDevices.FLORB_MAGMATIC.get())),
                List.of(Component.translatable("info.thermalexpansion.florb.a.0"), Component.translatable("info.thermalexpansion.florb.b.0"),
                        Component.translatable("info.thermalexpansion.emi.florb"))));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/morb"),
                List.of(new ItemStack(TEDevices.MORB.get()), new ItemStack(TEDevices.MORB_REUSABLE.get()), new ItemStack(TEDevices.MORB_STASIS.get())),
                List.of(Component.translatable("info.thermalexpansion.morb.a.0"), Component.translatable("info.thermalexpansion.morb.b.0"),
                        Component.translatable("info.thermalexpansion.morb.b.1"), Component.translatable("info.thermalexpansion.emi.morb"),
                        Component.translatable("info.thermalexpansion.emi.morb_stasis"))));
        pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalfoundation", "/info/tome_lexicon"),
                List.of(new ItemStack(TFLexicon.TOME_LEXICON.get())),
                List.of(Component.translatable("info.thermalfoundation.tome.lexicon.0"), Component.translatable("info.thermalfoundation.emi.tome_lexicon"))));
    }

}
