package cofh.thermalexpansion.compat.emi;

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
    }

}
