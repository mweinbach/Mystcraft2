package cofh.thermalexpansion.gui.client.apparatus;

import cofh.core.client.gui.element.ElementConditionalLayered;
import cofh.core.client.gui.element.panel.ConfigPanel;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.core.util.helpers.GuiHelper;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.util.helpers.BlockHelper;
import cofh.thermal.core.client.gui.ThermalGuiHelper;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.apparatus.TileCollector;
import cofh.thermalexpansion.gui.client.device.ElementSheetButton;
import cofh.thermalexpansion.gui.container.apparatus.ContainerCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

import static cofh.core.util.helpers.GuiHelper.createDefaultEnergyStorage;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.format;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * 1.12 {@code GuiCollector} ({@code GuiPoweredBase}: the energy bar and charge slot) with 1.12's tabs (information,
 * redstone control, side configuration, security, augments). Finished by the port: 1.12's GUI was an empty powered
 * screen on the Breaker's texture; this one has its own texture (the Breaker's, with a button sheet built from cofh
 * core's 20 px buttons), shows the area, cycle and buffer, and has the equipment-collection toggle.
 */
@Environment (EnvType.CLIENT)
public class GuiCollector extends AugmentableTileScreen<ContainerCollector> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/apparatus/collector.png");
    private static final String TEX = "thermalexpansion:block/";
    private static final ItemStack ICON = new ItemStack(Items.IRON_CHESTPLATE);

    protected final TileCollector collector;

    public GuiCollector(ContainerCollector container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        collector = container.tile;
        texture = TEXTURE;
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.apparatus." + TileCollector.TYPE);
        name = "apparatus_collector";
    }

    @Override
    public void init() {

        super.init();
        if (tile.getEnergyStorage() != null && tile.getEnergyStorage().getMaxEnergyStored() > 0) {
            addPanel(ThermalGuiHelper.createDefaultEnergyUserPanel(this, tile));
            addElement(GuiHelper.setClearable(createDefaultEnergyStorage(this, 8, 8, tile.getEnergyStorage()), tile, 0));
        }
        addPanel(new ConfigPanel(this, collector, collector, collector::getFacing).addConditionals(
                config(() -> BlockHelper.above(collector.getFacing())), config(() -> BlockHelper.left(collector.getFacing())), face(),
                config(() -> BlockHelper.right(collector.getFacing())), config(() -> BlockHelper.below(collector.getFacing())), config(() -> BlockHelper.opposite(collector.getFacing()))));

        ElementSheetButton button = new ElementSheetButton(this, 148, 54, 20, 20, () -> collector.collectsEquipment() ? 196 : 176, 0, 20, 40, mouseButton -> {
            boolean prev = collector.collectsEquipment();
            playClickSound(prev ? 0.4F : 0.8F);
            collector.setCollectEquipment(!prev);
            TileConfigPacket.sendToServer(collector);
            collector.setCollectEquipment(prev);
        });
        button.setTexture(texture, 256, 256);
        button.setTooltipFactory((element, mouseX, mouseY) -> List.of(
                Component.translatable("gui.thermalexpansion.apparatus.collector.equipment." + (collector.collectsEquipment() ? "on" : "off")),
                Component.translatable("gui.thermalexpansion.apparatus.collector.equipment.info")));
        addElement(button);
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String width = format(1 + 2L * collector.getRadius());
        int x = 32;
        fontRenderer().draw(matrixStack, localize("info.cofh.area") + ": " + width + " x " + width + " x " + format(collector.getDepth() + 1L), x, 22, 0x404040);
        fontRenderer().draw(matrixStack, localize("gui.thermalexpansion.apparatus.cycle", format(collector.getCycle())), x, 34, 0x404040);
        fontRenderer().draw(matrixStack, localize("gui.thermalexpansion.apparatus.buffer", format(collector.getStuffedCount())), x, 46, 0x404040);
        String mode = localize("gui.thermalexpansion.apparatus.collector.mode." + (collector.collectsEquipment() ? "on" : "off"));
        fontRenderer().draw(matrixStack, mode, 144 - fontRenderer().width(mode), 60, 0x404040);
        itemRenderer.renderGuiItem(ICON, 150, 56);
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    protected ElementConditionalLayered config(Supplier<Direction> side) {

        return (ElementConditionalLayered) new ElementConditionalLayered(this)
                .addSprite(TEX + "apparatus/apparatus_side", () -> true)
                .addSprite(TEX + "config/config_orange", () -> collector.reconfigControl().getSideConfig(side.get()) == SideConfig.SIDE_OUTPUT)
                .setSize(16, 16);
    }

    protected ElementConditionalLayered face() {

        return (ElementConditionalLayered) new ElementConditionalLayered(this)
                .addSprite(TEX + "apparatus/apparatus_face_" + TileCollector.TYPE, () -> !isActive())
                .addSprite(TEX + "apparatus/apparatus_active_" + TileCollector.TYPE, this::isActive)
                .setSize(16, 16);
    }

    protected boolean isActive() {

        return collector.getBlockState().hasProperty(ACTIVE) ? collector.getBlockState().getValue(ACTIVE) : collector.isActive;
    }

}
