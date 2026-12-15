package cofh.thermalexpansion.gui.client;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

import java.util.function.IntSupplier;

/**
 * CoFH Core 1.12's {@code ElementButton}: a button drawn from a sprite sheet in the screen's own background texture,
 * with a normal, a hover and a disabled sprite in one column; the column ({@code sheetX}) may change with the button's
 * state (e.g. 176 = on, 192 = off).
 */
@Environment (EnvType.CLIENT)
public class ElementSheetButton extends ElementBase {

    protected final IntSupplier sheetX;
    protected final int sheetY;
    protected final int hoverY;
    protected final int disabledY;
    protected final Runnable onClick;

    public ElementSheetButton(IGuiAccess gui, int posX, int posY, int width, int height, ResourceLocation sheet, IntSupplier sheetX, int sheetY, int hoverY, int disabledY, Runnable onClick) {

        super(gui, posX, posY, width, height);
        setTexture(sheet, 256, 256);
        this.sheetX = sheetX;
        this.sheetY = sheetY;
        this.hoverY = hoverY;
        this.disabledY = disabledY;
        this.onClick = onClick;
    }

    @Override
    public void drawBackground(PoseStack matrixStack, int mouseX, int mouseY) {

        RenderHelper.setPosTexShader();
        RenderHelper.setShaderTexture0(texture);
        int v = !enabled() ? disabledY : intersectsWith(mouseX, mouseY) ? hoverY : sheetY;
        drawTexturedModalRect(matrixStack, posX(), posY(), sheetX.getAsInt(), v, width, height);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (!enabled()) {
            return false;
        }
        onClick.run();
        return true;
    }

}
