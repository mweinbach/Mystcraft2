package cofh.thermaldynamics.client.gui.element;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * A horizontal value slider, as CoFH Core 1.12's {@code SliderHorizontal}: a dark bar with a draggable handle; the
 * mouse wheel steps the value. The handle is drawn from the vanilla button sprite.
 */
@Environment (EnvType.CLIENT)
public class ElementSliderHorizontal extends ElementBase {

    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");

    protected int borderColor = 0xff000000;
    protected int backgroundColor = 0xff333333;

    protected final int minValue;
    protected final int maxValue;
    protected final int sliderWidth;
    protected final int sliderHeight;
    protected int value;
    protected boolean dragging;

    public ElementSliderHorizontal(IGuiAccess gui, int posX, int posY, int width, int height, int maxValue) {

        this(gui, posX, posY, width, height, maxValue, 0);
    }

    public ElementSliderHorizontal(IGuiAccess gui, int posX, int posY, int width, int height, int maxValue, int minValue) {

        super(gui, posX, posY, width, height);
        this.minValue = minValue;
        this.maxValue = maxValue;
        int dist = maxValue - minValue;
        this.sliderWidth = dist <= 0 ? width : Math.max(width / (dist + 1), 9);
        this.sliderHeight = height;
        setTooltipFactory((element, mouseX, mouseY) -> {
            List<Component> list = new java.util.ArrayList<>();
            addTooltip(list);
            return list;
        });
    }

    public ElementSliderHorizontal setValue(int value) {

        value = Math.max(minValue, Math.min(maxValue, value));
        if (value != this.value) {
            this.value = value;
            onValueChanged(value);
        }
        return this;
    }

    public int getValue() {

        return value;
    }

    /**
     * Sets the value without notifying {@link #onValueChanged}.
     */
    public ElementSliderHorizontal initValue(int value) {

        this.value = Math.max(minValue, Math.min(maxValue, value));
        return this;
    }

    // region CALLBACKS
    public void onValueChanged(int value) {

    }

    public void onStopDragging() {

    }

    public void addTooltip(List<Component> list) {

    }
    // endregion

    protected int getSliderX() {

        int dist = maxValue - minValue;
        return dist <= 0 ? 0 : (width - sliderWidth) * (value - minValue) / dist;
    }

    @Override
    public void drawBackground(PoseStack matrixStack, int mouseX, int mouseY) {

        int x = posX();
        int y = posY();
        GuiComponent.fill(matrixStack, x - 1, y - 1, x + width + 1, y + height + 1, borderColor);
        GuiComponent.fill(matrixStack, x, y, x + width, y + height, backgroundColor);

        RenderHelper.setPosTexShader();
        RenderHelper.resetShaderColor();
        RenderHelper.setShaderTexture0(WIDGETS);

        int sliderX = x + getSliderX();
        int v = !enabled() ? 46 : (dragging || intersectsWith(mouseX, mouseY)) ? 86 : 66;
        int half = sliderWidth / 2;
        int rest = sliderWidth - half;
        int top = sliderHeight / 2;
        int bottom = sliderHeight - top;
        // The four corners of the 200x20 vanilla button, so any handle size keeps its border.
        GuiComponent.blit(matrixStack, sliderX, y, 0, v, half, top, 256, 256);
        GuiComponent.blit(matrixStack, sliderX + half, y, 200 - rest, v, rest, top, 256, 256);
        GuiComponent.blit(matrixStack, sliderX, y + top, 0, v + 20 - bottom, half, bottom, 256, 256);
        GuiComponent.blit(matrixStack, sliderX + half, y + top, 200 - rest, v + 20 - bottom, rest, bottom, 256, 256);
    }

    @Override
    public void update(int mouseX, int mouseY) {

        if (dragging) {
            dragTo(mouseX);
        }
    }

    protected void dragTo(double mouseX) {

        int dist = maxValue - minValue;
        if (dist <= 0) {
            return;
        }
        double pos = mouseX - posX() - sliderWidth / 2.0D;
        int v = minValue + (int) Math.round(pos * dist / (double) Math.max(1, width - sliderWidth));
        setValue(v);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (mouseButton != 0) {
            return false;
        }
        dragging = true;
        dragTo(mouseX);
        return true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY) {

        if (dragging) {
            dragging = false;
            onStopDragging();
        }
    }

    @Override
    public boolean mouseWheel(double mouseX, double mouseY, double movement) {

        if (movement > 0) {
            setValue(value + 1);
        } else if (movement < 0) {
            setValue(value - 1);
        }
        return true;
    }

}
