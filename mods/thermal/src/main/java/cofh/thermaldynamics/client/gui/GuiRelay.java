package cofh.thermaldynamics.client.gui;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.thermaldynamics.client.gui.element.ElementSheetButton;
import cofh.thermaldynamics.client.gui.element.ElementSliderHorizontal;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.gui.container.ContainerRelay;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Screen of the Redstone Relay (1.12's {@code GuiRelay}): type, invert and colour buttons, a threshold slider for the
 * threshold modes, and the relay's and channel's redstone levels.
 */
@Environment (EnvType.CLIENT)
public class GuiRelay extends ContainerScreenCoFH<ContainerRelay> {

    static final String TEX_PATH = "thermaldynamics:textures/gui/relay.png";
    static final ResourceLocation TEXTURE = new ResourceLocation(TEX_PATH);

    private final Relay relay;
    public ElementSheetButton buttonType;
    public ElementSheetButton buttonColor;
    public ElementSliderHorizontal slider;
    private ElementSheetButton buttonInvert;

    public GuiRelay(ContainerRelay container, Inventory inventory, Component title) {

        super(container, inventory, title);
        this.relay = container.relay;
        this.texture = TEXTURE;
        this.drawInventory = false;
        this.imageHeight = 74;
        this.imageWidth = 202;
    }

    @Override
    public void init() {

        super.init();

        if (relay == null) {
            return;
        }
        buttonType = new ElementSheetButton(this, 8, 16, "ButtonType", 0, 204, 0, 224, 20, 20, TEX_PATH, this::handleElementButtonClick);
        addElement(buttonType);

        buttonInvert = new ElementSheetButton(this, 34, 16, "ButtonInvert", 0, 204, 0, 224, 20, 20, TEX_PATH, this::handleElementButtonClick);
        addElement(buttonInvert);

        buttonColor = new ElementSheetButton(this, 60, 16, "ButtonColor", 0, 164, 0, 184, 20, 20, TEX_PATH, this::handleElementButtonClick);
        addElement(buttonColor);

        slider = new ElementSliderHorizontal(this, 88, 16, 100, 20, 15) {

            @Override
            public void onValueChanged(int value) {

                relay.setThreshold((byte) value);
                relay.sendUpdatePacket();
            }

            @Override
            public void onStopDragging() {

                relay.sendUpdatePacket();
            }

            @Override
            public void addTooltip(List<Component> list) {

                list.add(Component.literal(localize("info.thermaldynamics.relay.threshold") + " " + value));
            }
        }.initValue(relay.threshold);
        slider.setEnabled(relay::shouldThreshold);
        slider.setVisible(relay::shouldThreshold);
        addElement(slider);

        update();
    }

    @Override
    protected void containerTick() {

        super.containerTick();
        if (relay == null) {
            // The relay could not be found on the client.
            onClose();
        }
    }

    private void update() {

        buttonType.setSheetX(20 * relay.type);
        buttonType.setHoverX(20 * relay.type);
        buttonType.setToolTip("info.thermaldynamics.relay.type." + relay.type);

        buttonInvert.setSheetX(60 + 20 * relay.invert);
        buttonInvert.setHoverX(60 + 20 * relay.invert);
        buttonInvert.setToolTip("info.thermaldynamics.relay.invert." + relay.invert);

        int colorX = (relay.color % 8) * 20;
        int colorY = relay.color < 8 ? 124 : 164;

        buttonColor.setSheetX(colorX);
        buttonColor.setHoverX(colorX);
        buttonColor.setSheetY(colorY);
        buttonColor.setHoverY(colorY + 20);
        buttonColor.setToolTip("info.thermaldynamics.relay.color." + relay.color);
    }

    public void handleElementButtonClick(String buttonName, int mouseButton) {

        int v = mouseButton == 0 ? 1 : -1;
        if ("ButtonInvert".equals(buttonName)) {
            relay.invert = (byte) ((relay.invert + 4 + v) % 4);
            relay.sendUpdatePacket();
            playClickSound(v == 1 ? 0.6F : 0.5F);
        } else if ("ButtonType".equals(buttonName)) {
            relay.type = (byte) ((relay.type + 3 + v) % 3);
            relay.sendUpdatePacket();
            playClickSound(v == 1 ? 0.6F : 0.5F);
        } else if ("ButtonColor".equals(buttonName)) {
            relay.color = (byte) ((relay.color + 16 + v) % 16);
            relay.sendUpdatePacket();
            playClickSound(v == 1 ? 0.6F : 0.5F);
        }
        update();
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        super.renderLabels(matrixStack, mouseX, mouseY);

        if (relay == null) {
            return;
        }
        int rY;
        int gY;
        if (relay.isInput()) {
            rY = 45;
            gY = 58;
        } else {
            gY = 45;
            rY = 58;
        }
        font.draw(matrixStack, localize("info.thermaldynamics.relay.relayRS") + ": " + menu.getRelayPower(), 8, rY, 0x404040);
        font.draw(matrixStack, localize("info.thermaldynamics.relay.gridRS") + ": " + menu.getGridPower(), 8, gY, 0x404040);
    }

}
