package moze_intel.projecte.utils;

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
 * Opens ProjectE's menus. Every ProjectE menu type is a Fabric {@code ExtendedScreenHandlerType}, whose client-side
 * constructor reads the extra data written here; upstream used Forge's {@code NetworkHooks.openScreen}.
 */
public final class MenuHelper {

	private MenuHelper() {
	}

	public static void openMenu(ServerPlayer player, MenuProvider provider) {
		openMenu(player, provider, buf -> {
		});
	}

	public static void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
		openMenu(player, provider, buf -> buf.writeBlockPos(pos));
	}

	public static void openMenu(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraDataWriter) {
		player.openMenu(new ExtendedScreenHandlerFactory() {
			@Nullable
			@Override
			public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player menuPlayer) {
				return provider.createMenu(windowId, inventory, menuPlayer);
			}

			@Override
			public Component getDisplayName() {
				return provider.getDisplayName();
			}

			@Override
			public void writeScreenOpeningData(ServerPlayer menuPlayer, FriendlyByteBuf buf) {
				extraDataWriter.accept(buf);
			}
		});
	}
}
