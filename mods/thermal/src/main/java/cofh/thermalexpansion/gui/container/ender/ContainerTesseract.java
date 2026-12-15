package cofh.thermalexpansion.gui.container.ender;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.init.TETesseract;
import cofh.thermalexpansion.network.TesseractPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.7.10's {@code ContainerTEBase(inventory, tile, false, false)} for the Tesseract: no slots, no player inventory.
 * On the server it keeps the client's frequency list current: it sends the list of the Tesseract's channel when the
 * screen opens and again whenever the channel changes (access mode or owner), and players stop seeing the screen
 * once they lose access (1.7.10 {@code GuiTesseract#updateScreen}).
 */
public class ContainerTesseract extends TileCoFHContainer {

    public final TileTesseract tile;
    private String sentChannel;

    public ContainerTesseract(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TETesseract.TESSERACT_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileTesseract) world.getBlockEntity(pos);
    }

    @Override
    public void broadcastChanges() {

        super.broadcastChanges();
        if (tile != null && player instanceof ServerPlayer serverPlayer) {
            String channel = tile.channel();
            if (!channel.equals(sentChannel)) {
                sentChannel = channel;
                TesseractPackets.sendChannel(serverPlayer, channel);
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {

        return tile != null && super.stillValid(player) && tile.canAccess(player);
    }

}
