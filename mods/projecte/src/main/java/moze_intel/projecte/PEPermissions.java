package moze_intel.projecte;

import java.util.function.Predicate;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * ProjectE's command permission nodes ({@code projecte.command.<name>}), answered by fabric-permissions-api, which
 * LuckPerms and other Fabric permission mods implement. Upstream declared the same nodes through Forge's PermissionAPI.
 */
public class PEPermissions {

	//Commands
	public static final CommandPermissionNode COMMAND = new CommandPermissionNode(node("command"), Commands.LEVEL_ALL, true);

	public static final CommandPermissionNode COMMAND_CLEAR_KNOWLEDGE = nodeOpCommand("clear_knowledge");
	public static final CommandPermissionNode COMMAND_DUMP_MISSING = nodeOpCommand("dump_missing");
	public static final CommandPermissionNode COMMAND_REMOVE_EMC = nodeOpCommand("remove_emc");
	public static final CommandPermissionNode COMMAND_RESET_EMC = nodeOpCommand("reset_emc");
	public static final CommandPermissionNode COMMAND_SET_EMC = nodeOpCommand("set_emc");
	public static final CommandPermissionNode COMMAND_SHOW_BAG = nodeOpCommand("show_bag");
	public static final CommandPermissionNode COMMAND_EMC = nodeOpCommand("emc");
	public static final CommandPermissionNode COMMAND_EMC_ADD = nodeSubCommand(COMMAND_EMC, "add");
	public static final CommandPermissionNode COMMAND_EMC_REMOVE = nodeSubCommand(COMMAND_EMC, "remove");
	public static final CommandPermissionNode COMMAND_EMC_SET = nodeSubCommand(COMMAND_EMC, "set");
	public static final CommandPermissionNode COMMAND_EMC_TEST = nodeSubCommand(COMMAND_EMC, "test");
	public static final CommandPermissionNode COMMAND_EMC_GET = nodeSubCommand(COMMAND_EMC, "get");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE = nodeOpCommand("knowledge");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_CLEAR = nodeSubCommand(COMMAND_KNOWLEDGE, "clear");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_LEARN = nodeSubCommand(COMMAND_KNOWLEDGE, "learn");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_UNLEARN = nodeSubCommand(COMMAND_KNOWLEDGE, "unlearn");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_TEST = nodeSubCommand(COMMAND_KNOWLEDGE, "test");
	//Port: /projecte share (not upstream), open to every player like the root command
	public static final CommandPermissionNode COMMAND_SHARE = new CommandPermissionNode(node("command.share"), Commands.LEVEL_ALL, true);

	private static String node(String name) {
		return PECore.MODID + "." + name;
	}

	private static CommandPermissionNode nodeOpCommand(String nodeName) {
		//Without a permission mod only operators pass, through the fallback level
		return new CommandPermissionNode(node("command." + nodeName), Commands.LEVEL_GAMEMASTERS, false);
	}

	private static CommandPermissionNode nodeSubCommand(CommandPermissionNode parent, String nodeName) {
		//Because sub commands can assume that the parent was checked before getting to them, they default to allowed
		// The main benefit for them to have their own node is just in case someone wants to do more restricting
		return new CommandPermissionNode(parent.node + "." + nodeName, parent.fallbackLevel, true);
	}

	/**
	 * @param node          The permission node a permission mod can grant or deny.
	 * @param fallbackLevel The vanilla permission level that always passes.
	 * @param defaultValue  The answer for a player when no permission mod decides the node.
	 */
	public record CommandPermissionNode(String node, int fallbackLevel, boolean defaultValue) implements Predicate<CommandSourceStack> {

		@Override
		public boolean test(CommandSourceStack source) {
			//The permission level is checked first, as upstream does, so operators and the console always pass
			return source.hasPermission(fallbackLevel) || source.source instanceof ServerPlayer player && Permissions.check(player, node, defaultValue);
		}
	}
}
