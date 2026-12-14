package cofh.thermaldynamics.client.gui.element;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * A vertical scroll slider, as CoFH Core 1.12's {@code SliderVertical}: a dark bar with a draggable handle; the
 * mouse wheel scrolls one step. The handle is drawn from the vanilla button sprite.
 */
@Environment (EnvType.CLIENT)
public class ElementSliderVertical extends ElementBase {

    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");

    protected int borderColor = 0xff000000;
    protected int backgroundColor = 0xff333333;

    protected int minValue;
    protected int maxValue;
    protected int sliderHeight;
    protected int value;
    protected boolean dragging;

    public ElementSliderVertical(IGuiAccess gui, int posX, int posY, int width, int height, int maxValue) {

        super(gui, posX, posY, width, height);
        setLimits(0, maxValue);
    }

    public ElementSliderVertical setLimits(int min, int max) {

        if (min == minValue && max == maxValue && sliderHeight != 0) {
            return this;
        }
        minValue = min;
        maxValue = max;
        int dist = max - min;
        sliderHeight = dist <= 0 ? height : Math.max(height / (dist + 1), 9);
        setValue(value);
        return this;
    }

    public ElementSliderVertical setValue(int value) {

        this.value = Math.max(minValue, Math.min(maxValue, value));
        return this;
    }

    public int getValue() {

        return value;
    }

    protected int getSliderY() {

        int dist = maxValue - minValue;
        return dist <= 0 ? 0 : (height - sliderHeight) * (value - minValue) / dist;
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

        int sliderY = y + getSliderY();
        int v = (dragging || intersectsWith(mouseX, mouseY)) ? 86 : 66;
        int half = width / 2;
        int rest = width - half;
        int top = sliderHeight / 2;
        int bottom = sliderHeight - top;
        GuiComponent.blit(matrixStack, x, sliderY, 0, v, half, top, 256, 256);
        GuiComponent.blit(matrixStack, x + half, sliderY, 200 - rest, v, rest, top, 256, 256);
        GuiComponent.blit(matrixStack, x, sliderY + top, 0, v + 20 - bottom, half, bottom, 256, 256);
        GuiComponent.blit(matrixStack, x + half, sliderY + top, 200 - rest, v + 20 - bottom, rest, bottom, 256, 256);
    }

    @Override
    public void update(int mouseX, int mouseY) {

        if (dragging) {
            dragTo(mouseY);
        }
    }

    protected void dragTo(double mouseY) {

        int dist = maxValue - minValue;
        if (dist <= 0) {
            return;
        }
        double pos = mouseY - posY() - sliderHeight / 2.0D;
        setValue(minValue + (int) Math.round(pos * dist / (double) Math.max(1, height - sliderHeight)));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (mouseButton != 0) {
            return false;
        }
        dragging = true;
        dragTo(mouseY);
        return true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY) {

        dragging = false;
    }

    /** As 1.12's {@code ElementSlider#onMouseWheel}: wheel up scrolls up. */
    @Override
    public boolean mouseWheel(double mouseX, double mouseY, double movement) {

        if (movement > 0) {
            setValue(value - 1);
        } else if (movement < 0) {
            setValue(value + 1);
        }
        return true;
    }

}
