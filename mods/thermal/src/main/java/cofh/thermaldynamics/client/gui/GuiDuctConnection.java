package cofh.thermaldynamics.client.gui;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.panel.RSControlPanel;
import cofh.core.util.helpers.RenderHelper;
import cofh.lib.api.control.IRedstoneControllable;
import cofh.thermaldynamics.client.gui.element.ElementSheetButton;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.gui.container.ContainerDuctConnection;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Screen of servos, filters and retrievers (1.12's {@code GuiDuctConnection}): filter ghost slots, a row of flag and
 * level buttons, the stack size and retain size steppers, an information panel and, for servos that allow it, the
 * redstone control panel.
 */
@Environment (EnvType.CLIENT)
public class GuiDuctConnection extends ContainerScreenCoFH<ContainerDuctConnection> {

    static final String TEX_PATH = "thermaldynamics:textures/gui/connection.png";
    static final ResourceLocation TEXTURE = new ResourceLocation(TEX_PATH);

    private static final int[][] levelButtonPos = { { -1, -1 }, { 0, 204 }, { 80, 204 } };
    private static final int[][] flagButtonsPos = { { 176, 0 }, { 176, 60 }, { 216, 0 }, { 216, 60 }, { 176, 120 }, { 216, 120 }, { 176, 180 }, { 216, 180 }, };

    protected final ConnectionBase conBase;

    public ElementSheetButton[] flagButtons = new ElementSheetButton[0];
    public ElementSheetButton[] levelButtons = new ElementSheetButton[FilterLogic.defaultLevels.length];

    protected final boolean isItemServo;
    protected final boolean isAdvItemFilter;
    public ElementSheetButton decStackSize;
    public ElementSheetButton incStackSize;
    public ElementSheetButton decRetainSize;
    public ElementSheetButton incRetainSize;

    int minStackSize;
    int maxStackSize;
    int minRetainSize;
    int maxRetainSize;

    public int buttonSize;

    public GuiDuctConnection(ContainerDuctConnection container, Inventory inventory, Component title) {

        super(container, inventory, title);
        this.conBase = container.connection;
        this.texture = TEXTURE;
        this.imageHeight = 204;
        this.isItemServo = conBase != null && conBase.isServo() && conBase.getFilter().isItem();
        this.isAdvItemFilter = conBase != null && conBase.allowDuctConnection() && conBase.getFilter().canAlterFlag(FilterLogic.levelRetainSize);

        String infoKey = conBase == null ? null : conBase.getInfo();
        if (infoKey != null) {
            String generated = generatePanelInfo(infoKey);
            if (!generated.isEmpty()) {
                info = generated + "\n\n" + localize("tab.thermaldynamics.conChange");
            }
        }
    }

    @Override
    public void init() {

        super.init();

        if (conBase == null || menu.filter == null) {
            return;
        }
        if (conBase.canAlterRS()) {
            addPanel(new RSControlPanel(this, new RedstoneControl(conBase)));
        }
        FilterLogic filter = menu.filter;
        int[] flagNums = filter.validFlags();
        flagButtons = new ElementSheetButton[filter.numFlags()];

        int[] levelNums = filter.getValidLevels();
        levelButtons = new ElementSheetButton[FilterLogic.defaultLevels.length];

        int buttonNo = flagNums.length + levelNums.length;
        if (buttonNo != 0) {
            buttonSize = 20;
            int buttonOffset = buttonSize + 6;
            int x0 = imageWidth / 2 - buttonNo * (buttonOffset / 2) + 3;
            int y0 = menu.gridY0 + menu.gridHeight * 18 + 8;

            for (int i = 0; i < flagNums.length; ++i) {
                int j = flagNums[i];
                flagButtons[j] = new ElementSheetButton(this, x0 + buttonOffset * i, y0, filter.flagType(j), flagButtonsPos[j][0], flagButtonsPos[j][1], flagButtonsPos[j][0], flagButtonsPos[j][1] + buttonSize, flagButtonsPos[j][0], flagButtonsPos[j][1] + buttonSize * 2, buttonSize, buttonSize, TEX_PATH, this::handleElementButtonClick);
                addElement(flagButtons[j]);
            }
            for (int i = 0; i < levelNums.length; ++i) {
                int j = levelNums[i];
                levelButtons[j] = new ElementSheetButton(this, x0 + buttonOffset * (i + flagNums.length), y0, FilterLogic.levelNames[j], levelButtonPos[j][0], levelButtonPos[j][1], levelButtonPos[j][0], levelButtonPos[j][1] + buttonSize, buttonSize, buttonSize, TEX_PATH, this::handleElementButtonClick);
                addElement(levelButtons[j]);
            }
        }
        decStackSize = new ElementSheetButton(this, 137, 57, "DecStackSize", 216, 120, 216, 134, 216, 148, 14, 14, TEX_PATH, this::handleElementButtonClick).setToolTip("info.thermaldynamics.servo.decStackSize");
        incStackSize = new ElementSheetButton(this, 153, 57, "IncStackSize", 230, 120, 230, 134, 230, 148, 14, 14, TEX_PATH, this::handleElementButtonClick).setToolTip("info.thermaldynamics.servo.incStackSize");

        decRetainSize = new ElementSheetButton(this, 137, 28, "DecRetainSize", 216, 120, 216, 134, 216, 148, 14, 14, TEX_PATH, this::handleElementButtonClick).setToolTip("info.thermaldynamics.filter.decRetainSize");
        incRetainSize = new ElementSheetButton(this, 153, 28, "IncRetainSize", 230, 120, 230, 134, 230, 148, 14, 14, TEX_PATH, this::handleElementButtonClick).setToolTip("info.thermaldynamics.filter.incRetainSize");

        if (isAdvItemFilter) {
            addElement(decRetainSize);
            addElement(incRetainSize);
            minRetainSize = FilterLogic.minLevels[filter.type][FilterLogic.levelRetainSize];
            maxRetainSize = FilterLogic.maxLevels[filter.type][FilterLogic.levelRetainSize];
        }
        if (isItemServo) {
            addElement(decStackSize);
            addElement(incStackSize);
            minStackSize = FilterLogic.minLevels[filter.type][FilterLogic.levelStackSize];
            maxStackSize = FilterLogic.maxLevels[filter.type][FilterLogic.levelStackSize];
        }
        setButtons();
    }

    private void setButtons() {

        FilterLogic filter = menu.filter;
        if (filter == null) {
            return;
        }
        for (int i = 0; i < flagButtons.length; ++i) {
            if (flagButtons[i] != null) {
                boolean b = filter.getFlag(i);
                int x = flagButtonsPos[i][0] + (b ? buttonSize : 0);
                flagButtons[i].setSheetX(x);
                flagButtons[i].setHoverX(x);
                flagButtons[i].setToolTip("info.thermaldynamics.filter." + flagButtons[i].getName() + (b ? ".on" : ".off"));
            }
        }
        for (int i = 0; i < levelButtons.length; ++i) {
            if (levelButtons[i] != null) {
                int level = filter.getLevel(i);
                int x = levelButtonPos[i][0] + level * buttonSize;
                levelButtons[i].setSheetX(x);
                levelButtons[i].setHoverX(x);
                levelButtons[i].setToolTip("info.thermaldynamics.filter." + levelButtons[i].getName() + "." + level);
            }
        }
    }

    /**
     * 1.12's {@code updateElementInformation}: runs every frame.
     */
    protected void updateElementInformation() {

        FilterLogic filter = menu.filter;
        if (filter == null || decStackSize == null) {
            return;
        }
        if (isAdvItemFilter) {
            int qty = filter.getLevel(FilterLogic.levelRetainSize);
            if (qty > minRetainSize) {
                decRetainSize.setActive();
            } else {
                decRetainSize.setDisabled();
            }
            if (qty < maxRetainSize) {
                incRetainSize.setActive();
            } else {
                incRetainSize.setDisabled();
            }
        }
        if (isItemServo) {
            int qty = filter.getLevel(FilterLogic.levelStackSize);
            if (qty > minStackSize) {
                decStackSize.setActive();
            } else {
                decStackSize.setDisabled();
            }
            if (qty < maxStackSize) {
                incStackSize.setActive();
            } else {
                incStackSize.setDisabled();
            }
        }
        setButtons();
    }

    @Override
    protected void containerTick() {

        super.containerTick();
        if (conBase == null || menu.filter == null) {
            // The attachment could not be found on the client.
            onClose();
        }
    }

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float partialTick) {

        updateElementInformation();
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    public void handleElementButtonClick(String buttonName, int mouseButton) {

        FilterLogic filter = menu.filter;
        if (filter == null) {
            return;
        }
        for (int i = 0; i < flagButtons.length; ++i) {
            ElementSheetButton button = flagButtons[i];
            if (button != null && button.getName().equals(buttonName)) {
                if (filter.setFlag(i, !filter.getFlag(i))) {
                    if (filter.getFlag(i)) {
                        playClickSound(0.8F);
                    } else {
                        playClickSound(0.6F);
                    }
                }
                setButtons();
                return;
            }
        }
        for (int i = 0; i < levelButtons.length; ++i) {
            ElementSheetButton button = levelButtons[i];
            if (button != null && button.getName().equals(buttonName)) {
                if (mouseButton == 0) {
                    filter.incLevel(i);
                    playClickSound(0.8F);
                } else if (mouseButton == 1) {
                    filter.decLevel(i);
                    playClickSound(0.6F);
                }
                setButtons();
                return;
            }
        }
        int change = 1;
        float pitch = 0.7F;
        if (Screen.hasShiftDown()) {
            change = 16;
            pitch = 0.9F;
            if (mouseButton == 1) {
                change = 4;
                pitch = 0.8F;
            }
        }
        if (buttonName.equalsIgnoreCase("DecStackSize")) {
            filter.decLevel(FilterLogic.levelStackSize, change, false);
            pitch -= 0.1F;
        } else if (buttonName.equalsIgnoreCase("IncStackSize")) {
            filter.incLevel(FilterLogic.levelStackSize, change, false);
            pitch += 0.1F;
        }
        if (buttonName.equalsIgnoreCase("DecRetainSize")) {
            filter.decLevel(FilterLogic.levelRetainSize, change, false);
            pitch -= 0.1F;
        } else if (buttonName.equalsIgnoreCase("IncRetainSize")) {
            filter.incLevel(FilterLogic.levelRetainSize, change, false);
            pitch += 0.1F;
        }
        playClickSound(pitch);
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        FilterLogic filter = menu.filter;
        if (filter != null) {
            if (isAdvItemFilter) {
                int xQty = 146;
                int qty = filter.getLevel(FilterLogic.levelRetainSize);
                if (qty == 0) {
                    xQty -= 9;
                    font.draw(matrixStack, localize("info.thermaldynamics.filter.zeroRetainSize"), xQty, 18, 0x404040);
                } else {
                    if (qty < 10) {
                        xQty += 6;
                    } else if (qty >= 100) {
                        xQty -= 3;
                    }
                    font.draw(matrixStack, "" + qty, xQty, 18, 0x404040);
                }
            }
            if (isItemServo) {
                int xQty = 146;
                int qty = filter.getLevel(FilterLogic.levelStackSize);
                if (qty < 10) {
                    xQty += 6;
                }
                font.draw(matrixStack, "" + qty, xQty, 46, 0x404040);
            }
        }
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    @Override
    protected void renderBg(PoseStack matrixStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(matrixStack, partialTicks, mouseX, mouseY);
        drawSlots(matrixStack);
    }

    /**
     * Draws the filter slot grid from the inventory slot background of the sheet, in blocks of up to 9x3 slots.
     */
    private void drawSlots(PoseStack matrixStack) {

        RenderHelper.setPosTexShader();
        RenderHelper.resetShaderColor();
        RenderHelper.setShaderTexture0(TEXTURE);

        int x0 = menu.gridX0 - 1;
        int y0 = menu.gridY0 - 1;

        int w = menu.gridWidth * 18;
        int h = menu.gridHeight * 18;

        int x1 = x0 + w;
        int y1 = y0 + h;
        for (int dx = x0; dx < x1; dx += 9 * 18) {
            for (int dy = y0; dy < y1; dy += 3 * 18) {
                int dw = Math.min(x1 - dx, 9 * 18);
                int dh = Math.min(y1 - dy, 3 * 18);
                drawTexturedModalRect(matrixStack, leftPos + dx, topPos + dy, 7, 122, dw, dh);
            }
        }
    }

    /**
     * The attachment's redstone control (1.12's {@code IRedstoneControl}) seen through CoFH Core's redstone panel,
     * which offers the same three modes: ignored, low and high.
     */
    private record RedstoneControl(ConnectionBase connection) implements IRedstoneControllable {

        @Override
        public int getPower() {

            return connection.getPowerState() ? 15 : 0;
        }

        @Override
        public int getThreshold() {

            return 0;
        }

        @Override
        public ControlMode getMode() {

            return ControlMode.VALUES[connection.getControl().ordinal()];
        }

        @Override
        public void setPower(int power) {

        }

        @Override
        public void setControl(int threshold, ControlMode mode) {

            if (mode.ordinal() < cofh.thermaldynamics.duct.attachments.ControlMode.values().length) {
                connection.setControl(cofh.thermaldynamics.duct.attachments.ControlMode.fromOrdinal(mode.ordinal()));
            }
        }

        @Override
        public boolean isControllable() {

            return connection.canAlterRS();
        }

    }

}
