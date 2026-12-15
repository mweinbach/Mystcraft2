package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.element.ElementFluidStorage;
import cofh.core.client.gui.element.ElementTexture;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.device.TileFluidBuffer;
import cofh.thermalexpansion.gui.container.device.ContainerFluidBuffer;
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
 * 1.12 {@code GuiFluidBuffer}: the three tanks, a lock button under each, and the transfer amounts with their -/+
 * buttons (50/10 mB per left/right click, Shift 1,000/100 (x10 with Ctrl), Ctrl 5/1, between 0 and 8,000).
 */
@Environment (EnvType.CLIENT)
public class GuiFluidBuffer extends GuiDeviceBase<ContainerFluidBuffer> {

    protected final TileFluidBuffer buffer;

    public GuiFluidBuffer(ContainerFluidBuffer container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileFluidBuffer.TYPE);
        buffer = container.tile;
    }

    @Override
    public void init() {

        super.init();
        addElement(new ElementTexture(this, 24, 16).setSize(20, 20).setTexture(INFO_INPUT, 20, 20));
        addElement(new ElementTexture(this, 132, 16).setSize(20, 20).setTexture(INFO_OUTPUT, 20, 20));
        for (int i = 0; i < 3; ++i) {
            addElement(new ElementFluidStorage(this, 61 + i * 18, 18, buffer.getBufferTank(i)).setSize(18, 32));
            addElement(lock(i));
        }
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

        int[] c;
        if (Screen.hasShiftDown()) {
            c = Screen.hasControlDown() ? new int[]{10000, 1000} : new int[]{1000, 100};
        } else if (Screen.hasControlDown()) {
            c = new int[]{5, 1};
        } else {
            c = new int[]{50, 10};
        }
        c[0] = MathHelper.clamp(c[0], 1, TileFluidBuffer.CAPACITY);
        c[1] = MathHelper.clamp(c[1], 1, TileFluidBuffer.CAPACITY);
        return c;
    }

    protected void sendConfig(Runnable change) {

        int prevIn = buffer.amountInput;
        int prevOut = buffer.amountOutput;
        change.run();
        TileConfigPacket.sendToServer(buffer);
        buffer.amountInput = prevIn;
        buffer.amountOutput = prevOut;
    }

    protected ElementSheetButton lock(int tank) {

        ElementSheetButton button = new ElementSheetButton(this, 62 + tank * 18, 54, 16, 16, () -> buffer.isLocked(tank) ? 176 : 192, 48, 64, 80, mouseButton -> {
            playClickSound(buffer.isLocked(tank) ? 0.6F : 0.8F);
            // The lock state goes to the server in the config packet; the GUI packet brings it back.
            boolean[] locks = new boolean[3];
            for (int i = 0; i < 3; ++i) {
                locks[i] = buffer.isLocked(i) != (i == tank);
            }
            buffer.lockRequest = locks;
            TileConfigPacket.sendToServer(buffer);
            buffer.lockRequest = null;
        });
        button.setTexture(texture, 256, 256);
        button.setEnabled(() -> buffer.isLocked(tank) || !buffer.getBufferTank(tank).isEmpty());
        button.setTooltipFactory((element, mouseX, mouseY) -> {
            if (buffer.isLocked(tank)) {
                return List.of(Component.translatable("info.cofh.locked").append(": ").append(StringHelper.getFluidName(buffer.getLockedFluid(tank))));
            }
            return List.of(Component.translatable("info.cofh.unlocked"));
        });
        return button;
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
            sendConfig(() -> {
                if (input) {
                    buffer.amountInput = MathHelper.clamp(buffer.amountInput + (increase ? change : -change), 0, TileFluidBuffer.CAPACITY);
                } else {
                    buffer.amountOutput = MathHelper.clamp(buffer.amountOutput + (increase ? change : -change), 0, TileFluidBuffer.CAPACITY);
                }
            });
        });
        button.setTexture(texture, 256, 256);
        button.setEnabled(() -> input ? (increase ? buffer.amountInput < TileFluidBuffer.CAPACITY : buffer.amountInput > 0) : (increase ? buffer.amountOutput < TileFluidBuffer.CAPACITY : buffer.amountOutput > 0));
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
