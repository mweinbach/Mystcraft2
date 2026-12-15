package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.element.ElementConditionalLayered;
import cofh.core.client.gui.element.panel.ConfigPanel;
import cofh.core.inventory.container.ContainerCoFH;
import cofh.core.util.helpers.GuiHelper;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.util.helpers.BlockHelper;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.device.TileDeviceBase;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;

/**
 * Thermal Expansion 1.12's {@code GuiDeviceBase}: the device's 1.12 background ({@code textures/gui/device/<type>.png})
 * with cofh.core's panels for 1.12's tabs (redstone control, side configuration with auto-transfer toggles, security,
 * information). The side configuration panel shows the device's 1.12 block textures with the 1.12 config overlays.
 */
@Environment (EnvType.CLIENT)
public class GuiDeviceBase<T extends ContainerCoFH> extends AugmentableTileScreen<T> {

    protected final TileDeviceBase device;
    protected final String type;

    public GuiDeviceBase(T container, Inventory inv, TileDeviceBase tile, Component titleIn, String type) {

        super(container, inv, tile, titleIn);
        this.device = tile;
        this.type = type;
        texture = new ResourceLocation("thermalexpansion:textures/gui/device/" + type + ".png");
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.device." + type);
        name = type;
    }

    @Override
    public void init() {

        super.init();
        addPanel(new ConfigPanel(this, device, device, device::getFacing).addConditionals(
                config(() -> Direction.UP), config(() -> BlockHelper.left(device.getFacing())), face(),
                config(() -> BlockHelper.right(device.getFacing())), config(() -> Direction.DOWN), config(() -> BlockHelper.opposite(device.getFacing()))));
    }

    private static final String TEX = "thermalexpansion:block/";

    protected ElementConditionalLayered config(Supplier<Direction> side) {

        return (ElementConditionalLayered) new ElementConditionalLayered(this)
                .addSprite(TEX + "device/device_top", () -> side.get() == Direction.UP)
                .addSprite(TEX + "device/device_bottom", () -> side.get() == Direction.DOWN)
                .addSprite(TEX + "device/device_side", () -> side.get().getAxis() != Direction.Axis.Y)
                .addSprite(TEX + "config/config_blue", () -> device.reconfigControl().getSideConfig(side.get()) == SideConfig.SIDE_INPUT)
                .addSprite(TEX + "config/config_orange", () -> device.reconfigControl().getSideConfig(side.get()) == SideConfig.SIDE_OUTPUT)
                .addSprite(TEX + "config/config_omni", () -> device.reconfigControl().getSideConfig(side.get()) == SideConfig.SIDE_BOTH)
                .addSprite(TEX + "config/config_open", () -> device.reconfigControl().getSideConfig(side.get()) == SideConfig.SIDE_ACCESSIBLE)
                .setSize(16, 16);
    }

    protected ElementConditionalLayered face() {

        return (ElementConditionalLayered) new ElementConditionalLayered(this)
                .addSprite(TEX + "device/device_face_" + type, () -> !isActive())
                .addSprite(TEX + "device/device_active_" + type, this::isActive)
                .setSize(16, 16);
    }

    protected boolean isActive() {

        return device.getBlockState().hasProperty(ACTIVE) ? device.getBlockState().getValue(ACTIVE) : device.isActive;
    }

}
