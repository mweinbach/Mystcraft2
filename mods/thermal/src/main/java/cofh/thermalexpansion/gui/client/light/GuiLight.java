package cofh.thermalexpansion.gui.client.light;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.ElementBase;
import cofh.thermalexpansion.block.light.BlockLight;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.gui.container.light.ContainerLight;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.7.10's {@code GuiLight} on its 1.7.10 background ({@code textures/gui/te1710/light.png},
 * 176x100): reset-colour and dim buttons, a six-step mode slider, a preview of the light, and red, green and blue
 * sliders (0-255) with number fields.
 */
@Environment (EnvType.CLIENT)
public class GuiLight extends ContainerScreenCoFH<ContainerLight> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion", "textures/gui/te1710/light.png");
    public static final ResourceLocation SLIDER = new ResourceLocation("thermalexpansion", "textures/gui/te1710/slider_light.png");
    static final int GRAY = 80;

    protected final TileLight light;
    private final int[] rgb = new int[3];
    private final EditBox[] fields = new EditBox[3];
    private int dragging = -1;

    public GuiLight(ContainerLight container, Inventory inv, Component title) {

        super(container, inv, title);
        light = container.tile;
        texture = TEXTURE;
        imageHeight = 100;
        drawInventory = false;
        info = generatePanelInfo("tab.thermalexpansion.light");
    }

    void readColor() {

        int c = light.modified ? light.color : TileLight.WHITE;
        rgb[0] = c >> 16 & 0xFF;
        rgb[1] = c >> 8 & 0xFF;
        rgb[2] = c & 0xFF;
    }

    void sendColor() {

        int c = rgb[0] << 16 | rgb[1] << 8 | rgb[2];
        menu.sendAction(2, buf -> buf.writeInt(c));
    }

    @Override
    public void init() {

        super.init();
        readColor();
        addElement(button(7, 22, () -> 216, b -> {
            menu.sendAction(3, buf -> {
            });
            playClickSound(0.8F);
            rgb[0] = rgb[1] = rgb[2] = 255;
            syncFields();
        }).setEnabled(() -> light.modified).setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.thermalexpansion.light.reset"))));
        addElement(button(29, 22, () -> light.dim ? 176 : 196, b -> {
            menu.sendAction(1, buf -> buf.writeBoolean(!light.dim));
            playClickSound(light.dim ? 0.6F : 0.4F);
        }).setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.thermalexpansion.light.dim." + (light.dim ? "on" : "off")))));
        addElement(slider(53, 26, 70, 5, () -> light.mode, v -> menu.sendAction(0, buf -> buf.writeByte(v)), () -> 0xFF8B8B8B));
        for (int i = 0; i < 3; i++) {
            int c = i;
            addElement(slider(8 + 55 * c, 58, 50, 255, () -> rgb[c], v -> {
                rgb[c] = v;
                syncFields();
            }, () -> 0xFF000000 | (c == 0 ? (GRAY + rgb[0] / 2) << 16 | GRAY << 8 | GRAY : c == 1 ? GRAY << 16 | (GRAY + rgb[1] / 2) << 8 | GRAY : GRAY << 16 | GRAY << 8 | (GRAY + rgb[2] / 2))));
            EditBox field = new EditBox(font, leftPos + 22 + 55 * c, topPos + 74, 22, 9, Component.literal("RGB".substring(c, c + 1)));
            field.setBordered(false);
            field.setMaxLength(3);
            field.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
            field.setTextColor(0xFFFFFF);
            field.setValue(String.valueOf(rgb[c]));
            field.setResponder(s -> {
                if (!s.isEmpty() && field.isFocused()) {
                    int v = Math.min(255, Integer.parseInt(s));
                    if (v != rgb[c]) {
                        rgb[c] = v;
                        sendColor();
                    }
                }
            });
            fields[c] = field;
            addRenderableWidget(field);
        }
    }

    void syncFields() {

        for (int i = 0; i < 3; i++) {
            if (fields[i] != null && !fields[i].isFocused()) {
                fields[i].setValue(String.valueOf(rgb[i]));
            }
        }
    }

    @Override
    public void containerTick() {

        super.containerTick();
        if (!light.canPlayerChange(player)) {
            onClose();
        }
        for (EditBox field : fields) {
            field.tick();
        }
        if (dragging < 0 && getFocused() == null) {
            readColor();
            syncFields();
        }
    }

    ElementBase button(int x, int y, IntSupplier u, IntConsumer onClick) {

        return new ElementBase(this, x, y, 20, 20) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderSystem.setShaderTexture(0, TEXTURE);
                int row = !enabled() ? 2 : intersectsWith(mouseX, mouseY) ? 1 : 0;
                drawTexturedModalRect(poseStack, posX(), posY(), u.getAsInt(), row * 20, 20, 20);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                if (!enabled()) {
                    return false;
                }
                onClick.accept(mouseButton);
                return true;
            }
        };
    }

    /** A 1.7.10 horizontal slider: background bar, 2-pixel knob from {@code slider_light.png}. */
    ElementBase slider(int x, int y, int width, int max, IntSupplier value, IntConsumer onRelease, IntSupplier background) {

        return new ElementBase(this, x, y, width, 12) {

            int dragValue = -1;

            int valueAt(double mouseX) {

                return (int) Math.round(Math.max(0, Math.min(1, (mouseX - posX() - 1) / (width - 3D))) * max);
            }

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                fill(poseStack, posX() - 1, posY() - 1, posX() + width + 1, posY() + 13, 0xFF373737);
                fill(poseStack, posX(), posY(), posX() + width, posY() + 12, background.getAsInt());
                int v = dragValue >= 0 ? dragValue : value.getAsInt();
                int knobX = posX() + (width - 2) * v / max;
                RenderSystem.setShaderTexture(0, SLIDER);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                GuiComponent.blit(poseStack, knobX, posY(), 0, 0, 2, 12, 32, 32);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                dragValue = valueAt(mouseX);
                dragging = 0;
                return true;
            }

            @Override
            public void update(int mouseX, int mouseY) {

                if (dragValue >= 0) {
                    dragValue = valueAt(mouseX);
                    if (max == 255) {
                        // Colour sliders preview while dragging; the colour is sent on release.
                        onRelease.accept(dragValue);
                    }
                }
            }

            @Override
            public void mouseReleased(double mouseX, double mouseY) {

                if (dragValue >= 0) {
                    int v = valueAt(mouseX);
                    dragValue = -1;
                    dragging = -1;
                    onRelease.accept(v);
                    if (max == 255) {
                        sendColor();
                    }
                    playClickSound(0.7F);
                }
            }
        };
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

        super.renderLabels(poseStack, mouseX, mouseY);
        fontRenderer().draw(poseStack, Component.translatable("chat.thermalexpansion.light." + light.mode), 8, 45, 0x404040);
        // Preview (1.7.10: glowstone for an uncoloured illuminator, the lamp texture otherwise, tinted; the illuminator frame on top).
        boolean illuminator = light.getLightType() == BlockLight.Type.ILLUMINATOR;
        int color = 0xFF000000 | rgb[0] << 16 | rgb[1] << 8 | rgb[2];
        boolean tinted = light.modified || dragging >= 0;
        if (illuminator && !tinted) {
            sprite(poseStack, new ResourceLocation("thermal:block/fluids/glowstone_still"), 135, 24, 0xFFFFFFFF);
        } else {
            sprite(poseStack, new ResourceLocation(illuminator ? "thermalexpansion:block/light/illuminator_effect" : "thermalexpansion:block/light/lamp_effect"), 135, 24, color);
        }
        if (illuminator) {
            sprite(poseStack, new ResourceLocation("thermalexpansion:block/light/illuminator_frame"), 135, 24, 0xFFFFFFFF);
        }
    }

    void sprite(PoseStack poseStack, ResourceLocation id, int x, int y, int color) {

        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(id);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.setShaderColor((color >> 16 & 0xFF) / 255F, (color >> 8 & 0xFF) / 255F, (color & 0xFF) / 255F, 1);
        RenderSystem.enableBlend();
        GuiComponent.blit(poseStack, x, y, 0, 16, 16, sprite);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        for (EditBox field : fields) {
            if (field.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
                field.keyPressed(keyCode, scanCode, modifiers);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

}
