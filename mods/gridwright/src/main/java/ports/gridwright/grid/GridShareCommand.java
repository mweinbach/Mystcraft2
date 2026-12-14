package ports.gridwright.grid;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import ports.gridwright.grid.ShareGroups.Group;
import ports.gridwright.grid.ShareGroups.Invite;
import ports.gridwright.grid.ShareGroups.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * {@code /gridwright share}: players pool their Grid Power with other players (see {@link ShareGroups}).
 * Every subcommand needs no permission because players only manage their own sharing; operators
 * (permission level 2) may also inspect anyone's group with {@code list <player>}.
 *
 * <ul>
 *     <li>{@code add <player>}: invite an online player to your group (only its owner may invite).</li>
 *     <li>{@code accept <owner>} / {@code deny <owner>}: answer an invite.</li>
 *     <li>{@code remove <player>}: the owner removes a member or withdraws an invite.</li>
 *     <li>{@code leave}: leave your group.</li>
 *     <li>{@code list [player]}: show your group and open invites.</li>
 * </ul>
 */
public final class GridShareCommand {

    private static final String PREFIX = "commands.gridwright.share.";

    private GridShareCommand() { }

    private static final SuggestionProvider<CommandSourceStack> INVITERS = (context, builder) -> {
        ServerPlayer self = context.getSource().getPlayer();
        if (self == null) return builder.buildFuture();
        MinecraftServer server = context.getSource().getServer();
        return SharedSuggestionProvider.suggest(ShareGroups.get(server).invitesTo(self.getUUID(), server.getTickCount())
                .stream().map(Invite::inviterName), builder);
    };

    private static final SuggestionProvider<CommandSourceStack> MEMBERS_AND_INVITEES = (context, builder) -> {
        ServerPlayer self = context.getSource().getPlayer();
        if (self == null) return builder.buildFuture();
        MinecraftServer server = context.getSource().getServer();
        ShareGroups data = ShareGroups.get(server);
        Stream<String> members = data.groupOf(self.getUUID()).stream()
                .flatMap(group -> group.members().entrySet().stream().filter(member -> !member.getKey().equals(self.getUUID())))
                .map(Map.Entry::getValue);
        Stream<String> invitees = data.invitesFrom(self.getUUID(), server.getTickCount()).stream().map(Invite::inviteeName);
        return SharedSuggestionProvider.suggest(Stream.concat(members, invitees), builder);
    };

    private static final SuggestionProvider<CommandSourceStack> EVERY_MEMBER = (context, builder) ->
            SharedSuggestionProvider.suggest(ShareGroups.get(context.getSource().getServer()).groups().stream()
                    .flatMap(group -> group.members().values().stream()), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gridwright").then(Commands.literal("share")
                .then(Commands.literal("add").then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> invite(context.getSource(), EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("accept").then(Commands.argument("owner", StringArgumentType.word()).suggests(INVITERS)
                        .executes(context -> accept(context.getSource(), word(context, "owner")))))
                .then(Commands.literal("deny").then(Commands.argument("owner", StringArgumentType.word()).suggests(INVITERS)
                        .executes(context -> deny(context.getSource(), word(context, "owner")))))
                .then(Commands.literal("remove").then(Commands.argument("player", StringArgumentType.word())
                        .suggests(MEMBERS_AND_INVITEES).executes(context -> remove(context.getSource(), word(context, "player")))))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource())))
                .then(Commands.literal("list").executes(context -> list(context.getSource()))
                        .then(Commands.argument("player", StringArgumentType.word()).requires(source -> source.hasPermission(2))
                                .suggests(EVERY_MEMBER).executes(context -> inspect(context.getSource(), word(context, "player")))))));
    }

    private static String word(CommandContext<CommandSourceStack> context, String name) {
        return StringArgumentType.getString(context, name);
    }

    /** {@code /gridwright share add <target>}. */
    public static int invite(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ShareGroups data = data(source, self);
        String selfName = name(self);
        String targetName = name(target);
        Result result = data.invite(self.getUUID(), selfName, target.getUUID(), targetName, server.getTickCount());
        if (result != Result.OK) return fail(source, data, self.getUUID(), result, targetName);
        source.sendSuccess(message("invited", targetName, ShareGroups.INVITE_TICKS / (60 * 20)), false);
        target.sendSystemMessage(message("invite_received", selfName).append(" ")
                .append(button("accept_button", "/gridwright share accept " + selfName, ChatFormatting.GREEN)).append(" ")
                .append(button("deny_button", "/gridwright share deny " + selfName, ChatFormatting.RED)));
        return 1;
    }

    /** {@code /gridwright share accept <owner>}. */
    public static int accept(CommandSourceStack source, String inviterName) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ShareGroups data = data(source, self);
        Optional<UUID> inviter = data.findInviter(self.getUUID(), inviterName, server.getTickCount());
        if (inviter.isEmpty()) return fail(source, data, self.getUUID(), Result.NO_INVITE, inviterName);
        Result result = data.accept(self.getUUID(), name(self), inviter.get(), server.getTickCount());
        if (result != Result.OK) return fail(source, data, self.getUUID(), result, inviterName);
        Group group = data.groupOf(self.getUUID()).orElseThrow();
        source.sendSuccess(message("joined", group.ownerName(), group.size()), false);
        PlayerTeam team = server.getScoreboard().getPlayersTeam(name(self));
        if (team != null) source.sendSuccess(message("team_note", team.getName()), false);
        tellMembers(server, group, self.getUUID(), message("member_joined", name(self), group.size()));
        return 1;
    }

    /** {@code /gridwright share deny <owner>}. */
    public static int deny(CommandSourceStack source, String inviterName) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ShareGroups data = data(source, self);
        Optional<UUID> inviter = data.findInviter(self.getUUID(), inviterName, server.getTickCount());
        Result result = inviter.isEmpty() ? Result.NO_INVITE : data.deny(self.getUUID(), inviter.get(), server.getTickCount());
        if (result != Result.OK) return fail(source, data, self.getUUID(), result, inviterName);
        source.sendSuccess(message("denied", inviterName), false);
        tell(server, inviter.get(), message("invite_denied", name(self)));
        return 1;
    }

    /** {@code /gridwright share remove <player>}. */
    public static int remove(CommandSourceStack source, String targetName) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ShareGroups data = data(source, self);
        long now = server.getTickCount();
        Optional<Group> before = data.groupOf(self.getUUID());
        if (before.isPresent() && !before.get().owner().equals(self.getUUID())) {
            return fail(source, data, self.getUUID(), Result.NOT_OWNER, targetName);
        }
        Optional<UUID> target = data.findMemberOrInvitee(self.getUUID(), targetName, now);
        if (target.isEmpty()) {
            Result missing = before.isEmpty() && data.invitesFrom(self.getUUID(), now).isEmpty() ? Result.NOT_IN_GROUP : Result.NOT_MEMBER;
            return fail(source, data, self.getUUID(), missing, targetName);
        }
        String memberName = before.map(group -> group.members().get(target.get())).orElse(null);
        String shownName = memberName != null ? memberName : targetName;
        List<UUID> remaining = before.map(group -> new ArrayList<>(group.members().keySet())).orElseGet(ArrayList::new);
        Result result = data.remove(self.getUUID(), target.get(), now);
        switch (result) {
            case OK -> {
                source.sendSuccess(message("removed", shownName), false);
                tell(server, target.get(), message("you_were_removed", name(self)));
                remaining.remove(target.get());
                remaining.remove(self.getUUID());
                Optional<Group> after = data.groupOf(self.getUUID());
                if (after.isEmpty()) {
                    source.sendSuccess(message("dissolved"), false);
                    remaining.forEach(member -> tell(server, member, message("dissolved")));
                } else {
                    remaining.forEach(member -> tell(server, member, message("member_removed", name(self), shownName)));
                }
                return 1;
            }
            case INVITE_CANCELLED -> {
                source.sendSuccess(message("invite_cancelled", shownName), false);
                tell(server, target.get(), message("invite_withdrawn", name(self)));
                return 1;
            }
            default -> {
                return fail(source, data, self.getUUID(), result, targetName);
            }
        }
    }

    /** {@code /gridwright share leave}. */
    public static int leave(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ShareGroups data = data(source, self);
        Optional<Group> before = data.groupOf(self.getUUID());
        List<UUID> remaining = before.map(group -> new ArrayList<>(group.members().keySet())).orElseGet(ArrayList::new);
        remaining.remove(self.getUUID());
        UUID oldOwner = before.map(Group::owner).orElse(null);
        Result result = data.leave(self.getUUID());
        if (result != Result.OK) return fail(source, data, self.getUUID(), result, name(self));
        source.sendSuccess(message("left"), false);
        Optional<Group> after = remaining.isEmpty() ? Optional.empty() : data.groupOf(remaining.get(0));
        if (after.isEmpty()) {
            remaining.forEach(member -> tell(server, member, message("dissolved")));
        } else {
            Group group = after.get();
            remaining.forEach(member -> tell(server, member, message("member_left", name(self), group.size())));
            if (self.getUUID().equals(oldOwner)) tell(server, group.owner(), message("now_owner"));
        }
        return 1;
    }

    /** {@code /gridwright share list}. */
    public static int list(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer self = source.getPlayerOrException();
        ShareGroups data = data(source, self);
        describe(source, data, self.getUUID(), name(self), true);
        return 1;
    }

    /** {@code /gridwright share list <player>}, for operators. */
    public static int inspect(CommandSourceStack source, String playerName) {
        MinecraftServer server = source.getServer();
        ShareGroups data = ShareGroups.get(server);
        Optional<UUID> player = data.findMember(playerName);
        if (player.isEmpty()) {
            ServerPlayer online = server.getPlayerList().getPlayerByName(playerName);
            if (online != null) player = Optional.of(online.getUUID());
        }
        if (player.isEmpty()) {
            source.sendSuccess(message("list.other_none", playerName), false);
            return 0;
        }
        describe(source, data, player.get(), playerName, false);
        return 1;
    }

    private static void describe(CommandSourceStack source, ShareGroups data, UUID player, String playerName, boolean self) {
        long now = source.getServer().getTickCount();
        Optional<Group> group = data.groupOf(player);
        if (group.isPresent()) {
            source.sendSuccess(message("list.group", group.get().ownerName(), group.get().size(),
                    String.join(", ", group.get().members().values())), false);
        } else {
            source.sendSuccess(self ? message("list.none") : message("list.other_none", playerName), false);
        }
        List<String> sent = data.invitesFrom(player, now).stream().map(Invite::inviteeName).toList();
        if (!sent.isEmpty()) source.sendSuccess(message("list.sent", String.join(", ", sent)), false);
        List<String> received = data.invitesTo(player, now).stream().map(Invite::inviterName).toList();
        if (!received.isEmpty()) source.sendSuccess(message("list.received", String.join(", ", received)), false);
    }

    private static int fail(CommandSourceStack source, ShareGroups data, UUID self, Result result, String subject) {
        String owner = data.groupOf(self).map(Group::ownerName).orElse("?");
        source.sendFailure(switch (result) {
            case SELF -> message("error.self");
            case NOT_OWNER -> message("error.not_owner", owner);
            case ALREADY_MEMBER -> message("error.already_member", subject);
            case TARGET_IN_GROUP -> message("error.target_in_group", subject);
            case NO_INVITE -> message("error.no_invite", subject);
            case IN_GROUP -> message("error.in_group");
            case STALE_INVITE -> message("error.stale", subject);
            case NOT_IN_GROUP -> message("error.not_in_group");
            case NOT_MEMBER -> message("error.not_member", subject);
            case OK, INVITE_CANCELLED -> Component.empty();
        });
        return 0;
    }

    private static ShareGroups data(CommandSourceStack source, ServerPlayer self) {
        ShareGroups data = ShareGroups.get(source.getServer());
        data.rename(self.getUUID(), name(self));
        return data;
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private static MutableComponent message(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    private static MutableComponent button(String key, String command, ChatFormatting colour) {
        return message(key).withStyle(style -> style.withColor(colour)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    private static void tell(MinecraftServer server, UUID player, Component message) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) online.sendSystemMessage(message);
    }

    private static void tellMembers(MinecraftServer server, Group group, UUID except, Component message) {
        for (UUID member : group.members().keySet()) {
            if (!member.equals(except)) tell(server, member, message);
        }
    }
}
