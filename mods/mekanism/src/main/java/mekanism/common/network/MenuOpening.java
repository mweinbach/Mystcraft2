package mekanism.common.network;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Opens Mekanism's menus, whose types are Fabric {@code ExtendedScreenHandlerType}s: the extra data is written into Fabric's open screen packet, and the
 * client builds the menu from it. Replaces Forge's {@code NetworkHooks.openScreen}.
 */
public final class MenuOpening {

    private MenuOpening() {
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider) {
        openScreen(player, provider, buf -> {
        });
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        openScreen(player, provider, buf -> buf.writeBlockPos(pos));
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter) {
        if (!player.level.isClientSide) {
            player.openMenu(new ExtendedProvider(provider, extraDataWriter));
        }
    }

    private record ExtendedProvider(MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter) implements ExtendedScreenHandlerFactory {

        @Override
        public Component getDisplayName() {
            return provider.getDisplayName();
        }

        @Nullable
        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return provider.createMenu(windowId, inventory, player);
        }

        @Override
        public void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buf) {
            extraDataWriter.accept(buf);
        }
    }
}
