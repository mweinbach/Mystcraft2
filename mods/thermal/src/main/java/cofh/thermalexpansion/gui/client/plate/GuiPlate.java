package cofh.thermalexpansion.gui.client.plate;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.ElementTexture;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import cofh.thermalexpansion.block.plate.TilePlateCharge;
import cofh.thermalexpansion.block.plate.TilePlateExcursion;
import cofh.thermalexpansion.block.plate.TilePlateImpulse;
import cofh.thermalexpansion.block.plate.TilePlateSignal;
import cofh.thermalexpansion.block.plate.TilePlateTeleporter;
import cofh.thermalexpansion.block.plate.TilePlateTranslocate;
import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.render.PlateModel;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import static cofh.core.util.helpers.GuiHelper.createDefaultEnergyStorage;
import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.7.10's plate screens ({@code GuiPlateSignal}, {@code GuiPlateImpulse},
 * {@code GuiPlateTranslocate}, {@code GuiPlateCharge}, {@code GuiPlateExcursion}; the Teleport Plate has
 * {@link GuiPlateTeleport}) on the 1.7.10 background ({@code textures/gui/te1710/plate.png}, 176x100, no player
 * inventory). The plate icon at (134, 32) shows the plate's fluid and arrow; clicking it turns the plate (right click
 * backwards). 1.7.10's tabs become cofh.core's panels (information, security, redstone control).
 */
@Environment (EnvType.CLIENT)
public class GuiPlate extends AugmentableTileScreen<ContainerPlate> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion", "textures/gui/te1710/plate.png");
    public static final String INFO_DISTANCE = "cofh_core:textures/gui/elements/info_distance.png";
    public static final String INFO_SIGNAL = "cofh_core:textures/gui/elements/info_signal.png";
    public static final String INFO_DURATION = "cofh_core:textures/gui/elements/info_duration.png";
    public static final String INFO_FORCE = "cofh_core:textures/gui/elements/info_force.png";
    public static final String INFO_ANGLE = "cofh_core:textures/gui/elements/info_angle.png";

    protected final TilePlateBase plate;

    public static GuiPlate create(ContainerPlate container, Inventory inv, Component title) {

        return switch (container.tile.getPlateType()) {
            case SIGNAL -> new Signal(container, inv, title);
            case IMPULSE -> new Impulse(container, inv, title);
            case TRANSLOCATE -> new Translocate(container, inv, title);
            case CHARGE -> new Charge(container, inv, title);
            case EXCURSION -> new Excursion(container, inv, title);
            case TELEPORT -> new GuiPlateTeleport(container, inv, title);
            default -> new GuiPlate(container, inv, title);
        };
    }

    public GuiPlate(ContainerPlate container, Inventory inv, Component title) {

        super(container, inv, container.tile, title);
        plate = container.tile;
        texture = TEXTURE;
        imageHeight = 100;
        drawInventory = false;
        info = generatePanelInfo("tab.thermalexpansion.plate." + plate.getPlateType().id());
    }

    @Override
    public void init() {

        super.init();
        // 1.7.10 left a TODO for a "filterSecure" option: secured plates ignore players without access when it is on.
        if (plate.getPlateType() != BlockPlate.Type.TELEPORT) {
            addElement(itemButton(152, 74, () -> new net.minecraft.world.item.ItemStack(net.minecraft.core.Registry.ITEM.get(new ResourceLocation("thermal", "lock"))), () -> plate.isFilterSecure(),
                    b -> send(ContainerPlate.ACTION_FILTER, buf -> buf.writeBoolean(!plate.isFilterSecure())),
                    () -> List.of(Component.translatable("info.thermalexpansion.plate.secure_filter." + (plate.isFilterSecure() ? "on" : "off"))))
                    .setVisible(() -> plate.hasSecurity()));
        }
    }

    /** A 20x20 sheet button showing an item; "lit" draws the pressed (blue) background. */
    protected ElementBase itemButton(int x, int y, Supplier<net.minecraft.world.item.ItemStack> icon, Supplier<Boolean> lit, IntConsumer onClick, Supplier<List<Component>> tooltip) {

        return new ElementBase(this, x, y, 20, 20) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderSystem.setShaderTexture(0, GuiPlate.this.texture);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                drawTexturedModalRect(poseStack, posX(), posY(), 216, lit.get() ? 62 : 42, 20, 20);
            }

            @Override
            public void drawForeground(PoseStack poseStack, int mouseX, int mouseY) {

                itemRenderer.renderGuiItem(icon.get(), posX() + 2, posY() + 2);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                onClick.accept(mouseButton);
                playClickSound(0.7F);
                return true;
            }
        }.setTooltipFactory((e, mx, my) -> tooltip.get());
    }

    @Override
    public void containerTick() {

        super.containerTick();
        if (!plate.canPlayerChange(player)) {
            onClose();
        }
    }

    protected void send(int action, java.util.function.Consumer<net.minecraft.network.FriendlyByteBuf> writer) {

        menu.sendAction(action, writer);
    }

    /** 1.7.10 shift/right click steps of the plate screens. */
    protected static int step(int mouseButton) {

        if (Screen.hasShiftDown()) {
            return mouseButton == 1 ? 5 : 10;
        }
        return 1;
    }

    protected ElementBase info(int x, int y, String texture, String tooltip) {

        return new ElementTexture(this, x, y).setSize(24, 24).setTexture(texture, 24, 24)
                .setTooltipFactory((e, mx, my) -> List.of(Component.translatable(tooltip)));
    }

    /** A -/+ pair from the 1.7.10 sheet (14x14 at u 176/190, rows: normal 0, hover 14, disabled 28). */
    protected void incDec(int x, int y, IntConsumer onChange, Supplier<Boolean> canDec, Supplier<Boolean> canInc) {

        addElement(new SheetButton(this, x, y, 14, 14, 176, 0, button -> {
            onChange.accept(-step(button));
            playClickSound(0.6F);
        }).setEnabled(canDec));
        addElement(new SheetButton(this, x + 16, y, 14, 14, 190, 0, button -> {
            onChange.accept(step(button));
            playClickSound(0.8F);
        }).setEnabled(canInc));
    }

    /** The plate icon: the plate's fluid under its arrow; click to turn the plate. */
    protected void plateIcon(int x, int y) {

        addElement(new ElementBase(this, x, y, 16, 16) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                ResourceLocation fluid = PlateModel.fluidSprite(plate.getPlateType());
                if (fluid != null) {
                    drawSprite(poseStack, fluid, posX(), posY());
                }
                drawSprite(poseStack, PlateModel.topSprite(plate.getFacing()), posX(), posY());
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                if (!plate.canRotate()) {
                    return false;
                }
                int facing = (plate.getFacing() + (mouseButton == 1 ? 5 : 1)) % 6;
                send(ContainerPlate.ACTION_FACING, buf -> buf.writeByte(facing));
                playClickSound(mouseButton == 1 ? 0.6F : 0.8F);
                return true;
            }
        });
    }

    protected void drawSprite(PoseStack poseStack, ResourceLocation id, int x, int y) {

        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(id);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        GuiComponent.blit(poseStack, x, y, 0, 16, 16, sprite);
    }

    protected void centered(PoseStack poseStack, String text, int centerX, int y) {

        fontRenderer().draw(poseStack, text, centerX - fontRenderer().width(text) / 2F, y, 0x404040);
    }

    /** A button drawn from the screen's 1.7.10 sheet. */
    public static class SheetButton extends ElementBase {

        private final int u;
        private final int v;
        private final IntConsumer onClick;
        public Supplier<Integer> uOverride;

        public SheetButton(IGuiAccess gui, int x, int y, int w, int h, int u, int v, IntConsumer onClick) {

            super(gui, x, y, w, h);
            this.u = u;
            this.v = v;
            this.onClick = onClick;
        }

        @Override
        public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

            RenderSystem.setShaderTexture(0, ((GuiPlate) gui).texture);
            int row = !enabled() ? 2 : intersectsWith(mouseX, mouseY) ? 1 : 0;
            int uu = uOverride != null ? uOverride.get() : u;
            drawTexturedModalRect(poseStack, posX(), posY(), uu, v + row * height, width, height);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

            if (!enabled()) {
                return false;
            }
            onClick.accept(mouseButton);
            return true;
        }

    }

    // region PLATES
    /** 1.7.10 {@code GuiPlateSignal}: distance, strength and duration of the signal. */
    public static class Signal extends GuiPlate {

        static final net.minecraft.world.item.Item[] MODE_ICONS = {net.minecraft.world.item.Items.STICK, net.minecraft.world.item.Items.EGG, net.minecraft.world.item.Items.PLAYER_HEAD, net.minecraft.world.item.Items.ZOMBIE_HEAD};

        public Signal(ContainerPlate container, Inventory inv, Component title) {

            super(container, inv, title);
        }

        TilePlateSignal tile() {

            return (TilePlateSignal) plate;
        }

        void sendSettings(int distance, int intensity, int duration) {

            send(ContainerPlate.ACTION_SETTINGS, buf -> {
                buf.writeByte(distance);
                buf.writeByte(intensity);
                buf.writeByte(duration);
            });
        }

        @Override
        public void init() {

            super.init();
            addElement(info(13, 24, INFO_DISTANCE, "info.cofh.distance"));
            addElement(info(49, 24, INFO_SIGNAL, "info.cofh.strength"));
            addElement(info(85, 24, INFO_DURATION, "info.cofh.duration"));
            plateIcon(134, 32);
            TilePlateSignal t = tile();
            incDec(10, 66, d -> sendSettings(t.distance + d, t.intensity, t.duration), () -> t.distance > TilePlateSignal.MIN_DISTANCE, () -> t.distance < TilePlateSignal.MAX_DISTANCE);
            incDec(46, 66, d -> sendSettings(t.distance, t.intensity + d, t.duration), () -> t.intensity > TilePlateSignal.MIN_INTENSITY, () -> t.intensity < TilePlateSignal.MAX_INTENSITY);
            incDec(82, 66, d -> sendSettings(t.distance, t.intensity, t.duration + d), () -> t.duration > TilePlateSignal.MIN_DURATION, () -> t.duration < TilePlateSignal.MAX_DURATION);
            // 1.7.10's collision mode had no control; the port adds one (any entity, living, players, monsters).
            addElement(itemButton(130, 74, () -> new net.minecraft.world.item.ItemStack(MODE_ICONS[Math.floorMod(t.collisionMode, 4)]), () -> false,
                    b -> send(ContainerPlate.ACTION_MODE, buf -> buf.writeByte(t.collisionMode + (b == 1 ? 3 : 1))),
                    () -> List.of(Component.translatable("info.thermalexpansion.plate.signal.mode." + Math.floorMod(t.collisionMode, 4)))));
        }

        @Override
        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

            TilePlateSignal t = tile();
            centered(poseStack, String.valueOf(t.distance + 1), 25, 56);
            centered(poseStack, String.valueOf(t.intensity), 61, 56);
            centered(poseStack, String.valueOf(t.duration), 97, 56);
            super.renderLabels(poseStack, mouseX, mouseY);
        }

    }

    /** 1.7.10 {@code GuiPlateImpulse}: force and angle. */
    public static class Impulse extends GuiPlate {

        public Impulse(ContainerPlate container, Inventory inv, Component title) {

            super(container, inv, title);
        }

        TilePlateImpulse tile() {

            return (TilePlateImpulse) plate;
        }

        /** 1.7.10 steps: 50 (right 10), shift 100 (right 10), ctrl 5 (right 1); the force moves by a fifth. */
        void adjust(boolean force, int delta, int mouseButton) {

            int change;
            if (Screen.hasShiftDown()) {
                change = mouseButton == 1 ? 10 : 100;
            } else if (Screen.hasControlDown()) {
                change = mouseButton == 1 ? 1 : 5;
            } else {
                change = mouseButton == 1 ? 10 : 50;
            }
            TilePlateImpulse t = tile();
            int intensity = t.intensity + (force ? delta * Math.max(1, change / 5) : 0);
            int angle = t.angle + (force ? 0 : delta * change);
            send(ContainerPlate.ACTION_SETTINGS, buf -> {
                buf.writeInt(intensity);
                buf.writeInt(angle);
            });
            playClickSound(delta > 0 ? 0.8F : 0.6F);
        }

        @Override
        public void init() {

            super.init();
            addElement(info(13, 24, INFO_FORCE, "info.cofh.force"));
            addElement(info(85, 24, INFO_ANGLE, "info.cofh.angle"));
            plateIcon(134, 32);
            TilePlateImpulse t = tile();
            addElement(new SheetButton(this, 10, 66, 14, 14, 176, 0, b -> adjust(true, -1, b)).setEnabled(() -> t.intensity > TilePlateImpulse.MIN_INTENSITY));
            addElement(new SheetButton(this, 26, 66, 14, 14, 190, 0, b -> adjust(true, 1, b)).setEnabled(() -> t.intensity < TilePlateImpulse.MAX_INTENSITY));
            addElement(new SheetButton(this, 82, 66, 14, 14, 176, 0, b -> adjust(false, -1, b)).setEnabled(() -> t.angle > TilePlateImpulse.MIN_ANGLE));
            addElement(new SheetButton(this, 98, 66, 14, 14, 190, 0, b -> adjust(false, 1, b)).setEnabled(() -> t.angle < TilePlateImpulse.MAX_ANGLE));
        }

        @Override
        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

            TilePlateImpulse t = tile();
            centered(poseStack, String.format("%.1f", t.intensity / 10D), 25, 56);
            centered(poseStack, String.format("%.1f", t.angle / 10D), 97, 56);
            super.renderLabels(poseStack, mouseX, mouseY);
        }

    }

    /** 1.7.10 {@code GuiPlateTranslocate}: distance. */
    public static class Translocate extends GuiPlate {

        public Translocate(ContainerPlate container, Inventory inv, Component title) {

            super(container, inv, title);
        }

        @Override
        public void init() {

            super.init();
            TilePlateTranslocate t = (TilePlateTranslocate) plate;
            addElement(info(13, 24, INFO_DISTANCE, "info.cofh.distance"));
            plateIcon(134, 32);
            incDec(10, 66, d -> send(ContainerPlate.ACTION_SETTINGS, buf -> buf.writeByte(t.distance + Integer.signum(d))),
                    () -> t.distance > TilePlateTranslocate.MIN_DISTANCE, () -> t.distance < TilePlateTranslocate.MAX_DISTANCE);
        }

        @Override
        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

            centered(poseStack, String.valueOf(((TilePlateTranslocate) plate).distance), 25, 56);
            super.renderLabels(poseStack, mouseX, mouseY);
        }

    }

    /** 1.7.10 {@code GuiPlateCharge}: energy and the "charge items" toggle. */
    public static class Charge extends GuiPlate {

        public Charge(ContainerPlate container, Inventory inv, Component title) {

            super(container, inv, title);
        }

        @Override
        public void init() {

            super.init();
            TilePlateCharge t = (TilePlateCharge) plate;
            addElement(createDefaultEnergyStorage(this, 16, 25, t.getEnergyStorage()));
            SheetButton items = new SheetButton(this, 120, 36, 20, 20, 176, 42, b -> {
                send(ContainerPlate.ACTION_SETTINGS, buf -> buf.writeBoolean(!t.chargeItems));
                playClickSound(t.chargeItems ? 0.6F : 0.8F);
            });
            items.uOverride = () -> t.chargeItems ? 176 : 196;
            items.setTooltipFactory((e, mx, my) -> List.of(Component.translatable("info.thermalexpansion.plate.charge." + (t.chargeItems ? "anything" : "playersOnly"))));
            addElement(items);
        }

    }

    /** 1.7.10 {@code GuiPlateExcursion}: energy and beam length. */
    public static class Excursion extends GuiPlate {

        public Excursion(ContainerPlate container, Inventory inv, Component title) {

            super(container, inv, title);
        }

        @Override
        public void init() {

            super.init();
            TilePlateExcursion t = (TilePlateExcursion) plate;
            addElement(createDefaultEnergyStorage(this, 8, 18, t.getEnergyStorage()));
            addElement(info(49, 24, INFO_DISTANCE, "info.cofh.distance"));
            incDec(46, 66, d -> send(ContainerPlate.ACTION_SETTINGS, buf -> buf.writeByte(t.distance + d)),
                    () -> t.distance > TilePlateExcursion.MIN_DISTANCE, () -> t.distance < TilePlateExcursion.MAX_DISTANCE);
        }

        @Override
        protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

            centered(poseStack, String.valueOf(((TilePlateExcursion) plate).distance + 1), 61, 56);
            super.renderLabels(poseStack, mouseX, mouseY);
        }

    }
    // endregion

}
