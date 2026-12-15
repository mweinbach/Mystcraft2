/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.impl.capability.PlayerData;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeClearPKT;
import moze_intel.projecte.utils.LogicalSides;
import moze_intel.projecte.utils.PlayerHelper;
import moze_intel.projecte.utils.TransmutationEMCFormatter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import ports.projecte.inventory.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shared transmutation knowledge and EMC between players ({@code /projecte share}).
 * <p>
 * A share group has one owner and any number of members. While a player is in a group, ProjectE's knowledge lookup
 * answers the group's pool for them, so the Transmutation Table and Tablet, the Tome, the knowledge and EMC commands
 * and every addon see one EMC balance and one set of learned items. Each member keeps their own transmutation input and
 * lock slots. EMC is moved, never copied:
 * <ul>
 *     <li>Creating a group (the first accepted invite) moves the owner's EMC and knowledge into the pool; joining
 *     moves the member's EMC into it and adds their learned items.</li>
 *     <li>A member who leaves or is removed keeps a copy of the pool's knowledge; the EMC stays in the pool, and their
 *     own EMC is the zero it became when they joined.</li>
 *     <li>When the owner disbands the group, or its last member goes, the owner gets the pool's knowledge and all of
 *     its EMC; members get knowledge copies.</li>
 * </ul>
 * Players who are offline when they leave a group get what they are owed at their next login. Invites are kept in
 * memory, expire after {@link #INVITE_LIFETIME_TICKS} and are dropped when either player disconnects.
 */
public final class KnowledgeSharing {

	/**
	 * Five minutes.
	 */
	public static final int INVITE_LIFETIME_TICKS = 5 * 60 * 20;

	/**
	 * Invitee, then owner, to invite.
	 */
	private static final Map<UUID, Map<UUID, Invite>> INVITES = new HashMap<>();
	@Nullable
	private static MinecraftServer cachedServer;
	@Nullable
	private static ShareData cachedData;

	private KnowledgeSharing() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(KnowledgeSharing::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID player = handler.getPlayer().getUUID();
			dropInvites(player);
			//Let the disconnected player object go; a new one gets a new view at login
			ShareData data = cachedServer == server ? cachedData : null;
			ShareGroup group = data == null ? null : data.groupOf(player);
			if (group != null) {
				group.forgetView(player);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			INVITES.clear();
			cachedServer = null;
			cachedData = null;
		});
	}

	/**
	 * @return The server's share groups, or null before its overworld exists.
	 */
	@Nullable
	public static ShareData data(@Nullable MinecraftServer server) {
		if (server == null) {
			return null;
		}
		if (cachedServer != server || cachedData == null) {
			ServerLevel overworld = server.overworld();
			if (overworld == null) {
				return null;
			}
			cachedData = ShareData.get(overworld);
			cachedServer = server;
		}
		return cachedData;
	}

	@Nullable
	public static ShareGroup groupOf(ServerPlayer player) {
		ShareData data = data(player.server);
		return data == null ? null : data.groupOf(player.getUUID());
	}

	/**
	 * What ProjectE's knowledge lookup answers: the group's view for a server player in a share group, otherwise the
	 * player's own knowledge.
	 */
	public static IKnowledgeProvider providerFor(Player player, IKnowledgeProvider personal) {
		if (player instanceof ServerPlayer serverPlayer && !player.level.isClientSide) {
			ShareData data = data(serverPlayer.server);
			if (data != null) {
				ShareGroup group = data.groupOf(player.getUUID());
				if (group != null) {
					return group.view(serverPlayer, personal);
				}
			}
		}
		return personal;
	}

	/**
	 * What {@code ITransmutationProxy} answers for an offline player: for a share group member, the group's live
	 * knowledge and EMC (read-only, like upstream's offline providers), otherwise {@code offline}.
	 */
	public static IKnowledgeProvider offlineProvider(UUID player, Supplier<IKnowledgeProvider> offline) {
		ShareData data = data(LogicalSides.currentServer());
		ShareGroup group = data == null ? null : data.groupOf(player);
		return group == null ? offline.get() : new ReadOnlyShare(group.rawPool(), offline.get());
	}

	// ---- Commands ----

	public static Outcome invite(ServerPlayer owner, ServerPlayer target) {
		ShareData data = requireData(owner);
		if (owner.getUUID().equals(target.getUUID())) {
			return Outcome.fail(ShareLang.INVITE_SELF.translate());
		}
		ShareGroup ownGroup = data.groupOf(owner.getUUID());
		if (ownGroup != null && !ownGroup.isOwner(owner.getUUID())) {
			return Outcome.fail(ShareLang.INVITE_NOT_OWNER.translate(ownGroup.name(ownGroup.owner())));
		}
		ShareGroup targetGroup = data.groupOf(target.getUUID());
		if (targetGroup != null) {
			return Outcome.fail((targetGroup == ownGroup ? ShareLang.INVITE_ALREADY_MEMBER : ShareLang.INVITE_TARGET_IN_GROUP).translate(target.getDisplayName()));
		}
		String ownerName = owner.getGameProfile().getName();
		INVITES.computeIfAbsent(target.getUUID(), id -> new LinkedHashMap<>())
				.put(owner.getUUID(), new Invite(owner.getUUID(), ownerName, owner, owner.server.getTickCount() + INVITE_LIFETIME_TICKS));
		MutableComponent accept = ShareLang.ACCEPT_BUTTON.translateColored(ChatFormatting.GREEN).withStyle(style -> style
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/projecte share accept " + ownerName))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ShareLang.ACCEPT_HOVER.translate())));
		MutableComponent deny = ShareLang.DENY_BUTTON.translateColored(ChatFormatting.RED).withStyle(style -> style
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/projecte share deny " + ownerName))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ShareLang.DENY_HOVER.translate())));
		target.sendSystemMessage(ShareLang.INVITE_RECEIVED.translate(owner.getDisplayName()).append(" ").append(accept).append(" ").append(deny));
		return Outcome.ok(ShareLang.INVITE_SENT.translate(target.getDisplayName(), INVITE_LIFETIME_TICKS / 1200));
	}

	/**
	 * Accepts the invite from the named owner, or the only pending invite when {@code ownerName} is null.
	 */
	public static Outcome accept(ServerPlayer target, @Nullable String ownerName) {
		ShareData data = requireData(target);
		Found found = findInvite(target, ownerName);
		if (found.failure != null) {
			return found.failure;
		}
		Invite invite = found.invite;
		if (data.groupOf(target.getUUID()) != null) {
			return Outcome.fail(ShareLang.ACCEPT_IN_GROUP.translate());
		}
		ShareGroup group = data.groupOf(invite.owner);
		if (group != null && !group.isOwner(invite.owner)) {
			removeInvite(target.getUUID(), invite.owner);
			return Outcome.fail(ShareLang.INVITE_OWNER_UNAVAILABLE.translate(invite.ownerName));
		}
		ServerPlayer owner = online(target.server, invite.owner, invite.ownerHint);
		if (group == null) {
			if (owner == null) {
				return Outcome.fail(ShareLang.INVITE_OWNER_OFFLINE.translate(invite.ownerName));
			}
			group = createGroup(data, owner);
		}
		INVITES.remove(target.getUUID());
		join(data, group, target);
		group.syncAll(target);
		Component joined = ShareLang.ACCEPT_MEMBER_JOINED.translate(target.getDisplayName());
		for (ServerPlayer member : group.recipients(owner)) {
			if (member != target) {
				member.sendSystemMessage(joined);
			}
		}
		return Outcome.ok(ShareLang.ACCEPT_JOINED.translate(group.name(group.owner())));
	}

	public static Outcome deny(ServerPlayer target, @Nullable String ownerName) {
		Found found = findInvite(target, ownerName);
		if (found.failure != null) {
			return found.failure;
		}
		removeInvite(target.getUUID(), found.invite.owner);
		ServerPlayer owner = online(target.server, found.invite.owner, found.invite.ownerHint);
		if (owner != null) {
			owner.sendSystemMessage(ShareLang.DENY_NOTIFY.translate(target.getDisplayName()));
		}
		return Outcome.ok(ShareLang.DENY_DENIED.translate(found.invite.ownerName));
	}

	/**
	 * The owner removes the named member, who may be offline.
	 */
	public static Outcome remove(ServerPlayer owner, String memberName) {
		ShareGroup group = groupOf(owner);
		if (group == null || !group.isOwner(owner.getUUID())) {
			return Outcome.fail(ShareLang.REMOVE_NOT_OWNER.translate());
		}
		UUID member = group.findByName(memberName);
		if (member == null) {
			return Outcome.fail(ShareLang.REMOVE_NOT_MEMBER.translate(memberName));
		}
		return remove(owner, member, owner.server.getPlayerList().getPlayer(member));
	}

	/**
	 * The owner removes a member.
	 *
	 * @param online The member, if they are online (a fake player counts if passed here).
	 */
	public static Outcome remove(ServerPlayer owner, UUID member, @Nullable ServerPlayer online) {
		ShareData data = requireData(owner);
		ShareGroup group = data.groupOf(owner.getUUID());
		if (group == null || !group.isOwner(owner.getUUID())) {
			return Outcome.fail(ShareLang.REMOVE_NOT_OWNER.translate());
		}
		if (group.isOwner(member)) {
			return Outcome.fail(ShareLang.REMOVE_SELF.translate());
		}
		String name = group.name(member);
		if (!group.members().contains(member)) {
			return Outcome.fail(ShareLang.REMOVE_NOT_MEMBER.translate(name));
		}
		if (online != null) {
			online.sendSystemMessage(ShareLang.REMOVE_NOTIFY.translate(owner.getDisplayName()));
		}
		detach(data, group, member, online, owner, true);
		return Outcome.ok(ShareLang.REMOVE_SUCCESS.translate(name));
	}

	/**
	 * A member leaves; the owner leaving disbands the group.
	 */
	public static Outcome leave(ServerPlayer player) {
		ShareData data = requireData(player);
		ShareGroup group = data.groupOf(player.getUUID());
		if (group == null) {
			return Outcome.fail(ShareLang.NOT_IN_GROUP.translate());
		}
		if (group.isOwner(player.getUUID())) {
			return disband(player);
		}
		String ownerName = group.name(group.owner());
		Component left = ShareLang.LEAVE_NOTIFY.translate(player.getDisplayName());
		for (ServerPlayer member : group.recipients(null)) {
			if (member != player) {
				member.sendSystemMessage(left);
			}
		}
		detach(data, group, player.getUUID(), player, null, true);
		return Outcome.ok(ShareLang.LEAVE_SUCCESS.translate(ownerName));
	}

	public static Outcome disband(ServerPlayer owner) {
		ShareData data = requireData(owner);
		ShareGroup group = data.groupOf(owner.getUUID());
		if (group == null) {
			return Outcome.fail(ShareLang.NOT_IN_GROUP.translate());
		}
		if (!group.isOwner(owner.getUUID())) {
			return Outcome.fail(ShareLang.DISBAND_NOT_OWNER.translate());
		}
		Component notify = ShareLang.DISBAND_NOTIFY.translate(owner.getDisplayName());
		for (UUID member : new ArrayList<>(group.members())) {
			ServerPlayer online = owner.server.getPlayerList().getPlayer(member);
			if (online != null) {
				online.sendSystemMessage(notify);
			}
			detach(data, group, member, online, owner, false);
		}
		BigInteger emc = dissolve(data, group, owner, false);
		return Outcome.ok(ShareLang.DISBAND_SUCCESS.translate(formatEmc(emc)));
	}

	/**
	 * @return Lines describing the player's group and invites.
	 */
	public static List<Component> list(ServerPlayer player) {
		List<Component> lines = new ArrayList<>();
		ShareGroup group = groupOf(player);
		if (group == null) {
			lines.add(ShareLang.NOT_IN_GROUP.translate());
		} else {
			lines.add(ShareLang.LIST_HEADER.translate(group.name(group.owner()), formatEmc(group.pool().getEmc())));
			for (UUID id : group.everyone()) {
				boolean isOnline = player.server.getPlayerList().getPlayer(id) != null || id.equals(player.getUUID());
				Component status = isOnline ? ShareLang.LIST_ONLINE.translateColored(ChatFormatting.GREEN) : ShareLang.LIST_OFFLINE.translateColored(ChatFormatting.GRAY);
				lines.add((group.isOwner(id) ? ShareLang.LIST_OWNER : ShareLang.LIST_MEMBER).translate(group.name(id), status));
			}
			if (group.isOwner(player.getUUID())) {
				long now = player.server.getTickCount();
				List<String> outgoing = new ArrayList<>();
				for (Map.Entry<UUID, Map<UUID, Invite>> entry : INVITES.entrySet()) {
					Invite invite = entry.getValue().get(player.getUUID());
					if (invite != null && invite.expiresAt > now) {
						ServerPlayer invitee = player.server.getPlayerList().getPlayer(entry.getKey());
						outgoing.add(invitee == null ? entry.getKey().toString() : invitee.getGameProfile().getName());
					}
				}
				if (!outgoing.isEmpty()) {
					lines.add(ShareLang.LIST_INVITES_OUT.translate(String.join(", ", outgoing)));
				}
			}
		}
		List<String> incoming = pendingInviteOwners(player);
		if (!incoming.isEmpty()) {
			lines.add(ShareLang.LIST_INVITES_IN.translate(String.join(", ", incoming)));
		}
		return lines;
	}

	/**
	 * @return The names of the owners whose unexpired invites the player has.
	 */
	public static List<String> pendingInviteOwners(ServerPlayer player) {
		List<String> owners = new ArrayList<>();
		Map<UUID, Invite> invites = INVITES.get(player.getUUID());
		if (invites != null) {
			long now = player.server.getTickCount();
			for (Invite invite : invites.values()) {
				if (invite.expiresAt > now) {
					owners.add(invite.ownerName);
				}
			}
		}
		return owners;
	}

	/**
	 * @return The names of the members of the player's group other than the player, for command suggestions.
	 */
	public static List<String> memberNames(ServerPlayer player) {
		List<String> names = new ArrayList<>();
		ShareGroup group = groupOf(player);
		if (group != null) {
			for (UUID member : group.members()) {
				names.add(group.name(member));
			}
		}
		return names;
	}

	/**
	 * Makes a pending invite expire now, as if its five minutes had passed. For GameTests and admin tooling.
	 */
	public static void expireInvite(UUID target, UUID owner) {
		Map<UUID, Invite> invites = INVITES.get(target);
		Invite invite = invites == null ? null : invites.get(owner);
		if (invite != null) {
			invites.put(owner, new Invite(invite.owner, invite.ownerName, invite.ownerHint, Long.MIN_VALUE));
		}
	}

	public static boolean hasInvite(UUID target, UUID owner) {
		Map<UUID, Invite> invites = INVITES.get(target);
		return invites != null && invites.containsKey(owner);
	}

	// ---- Lifecycle ----

	/**
	 * Called when a player logs in, before their knowledge is sent: gives them what they are owed from groups they
	 * left while offline, and remembers their current name.
	 */
	public static void onPlayerJoin(ServerPlayer player) {
		ShareData data = data(player.server);
		if (data == null) {
			return;
		}
		ShareData.PendingTransfer transfer = data.takePending(player.getUUID());
		if (transfer != null) {
			IKnowledgeProvider personal = PlayerData.personalKnowledge(player);
			if (transfer.knowledge() != null) {
				KnowledgeCopies.replaceKnowledge(personal, transfer.knowledge());
			}
			personal.setEmc(personal.getEmc().add(transfer.emc()));
			player.sendSystemMessage(transfer.emc().signum() > 0 ? ShareLang.PENDING_APPLIED_EMC.translate(formatEmc(transfer.emc())) : ShareLang.PENDING_APPLIED.translate());
		}
		ShareGroup group = data.groupOf(player.getUUID());
		if (group != null) {
			group.setName(player.getUUID(), player.getGameProfile().getName());
		}
	}

	/**
	 * Drops pooled knowledge that no longer has EMC after a remap, as upstream does for each player, and tells members.
	 */
	public static void pruneStaleKnowledge(@Nullable MinecraftServer server) {
		ShareData data = data(server);
		if (data != null) {
			for (ShareGroup group : data.groups()) {
				if (group.rawPool().pruneStaleKnowledge()) {
					group.markDirty();
					group.syncAll(null);
				}
			}
		}
	}

	private static void tick(MinecraftServer server) {
		if (cachedServer != server || cachedData == null) {
			return;
		}
		for (ShareGroup group : cachedData.groups()) {
			group.syncPending();
		}
		if (server.getTickCount() % 20 == 0 && !INVITES.isEmpty()) {
			long now = server.getTickCount();
			for (Iterator<Map<UUID, Invite>> it = INVITES.values().iterator(); it.hasNext(); ) {
				Map<UUID, Invite> invites = it.next();
				//Keep expired invites a minute, so accepting one says it expired
				invites.values().removeIf(invite -> invite.expiresAt + 1200 < now);
				if (invites.isEmpty()) {
					it.remove();
				}
			}
		}
	}

	// ---- Membership changes ----

	private static ShareGroup createGroup(ShareData data, ServerPlayer owner) {
		IKnowledgeProvider personal = PlayerData.personalKnowledge(owner);
		ShareGroup group = data.create(owner.getUUID(), owner.getGameProfile().getName());
		closeTransmutation(owner);
		KnowledgeCopies.mergeKnowledge(group.rawPool(), KnowledgeCopies.knowledgeOf(personal));
		group.rawPool().setEmc(personal.getEmc());
		personal.setEmc(BigInteger.ZERO);
		PacketHandler.sendTo(new KnowledgeClearPKT(), owner);
		return group;
	}

	private static void join(ShareData data, ShareGroup group, ServerPlayer member) {
		IKnowledgeProvider personal = PlayerData.personalKnowledge(member);
		closeTransmutation(member);
		KnowledgeCopies.mergeKnowledge(group.rawPool(), KnowledgeCopies.knowledgeOf(personal));
		group.rawPool().setEmc(group.rawPool().getEmc().add(personal.getEmc()));
		personal.setEmc(BigInteger.ZERO);
		data.addMember(group, member.getUUID(), member.getGameProfile().getName());
		PacketHandler.sendTo(new KnowledgeClearPKT(), member);
	}

	/**
	 * Takes a member out of the group with a copy of its knowledge; the EMC stays.
	 *
	 * @param online    The member if online, else they get the copy at their next login.
	 * @param ownerHint The owner, if online (fake players are not in the player list).
	 */
	private static void detach(ShareData data, ShareGroup group, UUID member, @Nullable ServerPlayer online, @Nullable ServerPlayer ownerHint, boolean dissolveIfEmpty) {
		CompoundTag knowledge = KnowledgeCopies.knowledgeOf(group.rawPool());
		data.removeMember(group, member);
		if (online != null) {
			IKnowledgeProvider personal = PlayerData.personalKnowledge(online);
			closeTransmutation(online);
			KnowledgeCopies.replaceKnowledge(personal, knowledge);
			resync(online, personal);
		} else {
			data.addPending(member, knowledge, BigInteger.ZERO);
		}
		if (dissolveIfEmpty && group.members().isEmpty()) {
			dissolve(data, group, ownerHint, true);
		}
	}

	/**
	 * Ends the group: the owner gets its knowledge and all of its EMC.
	 *
	 * @return The EMC the owner got.
	 */
	private static BigInteger dissolve(ShareData data, ShareGroup group, @Nullable ServerPlayer ownerHint, boolean tellOwner) {
		CompoundTag knowledge = KnowledgeCopies.knowledgeOf(group.rawPool());
		BigInteger emc = group.rawPool().getEmc();
		MinecraftServer server = ownerHint != null ? ownerHint.server : LogicalSides.currentServer();
		ServerPlayer owner = server == null ? null : online(server, group.owner(), ownerHint);
		data.remove(group);
		if (owner != null) {
			IKnowledgeProvider personal = PlayerData.personalKnowledge(owner);
			closeTransmutation(owner);
			KnowledgeCopies.replaceKnowledge(personal, knowledge);
			personal.setEmc(personal.getEmc().add(emc));
			resync(owner, personal);
			if (tellOwner) {
				owner.sendSystemMessage(ShareLang.DISSOLVED.translate(formatEmc(emc)));
			}
		} else {
			data.addPending(group.owner(), knowledge, emc);
		}
		return emc;
	}

	private static void closeTransmutation(ServerPlayer player) {
		//The open menu holds the provider it was opened with
		if (player.containerMenu instanceof TransmutationContainer) {
			player.closeContainer();
		}
	}

	private static void resync(ServerPlayer player, IKnowledgeProvider personal) {
		PacketHandler.sendTo(new KnowledgeClearPKT(), player);
		personal.sync(player);
		PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, personal.getEmc());
	}

	// ---- Helpers ----

	@Nullable
	private static ServerPlayer online(MinecraftServer server, UUID player, @Nullable ServerPlayer hint) {
		ServerPlayer online = server.getPlayerList().getPlayer(player);
		if (online != null) {
			return online;
		}
		if (hint != null && hint.getUUID().equals(player) && !hint.isRemoved() && !hint.hasDisconnected()) {
			return hint;
		}
		return null;
	}

	private static ShareData requireData(ServerPlayer player) {
		ShareData data = data(player.server);
		if (data == null) {
			throw new IllegalStateException("The server has no overworld to keep share groups in");
		}
		return data;
	}

	private static Found findInvite(ServerPlayer target, @Nullable String ownerName) {
		Map<UUID, Invite> invites = INVITES.get(target.getUUID());
		if (invites == null || invites.isEmpty()) {
			return new Found(null, Outcome.fail(ShareLang.INVITE_NONE.translate()));
		}
		Invite invite = null;
		if (ownerName == null) {
			if (invites.size() > 1) {
				return new Found(null, Outcome.fail(ShareLang.INVITE_AMBIGUOUS.translate(String.join(", ", pendingInviteOwners(target)))));
			}
			invite = invites.values().iterator().next();
		} else {
			for (Invite candidate : invites.values()) {
				if (candidate.ownerName.toLowerCase(Locale.ROOT).equals(ownerName.toLowerCase(Locale.ROOT))) {
					invite = candidate;
					break;
				}
			}
			if (invite == null) {
				return new Found(null, Outcome.fail(ShareLang.INVITE_NONE_FROM.translate(ownerName)));
			}
		}
		if (invite.expiresAt <= target.server.getTickCount()) {
			removeInvite(target.getUUID(), invite.owner);
			return new Found(null, Outcome.fail(ShareLang.INVITE_EXPIRED.translate(invite.ownerName)));
		}
		return new Found(invite, null);
	}

	private static void removeInvite(UUID target, UUID owner) {
		Map<UUID, Invite> invites = INVITES.get(target);
		if (invites != null) {
			invites.remove(owner);
			if (invites.isEmpty()) {
				INVITES.remove(target);
			}
		}
	}

	private static void dropInvites(UUID player) {
		INVITES.remove(player);
		for (Iterator<Map<UUID, Invite>> it = INVITES.values().iterator(); it.hasNext(); ) {
			Map<UUID, Invite> invites = it.next();
			invites.remove(player);
			if (invites.isEmpty()) {
				it.remove();
			}
		}
	}

	private static Component formatEmc(BigInteger emc) {
		return TransmutationEMCFormatter.formatEMC(emc);
	}

	private record Invite(UUID owner, String ownerName, @Nullable ServerPlayer ownerHint, long expiresAt) {
	}

	private record Found(@Nullable Invite invite, @Nullable Outcome failure) {
	}

	/**
	 * The result of a share command, with the message for the player who ran it.
	 */
	public record Outcome(boolean success, Component message) {

		static Outcome ok(Component message) {
			return new Outcome(true, message);
		}

		static Outcome fail(Component message) {
			return new Outcome(false, message);
		}
	}

	/**
	 * An offline member's view for {@code ITransmutationProxy}: the group's live knowledge and EMC with the member's
	 * saved slots. Read-only, as upstream's offline providers are.
	 */
	private record ReadOnlyShare(IKnowledgeProvider pool, IKnowledgeProvider offline) implements IKnowledgeProvider {

		@Override
		public boolean hasFullKnowledge() {
			return pool.hasFullKnowledge();
		}

		@Override
		public void setFullKnowledge(boolean fullKnowledge) {
		}

		@Override
		public void clearKnowledge() {
		}

		@Override
		public boolean hasKnowledge(@NotNull ItemInfo info) {
			return pool.hasKnowledge(info);
		}

		@Override
		public boolean addKnowledge(@NotNull ItemInfo info) {
			return false;
		}

		@Override
		public boolean removeKnowledge(@NotNull ItemInfo info) {
			return false;
		}

		@NotNull
		@Override
		public Set<ItemInfo> getKnowledge() {
			return pool.getKnowledge();
		}

		@NotNull
		@Override
		public IItemHandler getInputAndLocks() {
			return offline.getInputAndLocks();
		}

		@Override
		public BigInteger getEmc() {
			return pool.getEmc();
		}

		@Override
		public void setEmc(BigInteger emc) {
		}

		@Override
		public void sync(@NotNull ServerPlayer player) {
		}

		@Override
		public void syncEmc(@NotNull ServerPlayer player) {
		}

		@Override
		public void syncKnowledgeChange(@NotNull ServerPlayer player, ItemInfo change, boolean learned) {
		}

		@Override
		public void syncInputAndLocks(@NotNull ServerPlayer player, List<Integer> slotsChanged, TargetUpdateType updateTargets) {
		}

		@Override
		public void receiveInputsAndLocks(Map<Integer, ItemStack> changes) {
		}

		@Override
		public CompoundTag serializeNBT() {
			CompoundTag tag = pool.serializeNBT();
			tag.put(KnowledgeCopies.INPUT_LOCKS, offline.serializeNBT().getCompound(KnowledgeCopies.INPUT_LOCKS));
			return tag;
		}

		@Override
		public void deserializeNBT(CompoundTag nbt) {
		}
	}
}
