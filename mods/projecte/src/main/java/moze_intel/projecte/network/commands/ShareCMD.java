/*
 * ProjectE 1.19.2 port - /projecte share (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.network.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import moze_intel.projecte.PEPermissions;
import moze_intel.projecte.impl.share.KnowledgeSharing;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /projecte share}: share transmutation knowledge and EMC with other players. See {@link KnowledgeSharing}.
 * <ul>
 *     <li>{@code add <player>}: invite an online player to your group (creates it when they accept)</li>
 *     <li>{@code accept [<owner>]}, {@code deny [<owner>]}: answer an invite</li>
 *     <li>{@code remove <player>}: remove a member (online or offline) from your group</li>
 *     <li>{@code leave}: leave your group; the owner leaving disbands it</li>
 *     <li>{@code disband}: end your group</li>
 *     <li>{@code list}: show your group and invites</li>
 * </ul>
 */
public class ShareCMD {

	public static ArgumentBuilder<CommandSourceStack, ?> register(CommandBuildContext context) {
		return Commands.literal("share")
				.requires(PEPermissions.COMMAND_SHARE)
				.then(Commands.literal("add")
						.then(Commands.argument("player", EntityArgument.player())
								.executes(ctx -> run(ctx, owner -> KnowledgeSharing.invite(owner, EntityArgument.getPlayer(ctx, "player"))))))
				.then(Commands.literal("accept")
						.executes(ctx -> run(ctx, target -> KnowledgeSharing.accept(target, null)))
						.then(Commands.argument("owner", StringArgumentType.word())
								.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(KnowledgeSharing.pendingInviteOwners(ctx.getSource().getPlayerOrException()), builder))
								.executes(ctx -> run(ctx, target -> KnowledgeSharing.accept(target, StringArgumentType.getString(ctx, "owner"))))))
				.then(Commands.literal("deny")
						.executes(ctx -> run(ctx, target -> KnowledgeSharing.deny(target, null)))
						.then(Commands.argument("owner", StringArgumentType.word())
								.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(KnowledgeSharing.pendingInviteOwners(ctx.getSource().getPlayerOrException()), builder))
								.executes(ctx -> run(ctx, target -> KnowledgeSharing.deny(target, StringArgumentType.getString(ctx, "owner"))))))
				.then(Commands.literal("remove")
						.then(Commands.argument("player", StringArgumentType.word())
								.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(KnowledgeSharing.memberNames(ctx.getSource().getPlayerOrException()), builder))
								.executes(ctx -> run(ctx, owner -> KnowledgeSharing.remove(owner, StringArgumentType.getString(ctx, "player"))))))
				.then(Commands.literal("leave")
						.executes(ctx -> run(ctx, KnowledgeSharing::leave)))
				.then(Commands.literal("disband")
						.executes(ctx -> run(ctx, KnowledgeSharing::disband)))
				.then(Commands.literal("list")
						.executes(ShareCMD::list));
	}

	private static int run(CommandContext<CommandSourceStack> ctx, Action action) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		KnowledgeSharing.Outcome outcome = action.apply(player);
		if (outcome.success()) {
			ctx.getSource().sendSuccess(outcome.message(), false);
			return Command.SINGLE_SUCCESS;
		}
		ctx.getSource().sendFailure(outcome.message());
		return 0;
	}

	private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		for (Component line : KnowledgeSharing.list(player)) {
			ctx.getSource().sendSuccess(line, false);
		}
		return Command.SINGLE_SUCCESS;
	}

	@FunctionalInterface
	private interface Action {

		KnowledgeSharing.Outcome apply(ServerPlayer player) throws CommandSyntaxException;
	}
}
