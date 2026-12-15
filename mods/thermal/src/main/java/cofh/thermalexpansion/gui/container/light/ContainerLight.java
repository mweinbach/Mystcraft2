package cofh.thermalexpansion.gui.container.light;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.core.network.packet.server.ContainerConfigPacket;
import cofh.thermalexpansion.block.light.TileLight;
import cofh.thermalexpansion.init.TE1710Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The light screen's menu (1.7.10 {@code ContainerTEBase} without slots); screen actions go through it.
 */
public class ContainerLight extends TileCoFHContainer {

    public final TileLight tile;
    private int pendingAction;
    private Consumer<FriendlyByteBuf> pendingWriter;

    public ContainerLight(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TE1710Lights.LIGHT_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileLight) world.getBlockEntity(pos);
    }

    public void sendAction(int action, Consumer<FriendlyByteBuf> writer) {

        pendingAction = action;
        pendingWriter = writer;
        ContainerConfigPacket.sendToServer(this);
        pendingWriter = null;
    }

    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        buffer.writeByte(pendingAction);
        if (pendingWriter != null) {
            pendingWriter.accept(buffer);
        }
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        int action = buffer.readByte();
        if (tile != null && tile.canPlayerChange(player)) {
            tile.handleAction(action, buffer);
        }
    }

}
