package mekanism.common;

import java.util.Arrays;
import mekanism.common.registries.MekanismItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class CreativeTabMekanism extends CreativeModeTab {

    public CreativeTabMekanism() {
        super(reserveTabIndex(), Mekanism.MODID);
    }

    /**
     * Port: Forge grows the creative tab array for each new tab. Vanilla 1.19.2 does not, so add a slot at the end, as Fabric's item
     * group builder does.
     */
    private static synchronized int reserveTabIndex() {
        CreativeModeTab.TABS = Arrays.copyOf(CreativeModeTab.TABS, CreativeModeTab.TABS.length + 1);
        return CreativeModeTab.TABS.length - 1;
    }

    @NotNull
    @Override
    public ItemStack makeIcon() {
        return MekanismItems.ATOMIC_ALLOY.getItemStack();
    }

    @NotNull
    @Override
    public Component getDisplayName() {
        //Overwrite the lang key to match the one representing Mekanism
        return MekanismLang.MEKANISM.translate();
    }
}