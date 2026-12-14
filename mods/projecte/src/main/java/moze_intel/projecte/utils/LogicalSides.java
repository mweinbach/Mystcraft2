package moze_intel.projecte.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/**
 * The running logical server and which side the current thread is on. Upstream asked Forge's ServerLifecycleHooks
 * and compared thread groups; on Fabric the server is tracked through Fabric API's lifecycle events.
 */
public final class LogicalSides {

	@Nullable
	private static volatile MinecraftServer server;

	private LogicalSides() {
	}

	/**
	 * Called first thing by the main entrypoint, so the server is known before any other starting listener runs.
	 */
	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(started -> server = started);
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
	}

	/**
	 * @return The running logical server (dedicated or integrated), or null when none is running.
	 */
	@Nullable
	public static MinecraftServer currentServer() {
		return server;
	}

	/**
	 * @return Whether the current thread is the logical server's main thread.
	 */
	public static boolean isServerThread() {
		MinecraftServer current = server;
		return current != null && current.isSameThread();
	}

	/**
	 * @return Whether this is the physical client.
	 */
	public static boolean isPhysicalClient() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
	}
}
