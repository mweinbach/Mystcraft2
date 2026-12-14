package cofh.thermaldynamics.client.gui.element;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;

import java.util.Collections;

/**
 * A button drawn from fixed regions of a GUI sheet, as CoFH Core 1.12's {@code ElementButton}: a normal, a hover and
 * a disabled region, a tooltip key, and clicks handed to the screen by name.
 */
@Environment (EnvType.CLIENT)
public class ElementSheetButton extends ElementBase {

    public interface ClickHandler {

        void onClick(String name, int mouseButton);

    }

    private final ClickHandler handler;
    private int sheetX;
    private int sheetY;
    private int hoverX;
    private int hoverY;
    private int disabledX;
    private int disabledY;
    private String tooltipKey;
    private boolean active = true;

    public ElementSheetButton(IGuiAccess gui, int posX, int posY, String name, int sheetX, int sheetY, int hoverX, int hoverY, int sizeX, int sizeY, String texture, ClickHandler handler) {

        this(gui, posX, posY, name, sheetX, sheetY, hoverX, hoverY, sheetX, sheetY, sizeX, sizeY, texture, handler);
    }

    public ElementSheetButton(IGuiAccess gui, int posX, int posY, String name, int sheetX, int sheetY, int hoverX, int hoverY, int disabledX, int disabledY, int sizeX, int sizeY, String texture, ClickHandler handler) {

        super(gui, posX, posY, sizeX, sizeY);
        setName(name);
        setTexture(texture, 256, 256);
        this.sheetX = sheetX;
        this.sheetY = sheetY;
        this.hoverX = hoverX;
        this.hoverY = hoverY;
        this.disabledX = disabledX;
        this.disabledY = disabledY;
        this.handler = handler;
        setTooltipFactory((element, mouseX, mouseY) -> tooltipKey == null || tooltipKey.isEmpty() ? Collections.emptyList() : Collections.singletonList(Component.translatable(tooltipKey)));
    }

    @Override
    public void drawBackground(PoseStack matrixStack, int mouseX, int mouseY) {

        RenderHelper.setPosTexShader();
        RenderHelper.resetShaderColor();
        RenderHelper.setShaderTexture0(texture);

        if (active) {
            if (intersectsWith(mouseX, mouseY)) {
                drawTexturedModalRect(matrixStack, posX(), posY(), hoverX, hoverY, width, height);
            } else {
                drawTexturedModalRect(matrixStack, posX(), posY(), sheetX, sheetY, width, height);
            }
        } else {
            drawTexturedModalRect(matrixStack, posX(), posY(), disabledX, disabledY, width, height);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (!active) {
            return false;
        }
        handler.onClick(name, mouseButton);
        return true;
    }

    // region 1.12 ElementButton API
    public ElementSheetButton setToolTip(String tooltipKey) {

        this.tooltipKey = tooltipKey;
        return this;
    }

    public ElementSheetButton setSheetX(int sheetX) {

        this.sheetX = sheetX;
        return this;
    }

    public ElementSheetButton setSheetY(int sheetY) {

        this.sheetY = sheetY;
        return this;
    }

    public ElementSheetButton setHoverX(int hoverX) {

        this.hoverX = hoverX;
        return this;
    }

    public ElementSheetButton setHoverY(int hoverY) {

        this.hoverY = hoverY;
        return this;
    }

    public ElementSheetButton setActive() {

        this.active = true;
        return this;
    }

    public ElementSheetButton setDisabled() {

        this.active = false;
        return this;
    }

    public boolean isActive() {

        return active;
    }

    public String getName() {

        return name;
    }
    // endregion

}
