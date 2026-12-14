package cofh.thermaldynamics.client.gui.element;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.util.helpers.RenderHelper;
import cofh.thermaldynamics.gui.DirectoryEntry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One destination row of the Viaduct directory (1.12's {@code ElementDirectoryButton}): the end point's icon and
 * name; clicking travels there. The icon itself is drawn by the screen, which owns the item renderer.
 */
@Environment (EnvType.CLIENT)
public class ElementDirectoryButton extends ElementBase {

    public static final int BUTTON_WIDTH = 155;
    public static final int BUTTON_HEIGHT = 22;
    public static final int BUTTON_OFFSET = 1;

    public static final int GUI_BUTTON_X0_BASE = 0;
    public static final int GUI_BUTTON_Y0_BASE = 204;
    public static final int GUI_BUTTON_X0_HOVER = GUI_BUTTON_X0_BASE;
    public static final int GUI_BUTTON_Y0_HOVER = GUI_BUTTON_Y0_BASE + BUTTON_HEIGHT;

    final int index;
    private final Consumer<DirectoryEntry> onClick;
    @Nullable
    DirectoryEntry entry;

    public ElementDirectoryButton(IGuiAccess gui, int index, int x0, int y0, String texture, Consumer<DirectoryEntry> onClick) {

        super(gui, x0, y0 + index * (BUTTON_HEIGHT + BUTTON_OFFSET), BUTTON_WIDTH, BUTTON_HEIGHT);
        this.index = index;
        this.onClick = onClick;
        setTexture(texture, 256, 256);
        setVisible(() -> entry != null);
        setTooltipFactory((element, mouseX, mouseY) -> {
            if (entry == null) {
                return List.of();
            }
            List<Component> list = new ArrayList<>(List.of(entry.getName(),
                    Component.literal(String.format("x: %d", entry.x)),
                    Component.literal(String.format("y: %d", entry.y)),
                    Component.literal(String.format("z: %d", entry.z))));
            // Destinations through a dimensional link name their dimension.
            if (gui.player() != null && !gui.player().level.dimension().location().equals(entry.dimension)) {
                list.add(Component.literal(entry.dimension.toString()).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return list;
        });
    }

    public void setEntry(@Nullable DirectoryEntry entry) {

        this.entry = entry;
    }

    @Nullable
    public DirectoryEntry getEntry() {

        return entry;
    }

    public void setPosX(int x0) {

        setPosition(x0, posY());
    }

    public int getPosX() {

        return posX();
    }

    public int getPosY() {

        return posY();
    }

    @Override
    public void drawBackground(PoseStack matrixStack, int mouseX, int mouseY) {

        RenderHelper.setPosTexShader();
        RenderHelper.resetShaderColor();
        RenderHelper.setShaderTexture0(texture);
        if (intersectsWith(mouseX, mouseY)) {
            drawTexturedModalRect(matrixStack, posX(), posY(), GUI_BUTTON_X0_HOVER, GUI_BUTTON_Y0_HOVER, width, height);
        } else {
            drawTexturedModalRect(matrixStack, posX(), posY(), GUI_BUTTON_X0_BASE, GUI_BUTTON_Y0_BASE, width, height);
        }
    }

    @Override
    public void drawForeground(PoseStack matrixStack, int mouseX, int mouseY) {

        if (entry == null) {
            return;
        }
        String text = fontRenderer().plainSubstrByWidth(entry.getName().getString(), width - height - 4);
        fontRenderer().drawShadow(matrixStack, text, posX() + height + 4, posY() + (height - 8) / 2F, getTextColor(mouseX, mouseY));
    }

    protected int getTextColor(int mouseX, int mouseY) {

        if (!enabled()) {
            return -6250336;
        } else if (intersectsWith(mouseX, mouseY)) {
            return 16777120;
        } else {
            return 14737632;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (entry != null) {
            onClick.accept(entry);
            return true;
        }
        return false;
    }

}
