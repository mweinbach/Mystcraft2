package mekanism.common.base;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import me.lucko.fabric.api.permissions.v0.Permissions;
import mekanism.common.Mekanism;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Mekanism's permission nodes. Upstream declares them through Forge's PermissionAPI; the Fabric port asks fabric-permissions-api,
 * which LuckPerms and other permission mods answer, and falls back to each node's default resolver when no permission mod decides.
 * Every Mekanism node is a boolean node. fabric-permissions-api has no synchronous offline query, so offline checks use the default
 * resolver.
 */
public class MekanismPermissions {

    private static final List<PermissionNode> NODES_TO_REGISTER = new ArrayList<>();
    private static final PermissionResolver PLAYER_IS_OP = (player, uuid) -> player != null && player.hasPermissions(Commands.LEVEL_GAMEMASTERS);
    private static final PermissionResolver ALWAYS_TRUE = (player, uuid) -> true;

    public static final PermissionNode BYPASS_SECURITY = node("bypass_security",
          (player, uuid) -> player != null && player.server.getPlayerList().isOp(player.getGameProfile()));

    //Commands
    public static final CommandPermissionNode COMMAND = new CommandPermissionNode(node("command",
          (player, uuid) -> player != null && player.hasPermissions(Commands.LEVEL_ALL)), Commands.LEVEL_ALL);

    public static final CommandPermissionNode COMMAND_BUILD = nodeOpCommand("build");
    public static final CommandPermissionNode COMMAND_BUILD_REMOVE = nodeSubCommand(COMMAND_BUILD, "remove");

    public static final CommandPermissionNode COMMAND_CHUNK = nodeOpCommand("chunk");
    public static final CommandPermissionNode COMMAND_CHUNK_CLEAR = nodeSubCommand(COMMAND_CHUNK, "clear");
    public static final CommandPermissionNode COMMAND_CHUNK_FLUSH = nodeSubCommand(COMMAND_CHUNK, "flush");
    public static final CommandPermissionNode COMMAND_CHUNK_UNWATCH = nodeSubCommand(COMMAND_CHUNK, "unwatch");
    public static final CommandPermissionNode COMMAND_CHUNK_WATCH = nodeSubCommand(COMMAND_CHUNK, "watch");

    public static final CommandPermissionNode COMMAND_DEBUG = nodeOpCommand("debug");
    public static final CommandPermissionNode COMMAND_FORCE_RETROGEN = nodeOpCommand("force_retrogen");

    public static final CommandPermissionNode COMMAND_RADIATION = nodeOpCommand("radiation");
    public static final CommandPermissionNode COMMAND_RADIATION_ADD = nodeSubCommand(COMMAND_RADIATION, "add");
    public static final CommandPermissionNode COMMAND_RADIATION_ADD_ENTITY = nodeSubCommand(COMMAND_RADIATION, "add_entity");
    public static final CommandPermissionNode COMMAND_RADIATION_ADD_ENTITY_OTHERS = nodeSubCommand(COMMAND_RADIATION_ADD_ENTITY, "others");
    public static final CommandPermissionNode COMMAND_RADIATION_GET = nodeSubCommand(COMMAND_RADIATION, "get");
    public static final CommandPermissionNode COMMAND_RADIATION_HEAL = nodeSubCommand(COMMAND_RADIATION, "heal");
    public static final CommandPermissionNode COMMAND_RADIATION_HEAL_OTHERS = nodeSubCommand(COMMAND_RADIATION_HEAL, "others");
    public static final CommandPermissionNode COMMAND_RADIATION_REDUCE = nodeSubCommand(COMMAND_RADIATION, "reduce");
    public static final CommandPermissionNode COMMAND_RADIATION_REDUCE_OTHERS = nodeSubCommand(COMMAND_RADIATION_REDUCE, "others");
    public static final CommandPermissionNode COMMAND_RADIATION_REMOVE_ALL = nodeSubCommand(COMMAND_RADIATION, "remove.all");

    public static final CommandPermissionNode COMMAND_TEST_RULES = nodeOpCommand("test_rules");
    public static final CommandPermissionNode COMMAND_TP = nodeOpCommand("tp");
    public static final CommandPermissionNode COMMAND_TP_POP = nodeOpCommand("tp_pop");

    private static CommandPermissionNode nodeOpCommand(String nodeName) {
        PermissionNode node = node("command." + nodeName, PLAYER_IS_OP);
        return new CommandPermissionNode(node, Commands.LEVEL_GAMEMASTERS);
    }

    private static CommandPermissionNode nodeSubCommand(CommandPermissionNode parent, String nodeName) {
        //Because sub commands can assume that the parent was checked before getting to them, we can have a default resolver of always true
        // The main benefit for them to have their own node is just in case someone wants to do more restricting
        PermissionNode node = subNode(parent.node, nodeName, ALWAYS_TRUE);
        return new CommandPermissionNode(node, parent.fallbackLevel);
    }

    /**
     * @apiNote For use in sub nodes that don't know if there parent has been checked yet.
     */
    private static PermissionNode subNode(PermissionNode parent, String nodeName) {
        return subNode(parent, nodeName, (player, uuid) -> getPermission(player, uuid, parent));
    }

    private static PermissionNode subNode(PermissionNode parent, String nodeName, PermissionResolver defaultResolver) {
        String fullParentName = parent.getNodeName();
        //Strip the modid from the parent's node name
        String parentName = fullParentName.substring(fullParentName.indexOf('.') + 1);
        return node(parentName + "." + nodeName, defaultResolver);
    }

    private static PermissionNode node(String nodeName, PermissionResolver defaultResolver) {
        PermissionNode node = new PermissionNode(Mekanism.MODID + "." + nodeName, defaultResolver);
        NODES_TO_REGISTER.add(node);
        return node;
    }

    /**
     * @return Every node Mekanism declares.
     */
    public static List<PermissionNode> getNodes() {
        return Collections.unmodifiableList(NODES_TO_REGISTER);
    }

    private static boolean getPermission(@Nullable ServerPlayer player, UUID playerUUID, PermissionNode node) {
        if (player == null) {
            return node.getOffline(playerUUID);
        }
        return node.get(player);
    }

    public record CommandPermissionNode(PermissionNode node, int fallbackLevel) implements Predicate<CommandSourceStack> {

        @Override
        public boolean test(CommandSourceStack source) {
            //See https://github.com/MinecraftForge/MinecraftForge/commit/f7eea35cb9b043aae0a3866a9578724aa7560585 for details on why
            // has permission is checked first and the implications
            return source.hasPermission(fallbackLevel) || source.source instanceof ServerPlayer player && node.get(player);
        }
    }

    /**
     * A boolean permission node.
     *
     * @param nodeName        The full node name, starting with {@code mekanism.}.
     * @param defaultResolver The answer when no permission mod decides the node.
     */
    public record PermissionNode(String nodeName, PermissionResolver defaultResolver) {

        public String getNodeName() {
            return nodeName;
        }

        public PermissionResolver getDefaultResolver() {
            return defaultResolver;
        }

        /**
         * Asks the installed permission mod, or the default resolver when none decides.
         */
        public boolean get(ServerPlayer player) {
            return Permissions.check(player, nodeName, defaultResolver.resolve(player, player.getUUID()));
        }

        /**
         * The answer for a player who is not online, which is always the default resolver's.
         */
        public boolean getOffline(UUID player) {
            return defaultResolver.resolve(null, player);
        }
    }

    @FunctionalInterface
    public interface PermissionResolver {

        boolean resolve(@Nullable ServerPlayer player, UUID playerUUID);
    }
}
