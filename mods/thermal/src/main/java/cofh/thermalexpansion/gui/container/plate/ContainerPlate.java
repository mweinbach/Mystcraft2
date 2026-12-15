package cofh.thermalexpansion.gui.container.plate;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.core.network.packet.server.ContainerConfigPacket;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import cofh.thermalexpansion.init.TE1710Plates;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The menu of every plate screen (1.7.10 {@code ContainerTEBase} without slots). Screen buttons send actions through
 * it, so the server applies them only for players allowed to change the plate.
 */
public class ContainerPlate extends TileCoFHContainer {

    public static final int ACTION_FACING = 1;
    public static final int ACTION_SETTINGS = 2;
    public static final int ACTION_ASSIGN = 3;
    public static final int ACTION_CLEAR = 4;
    public static final int ACTION_DESTINATION = 5;
    public static final int ACTION_FILTER = 6;
    public static final int ACTION_MODE = 7;

    public final TilePlateBase tile;
    private int pendingAction;
    private Consumer<FriendlyByteBuf> pendingWriter;

    public ContainerPlate(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TE1710Plates.PLATE_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TilePlateBase) world.getBlockEntity(pos);
    }

    /** Client: sends one screen action to the server. */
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
        if (tile != null && player instanceof ServerPlayer serverPlayer && tile.canPlayerChange(player)) {
            tile.handleAction(serverPlayer, action, buffer);
        }
    }

}
