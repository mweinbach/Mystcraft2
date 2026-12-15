package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.element.ElementFluidStorage;
import cofh.core.client.gui.element.ElementScaled;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.gui.container.device.ContainerHeatSink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.SCALE_SNOWFLAKE;
import static cofh.core.util.helpers.GuiHelper.SPEED;

/**
 * 1.12 {@code GuiHeatSink}: the coolant tank at (152, 9), the snowflake that
 * fills while the mediator is active, and "+factor%" while it holds cooling.
 */
@Environment (EnvType.CLIENT)
public class GuiHeatSink extends GuiDeviceBase<ContainerHeatSink> {

    protected final TileHeatSink sink;

    public GuiHeatSink(ContainerHeatSink container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileHeatSink.TYPE);
        sink = container.tile;
    }

    @Override
    public void init() {

        super.init();
        addElement(new ElementScaled(this, 44, 35).setQuantity(() -> isActive() ? SPEED : 0).setSize(16, SPEED).setTexture(SCALE_SNOWFLAKE, 32, 16));
        addElement(new ElementFluidStorage(this, 151, 8, sink.getCoolantTank()).setSize(18, 62));
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        if (sink.getCoolantRF() > 0) {
            fontRenderer().draw(matrixStack, "+" + sink.getCoolantFactor() + "%", 64, 42, 0x404040);
        }
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

}
