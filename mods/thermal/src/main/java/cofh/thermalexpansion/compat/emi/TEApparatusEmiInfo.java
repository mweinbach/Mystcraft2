package cofh.thermalexpansion.compat.emi;

import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.block.apparatus.BlockApparatus;
import cofh.thermalexpansion.init.TEApparatus;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI information pages of the Thermal Expansion 1.12 apparatus (EMI-free text; see {@link TELegacyEmiInfo}): the 1.12
 * description and GUI information tab, then what the port finished (EMI does not scroll a long page).
 */
public final class TEApparatusEmiInfo {

    private TEApparatusEmiInfo() {

    }

    public static void pages(List<TELegacyEmiInfo.Page> pages) {

        for (RegistryObject<Block> apparatus : TEApparatus.apparatus()) {
            String type = ((BlockApparatus) apparatus.get()).getType();
            List<ItemStack> stacks = List.of(new ItemStack(apparatus.get()));
            List<Component> text = new ArrayList<>();
            text.add(Component.translatable("info.thermalexpansion.apparatus." + type));
            for (int i = 0; i < 3; ++i) {
                text.add(Component.translatable("tab.thermalexpansion.apparatus." + type + "." + i));
            }
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/apparatus_" + type), stacks, text));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/apparatus_" + type + "/mechanics"), stacks,
                    List.of(Component.translatable("info.thermalexpansion.emi.apparatus_" + type))));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/apparatus_" + type + "/port"), stacks,
                    List.of(Component.translatable("info.thermalexpansion.emi.apparatus_" + type + ".port"))));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/apparatus_" + type + "/finished"), stacks,
                    List.of(Component.translatable("info.thermalexpansion.emi.apparatus_" + type + ".finished"))));
            pages.add(new TELegacyEmiInfo.Page(new ResourceLocation("thermalexpansion", "/info/apparatus_" + type + "/levels"), stacks,
                    List.of(Component.translatable("info.thermalexpansion.emi.apparatus"))));
        }
    }

}
