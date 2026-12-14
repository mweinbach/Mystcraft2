package cofh.thermaldynamics.client.gui;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.gui.container.ContainerTransportConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/**
 * The Viaduct naming screen (1.12's {@code GuiTransportConfig}): a name field and the icon slot. Every edit is sent
 * to the server, as 1.12's text field did.
 */
@Environment (EnvType.CLIENT)
public class GuiTransportConfig extends ContainerScreenCoFH<ContainerTransportConfig> {

    static final String TEX_PATH = "thermaldynamics:textures/gui/transport_config.png";
    static final ResourceLocation TEXTURE = new ResourceLocation(TEX_PATH);

    private EditBox nameField;

    public GuiTransportConfig(ContainerTransportConfig container, Inventory inventory, Component title) {

        super(container, inventory, title);
        this.texture = TEXTURE;
        this.imageHeight = 134;
        this.drawTitle = false;
    }

    @Override
    public void init() {

        super.init();

        DuctUnitTransport duct = menu.transportDuct;
        nameField = new EditBox(font, leftPos + 32, topPos + 18, 135, 10, Component.translatable("gui.thermaldynamics.transport.name"));
        nameField.setMaxLength(32);
        nameField.setValue(duct == null ? "" : duct.data.name);
        nameField.setResponder(text -> {
            if (duct != null) {
                duct.setName(text);
            }
        });
        addRenderableWidget(nameField);
    }

    @Override
    protected void containerTick() {

        super.containerTick();
        if (menu.transportDuct == null) {
            onClose();
            return;
        }
        nameField.tick();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        if (keyCode != GLFW.GLFW_KEY_ESCAPE && nameField.isFocused()) {
            return nameField.keyPressed(keyCode, scanCode, modifiers) || nameField.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

}
