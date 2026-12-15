package cofh.thermalexpansion.gui.client.storage;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.panel.SecurityPanel;
import cofh.core.util.helpers.GuiHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.gui.client.ElementSheetButton;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchelFilter;
import cofh.thermalexpansion.item.ItemSatchel;
import cofh.thermalexpansion.item.SatchelFilter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.12's {@code GuiSatchelFilter}: CoFH Core 1.12's filter background for the satchel's level
 * ({@code filter_<size>.png}, copied to {@code thermalexpansion:textures/gui/filter}) and its four buttons: whitelist /
 * blacklist (119, 20), tags (145, 20; 1.12: ore dictionary), damage (119, 46; 1.12: metadata) and NBT (145, 46).
 */
@Environment (EnvType.CLIENT)
public class GuiSatchelFilter extends ContainerScreenCoFH<ContainerSatchelFilter> {

    protected final ResourceLocation sheet;

    public GuiSatchelFilter(ContainerSatchelFilter container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);
        sheet = new ResourceLocation("thermalexpansion:textures/gui/filter/filter_" + ItemSatchel.FILTER_SIZE[container.filterIndex] + ".png");
        texture = sheet;
        imageWidth = 176;
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.storage.satchel_filter");
    }

    @Override
    public void init() {

        super.init();
        if (ItemSatchel.enableSecurity && SecurityHelper.hasSecurity(menu.filterStack)) {
            addPanel(new SecurityPanel(this, menu, SecurityHelper.getID(player)));
        }
        addElement(button(119, 20, SatchelFilter.FLAG_WHITELIST, 176, 0, "info.cofh.filter.list"));
        addElement(button(145, 20, SatchelFilter.FLAG_ORE_DICT, 216, 0, "info.cofh.filter.oreDict"));
        addElement(button(119, 46, SatchelFilter.FLAG_METADATA, 176, 60, "info.cofh.filter.metadata"));
        addElement(button(145, 46, SatchelFilter.FLAG_NBT, 216, 60, "info.cofh.filter.nbt"));
    }

    protected ElementSheetButton button(int x, int y, int flag, int onX, int sheetY, String key) {

        return (ElementSheetButton) new ElementSheetButton(this, x, y, 20, 20, sheet, () -> menu.getFlag(flag) ? onX : onX + 20, sheetY, sheetY + 20, sheetY + 20, () -> {
            playClickSound(menu.getFlag(flag) ? 0.5F : 0.8F);
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, flag);
            menu.filter.setFlag(flag, !menu.getFlag(flag));
        }).setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(key + "." + (menu.getFlag(flag) ? "on" : "off"))));
    }

}
