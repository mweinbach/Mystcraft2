package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.element.ElementTexture;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.device.TileItemBuffer;
import cofh.thermalexpansion.gui.container.device.ContainerItemBuffer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Collections;
import java.util.List;

import static cofh.core.util.helpers.GuiHelper.INFO_INPUT;
import static cofh.core.util.helpers.GuiHelper.INFO_OUTPUT;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.format;

/**
 * 1.12 {@code GuiItemBuffer}: input/output icons, the transfer amounts and their -/+ buttons (drawn from the 1.12
 * texture's button sheet; 16/8 per left/right click, Shift 64/32, Ctrl 4/1, between 0 and 64).
 */
@Environment (EnvType.CLIENT)
public class GuiItemBuffer extends GuiDeviceBase<ContainerItemBuffer> {

    protected final TileItemBuffer buffer;

    public GuiItemBuffer(ContainerItemBuffer container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileItemBuffer.TYPE);
        buffer = container.tile;
    }

    @Override
    public void init() {

        super.init();
        addElement(new ElementTexture(this, 24, 16).setSize(20, 20).setTexture(INFO_INPUT, 20, 20));
        addElement(new ElementTexture(this, 132, 16).setSize(20, 20).setTexture(INFO_OUTPUT, 20, 20));
        addElement(button(19, 56, true, false));
        addElement(button(35, 56, true, true));
        addElement(button(127, 56, false, false));
        addElement(button(143, 56, false, true));
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String input = format(buffer.amountInput);
        String output = format(buffer.amountOutput);
        fontRenderer().draw(matrixStack, input, getCenteredOffset(input, 34), 42, 0x404040);
        fontRenderer().draw(matrixStack, output, getCenteredOffset(output, 142), 42, 0x404040);
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    static int[] changes() {

        if (Screen.hasShiftDown()) {
            return new int[]{64, 32};
        } else if (Screen.hasControlDown()) {
            return new int[]{4, 1};
        }
        return new int[]{16, 8};
    }

    protected ElementSheetButton button(int x, int y, boolean input, boolean increase) {

        ElementSheetButton button = new ElementSheetButton(this, x, y, 14, 14, () -> increase ? 190 : 176, 0, 14, 28, mouseButton -> {
            int[] changes = changes();
            int change = mouseButton == 1 ? changes[1] : changes[0];
            float pitch = Screen.hasShiftDown() ? 0.9F : Screen.hasControlDown() ? 0.5F : 0.7F;
            if (mouseButton == 1) {
                pitch -= 0.1F;
            }
            playClickSound(pitch + (increase ? 0.1F : -0.1F));
            int prevIn = buffer.amountInput;
            int prevOut = buffer.amountOutput;
            if (input) {
                buffer.amountInput = MathHelper.clamp(buffer.amountInput + (increase ? change : -change), 0, 64);
            } else {
                buffer.amountOutput = MathHelper.clamp(buffer.amountOutput + (increase ? change : -change), 0, 64);
            }
            TileConfigPacket.sendToServer(buffer);
            buffer.amountInput = prevIn;
            buffer.amountOutput = prevOut;
        });
        button.setTexture(texture, 256, 256);
        button.setEnabled(() -> input ? (increase ? buffer.amountInput < 64 : buffer.amountInput > 0) : (increase ? buffer.amountOutput < 64 : buffer.amountOutput > 0));
        button.setTooltipFactory((element, mouseX, mouseY) -> {
            if (!element.enabled()) {
                return Collections.emptyList();
            }
            int[] changes = changes();
            String key = "gui.thermalexpansion.device.item_buffer." + (increase ? "inc" : "dec") + (input ? "Input" : "Output");
            return List.of(Component.translatable(key).append(" " + format(changes[0]) + "/" + format(changes[1])));
        });
        return button;
    }

}
