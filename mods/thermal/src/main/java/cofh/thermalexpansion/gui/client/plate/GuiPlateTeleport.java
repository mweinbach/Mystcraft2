package cofh.thermalexpansion.gui.client.plate;

import cofh.thermalexpansion.block.plate.TilePlateTeleporter;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

import static cofh.core.util.helpers.GuiHelper.createDefaultEnergyStorage;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.7.10's {@code GuiPlateTeleport} on its 1.7.10 background: the plate's own name and the
 * enable (claim a frequency with that name) and disable buttons at the top; below, the frequencies of the plate's
 * channel, of which one may be picked as the destination (+) or the destination removed (-). The destination is
 * drawn highlighted. The list scrolls with the mouse wheel or the bar on its right.
 */
@Environment (EnvType.CLIENT)
public class GuiPlateTeleport extends GuiPlate {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion", "textures/gui/te1710/plate_teleport.png");
    private static final int LIST_X = 7, LIST_Y = 73, LIST_W = 130, LIST_H = 87, ROW = 10;

    private EditBox title;
    private int selected = -1;
    private int scroll;
    private boolean dragging;

    public GuiPlateTeleport(ContainerPlate container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);
        texture = TEXTURE;
        imageHeight = 166;
    }

    TilePlateTeleporter tile() {

        return (TilePlateTeleporter) plate;
    }

    /** The channel's frequencies except this plate's own (1.7.10 hides it). */
    List<TilePlateTeleporter.Frequency> entries() {

        List<TilePlateTeleporter.Frequency> list = new ArrayList<>();
        for (TilePlateTeleporter.Frequency f : tile().frequencies) {
            if (f.freq() != tile().getFrequency()) {
                list.add(f);
            }
        }
        return list;
    }

    TilePlateTeleporter.Frequency selectedEntry() {

        List<TilePlateTeleporter.Frequency> list = entries();
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    String nameOf(int freq) {

        for (TilePlateTeleporter.Frequency f : tile().frequencies) {
            if (f.freq() == freq) {
                return f.name();
            }
        }
        return "";
    }

    @Override
    public void init() {

        super.init();
        TilePlateTeleporter t = tile();
        addElement(createDefaultEnergyStorage(this, 8, 8, t.getEnergyStorage()));

        title = new EditBox(font, leftPos + 30, topPos + 29, 98, 9, Component.translatable("info.thermalexpansion.plate.teleport.name"));
        title.setBordered(false);
        title.setMaxLength(20);
        title.setTextColor(0xE0E0E0);
        if (t.getFrequency() != -1) {
            title.setValue(nameOf(t.getFrequency()));
        }
        addRenderableWidget(title);

        SheetButton assign = new SheetButton(this, 131, 22, 20, 20, 176, 0, b -> {
            String name = title.getValue();
            send(ContainerPlate.ACTION_ASSIGN, buf -> buf.writeUtf(name, 64));
            playClickSound(0.8F);
        });
        assign.setEnabled(() -> !title.getValue().isBlank() && tile().getFrequency() == -1);
        assign.setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.cofh.enable")));
        addElement(assign);

        SheetButton clear = new SheetButton(this, 151, 22, 20, 20, 196, 0, b -> {
            send(ContainerPlate.ACTION_CLEAR, buf -> {
            });
            playClickSound(0.6F);
        });
        clear.setEnabled(() -> tile().getFrequency() != -1);
        clear.setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.cofh.disable")));
        addElement(clear);

        SheetButton add = new SheetButton(this, 139, 54, 16, 16, 176, 60, b -> {
            TilePlateTeleporter.Frequency f = selectedEntry();
            if (f != null) {
                send(ContainerPlate.ACTION_DESTINATION, buf -> buf.writeInt(f.freq()));
                playClickSound(0.8F);
            }
        });
        add.setEnabled(() -> tile().getDestination() == -1 && selectedEntry() != null);
        add.setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.cofh.setDestination")));
        addElement(add);

        SheetButton remove = new SheetButton(this, 155, 54, 16, 16, 192, 60, b -> {
            send(ContainerPlate.ACTION_DESTINATION, buf -> buf.writeInt(-1));
            playClickSound(0.6F);
        });
        remove.setEnabled(() -> tile().getDestination() != -1);
        remove.setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.cofh.removeDestination")));
        addElement(remove);
    }

    @Override
    public void containerTick() {

        super.containerTick();
        title.tick();
        if (!title.isFocused() && tile().getFrequency() != -1) {
            String name = nameOf(tile().getFrequency());
            if (!name.equals(title.getValue())) {
                title.setValue(name);
            }
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    int maxScroll() {

        return Math.max(0, entries().size() - LIST_H / ROW);
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

        super.renderLabels(poseStack, mouseX, mouseY);
        TilePlateTeleporter t = tile();
        TilePlateTeleporter.Frequency sel = selectedEntry();
        String dest = t.getDestination() != -1 ? nameOf(t.getDestination()) : sel != null ? sel.name() : "";
        fontRenderer().draw(poseStack, fontRenderer().plainSubstrByWidth(dest, 106), 30, 59, t.getDestination() != -1 ? 0x55FF55 : 0xE0E0E0);

        List<TilePlateTeleporter.Frequency> list = entries();
        int rows = LIST_H / ROW;
        for (int i = 0; i < rows && i + scroll < list.size(); ++i) {
            TilePlateTeleporter.Frequency f = list.get(i + scroll);
            int y = LIST_Y + 1 + i * ROW;
            if (f.freq() == t.getDestination()) {
                fill(poseStack, LIST_X + 1, y - 1, LIST_X + LIST_W - 1, y + ROW - 1, 0xFF2E7D32);
            } else if (i + scroll == selected) {
                fill(poseStack, LIST_X + 1, y - 1, LIST_X + LIST_W - 1, y + ROW - 1, 0xFF505050);
            }
            fontRenderer().draw(poseStack, fontRenderer().plainSubstrByWidth(f.freq() + ": " + f.name(), LIST_W - 6), LIST_X + 3, y, 0xE0E0E0);
        }
        // Scroll bar.
        int max = maxScroll();
        int knob = max == 0 ? 0 : (LIST_H - 15) * scroll / max;
        fill(poseStack, 141, LIST_Y + 1 + knob, 153, LIST_Y + 14 + knob, max == 0 ? 0xFF555555 : 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        double x = mouseX - leftPos, y = mouseY - topPos;
        if (x >= LIST_X && x < LIST_X + LIST_W && y >= LIST_Y && y < LIST_Y + LIST_H) {
            int row = (int) (y - LIST_Y - 1) / ROW + scroll;
            if (row < entries().size()) {
                selected = row;
                playClickSound(0.7F);
            }
            return true;
        }
        if (x >= 140 && x < 154 && y >= LIST_Y && y < LIST_Y + LIST_H) {
            dragging = true;
            scrollTo(y);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {

        if (dragging) {
            scrollTo(mouseY - topPos);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {

        dragging = false;
        return super.mouseReleased(mouseX, mouseY, mouseButton);
    }

    void scrollTo(double y) {

        int max = maxScroll();
        scroll = max == 0 ? 0 : (int) Math.round(Math.max(0, Math.min(1, (y - LIST_Y - 7) / (LIST_H - 15))) * max);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double movement) {

        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(movement)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        if (title.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            title.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

}
