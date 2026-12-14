package cofh.lib.util.helpers;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Opens CoFH menus with extra data for the client, through Fabric's extended screen handlers.
 */
public final class MenuHelper {

    private MenuHelper() {

    }

    /**
     * A menu type whose client-side factory reads the extra data written when the menu was opened.
     */
    public static <T extends AbstractContainerMenu> MenuType<T> create(ExtendedScreenHandlerType.ExtendedFactory<T> factory) {

        return new ExtendedScreenHandlerType<>(factory);
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider) {

        openScreen(player, provider, buf -> {
        });
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, BlockPos pos) {

        openScreen(player, provider, buf -> buf.writeBlockPos(pos));
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {

        player.openMenu(new ExtendedScreenHandlerFactory() {

            @Override
            public void writeScreenOpeningData(ServerPlayer serverPlayer, FriendlyByteBuf buf) {

                extraData.accept(buf);
            }

            @Override
            public Component getDisplayName() {

                return provider.getDisplayName();
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer) {

                return provider.createMenu(containerId, inventory, menuPlayer);
            }
        });
    }

}
