package cofh.thermalfoundation.gui.client;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.util.helpers.GuiHelper;
import cofh.thermalexpansion.gui.client.device.ElementSheetButton;
import cofh.thermalfoundation.gui.container.ContainerLexiconTransmute;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * Thermal Foundation 1.12's {@code GuiLexiconTransmute}: the 1.12 book texture with the player inventory at (23, 114),
 * the input (59, 61), the transmute button (83, 59), the output (131, 61), the entry with its arrows and the input's
 * group name (here the tag id) with its arrows.
 */
@Environment (EnvType.CLIENT)
public class GuiLexiconTransmute extends ContainerScreenCoFH<ContainerLexiconTransmute> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalfoundation:textures/gui/lexicon_transmute.png");

    protected final ContainerLexiconTransmute lexicon;

    public GuiLexiconTransmute(ContainerLexiconTransmute container, Inventory inv, Component titleIn) {

        super(container, inv, Component.translatable("gui.thermalfoundation.lexicon.transmute"));
        lexicon = container;
        texture = TEXTURE;
        drawTitle = false;
        drawInventory = false;
        imageWidth = 206;
        imageHeight = 204;
        info = GuiHelper.generatePanelInfo("tab.thermalfoundation.lexicon.transmute");
    }

    @Override
    public void init() {

        super.init();
        addElement(button(57, 31, 20, 206, ContainerLexiconTransmute.ORE_PREV, lexicon::hasMultipleOres));
        addElement(button(129, 31, 20, 226, ContainerLexiconTransmute.ORE_NEXT, lexicon::hasMultipleOres));
        addElement(button(20, 81, 20, 206, ContainerLexiconTransmute.NAME_PREV, lexicon::hasMultipleNames));
        addElement(button(166, 81, 20, 226, ContainerLexiconTransmute.NAME_NEXT, lexicon::hasMultipleNames));
        ElementSheetButton transmute = new ElementSheetButton(this, 83, 59, 40, 20, () -> 206, 60, 80, 100, mouseButton -> lexicon.sendCommand(ContainerLexiconTransmute.TRANSMUTE));
        transmute.setTexture(texture, 256, 256);
        transmute.setEnabled(lexicon::canTransmute);
        addElement(transmute);
    }

    protected ElementSheetButton button(int x, int y, int size, int sheetX, byte command, Supplier<Boolean> enabled) {

        ElementSheetButton button = new ElementSheetButton(this, x, y, size, size, () -> sheetX, 0, 20, 40, mouseButton -> lexicon.sendCommand(command));
        button.setTexture(texture, 256, 256);
        button.setEnabled(enabled);
        return button;
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String name = title.getString();
        font.draw(matrixStack, name, getCenteredOffset(name, 103), 16, 0xddbb1d);
        TagKey<Item> oreName = lexicon.getOreName();
        if (oreName != null && !lexicon.lexiconInv.getItem(0).isEmpty()) {
            String ore = oreName.location().toString();
            font.draw(matrixStack, ore, getCenteredOffset(ore, 103), 88, 0xffffff);
        }
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    @Override
    public void containerTick() {

        super.containerTick();
        lexicon.refreshClient();
    }

}
