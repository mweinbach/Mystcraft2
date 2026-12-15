package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.function.IntSupplier;

/**
 * A 1.12 {@code ElementButton}: drawn from a sprite sheet in the GUI texture, with separate rows for the normal,
 * hovered and disabled states and a column that may change with the button's state (1.12 {@code setSheetX}).
 */
@Environment (EnvType.CLIENT)
public class ElementSheetButton extends ElementBase {

    public interface ClickHandler {

        void onClick(int mouseButton);

    }

    protected IntSupplier sheetX;
    protected final int sheetY;
    protected final int hoverY;
    protected final int disabledY;
    protected final ClickHandler handler;

    public ElementSheetButton(IGuiAccess gui, int posX, int posY, int width, int height, IntSupplier sheetX, int sheetY, int hoverY, int disabledY, ClickHandler handler) {

        super(gui, posX, posY, width, height);
        this.sheetX = sheetX;
        this.sheetY = sheetY;
        this.hoverY = hoverY;
        this.disabledY = disabledY;
        this.handler = handler;
    }

    @Override
    public void drawBackground(PoseStack matrixStack, int mouseX, int mouseY) {

        RenderHelper.setShaderTexture0(texture);
        int v = !enabled() ? disabledY : intersectsWith(mouseX, mouseY) ? hoverY : sheetY;
        drawTexturedModalRect(matrixStack, posX(), posY(), sheetX.getAsInt(), v, width, height);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (!enabled()) {
            return false;
        }
        handler.onClick(mouseButton);
        return true;
    }

}
