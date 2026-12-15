/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.event.PlayerKnowledgeChangeEvent;
import moze_intel.projecte.impl.capability.PlayerData;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeClearPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncChangePKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncEmcPKT;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncPKT;
import moze_intel.projecte.utils.LogicalSides;
import moze_intel.projecte.utils.PlayerHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * One owner and the members who share the owner's transmutation knowledge and EMC: every member's knowledge lookup
 * answers a {@link SharedKnowledgeView} of the one {@link SharedKnowledgePool}. Saved in {@link ShareData}.
 */
public final class ShareGroup {

	private final ShareData data;
	private final UUID owner;
	private final Set<UUID> members = new LinkedHashSet<>();
	private final Map<UUID, String> names = new HashMap<>();
	private final SharedKnowledgePool pool = new SharedKnowledgePool(this);
	private final Map<UUID, SharedKnowledgeView> views = new HashMap<>();
	/**
	 * Set when the pool's knowledge changes and cleared when every online member has been told; a change no caller
	 * synced is sent at the end of the tick.
	 */
	private boolean knowledgeDirty;
	private BigInteger lastSyncedEmc = BigInteger.ZERO;
	private boolean loading;

	ShareGroup(ShareData data, UUID owner, String ownerName) {
		this.data = data;
		this.owner = owner;
		this.names.put(owner, ownerName);
	}

	public UUID owner() {
		return owner;
	}

	public boolean isOwner(UUID player) {
		return owner.equals(player);
	}

	/**
	 * @return The members, without the owner, in the order they joined.
	 */
	public Set<UUID> members() {
		return Collections.unmodifiableSet(members);
	}

	/**
	 * @return The owner, then the members.
	 */
	public List<UUID> everyone() {
		List<UUID> everyone = new ArrayList<>(members.size() + 1);
		everyone.add(owner);
		everyone.addAll(members);
		return everyone;
	}

	public boolean contains(UUID player) {
		return owner.equals(player) || members.contains(player);
	}

	/**
	 * @return The player's name when last seen in this group, or their UUID.
	 */
	public String name(UUID player) {
		return names.getOrDefault(player, player.toString());
	}

	@Nullable
	UUID findByName(String name) {
		for (UUID player : everyone()) {
			if (name(player).toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT)) || player.toString().equalsIgnoreCase(name)) {
				return player;
			}
		}
		return null;
	}

	void setName(UUID player, String name) {
		if (!name.equals(names.put(player, name))) {
			markDirty();
		}
	}

	/**
	 * The pooled knowledge and EMC. Use a member's knowledge lookup to change it, so changes reach every member.
	 */
	public IKnowledgeProvider pool() {
		return pool;
	}

	SharedKnowledgePool rawPool() {
		return pool;
	}

	void addMember(UUID player, String name) {
		members.add(player);
		names.put(player, name);
		markDirty();
	}

	void removeMember(UUID player) {
		members.remove(player);
		names.remove(player);
		views.remove(player);
		markDirty();
	}

	void forgetViews() {
		views.clear();
	}

	void forgetView(UUID player) {
		views.remove(player);
	}

	SharedKnowledgeView view(ServerPlayer player, IKnowledgeProvider personal) {
		SharedKnowledgeView view = views.get(player.getUUID());
		if (view == null || !view.isFor(player, personal)) {
			view = new SharedKnowledgeView(this, player, personal);
			views.put(player.getUUID(), view);
		}
		return view;
	}

	void onKnowledgeChanged() {
		if (loading) {
			return;
		}
		knowledgeDirty = true;
		markDirty();
		for (UUID player : everyone()) {
			PlayerKnowledgeChangeEvent.EVENT.invoker().onKnowledgeChange(player);
		}
	}

	void markDirty() {
		if (!loading) {
			data.setDirty();
		}
	}

	/**
	 * @return The members connected to the server, plus {@code actor} if it is a member who is not in the player list
	 * (a fake player).
	 */
	List<ServerPlayer> recipients(@Nullable ServerPlayer actor) {
		List<ServerPlayer> recipients = new ArrayList<>();
		MinecraftServer server = actor != null ? actor.server : LogicalSides.currentServer();
		if (server != null) {
			for (UUID player : everyone()) {
				ServerPlayer online = server.getPlayerList().getPlayer(player);
				if (online != null) {
					recipients.add(online);
				}
			}
		}
		if (actor != null && contains(actor.getUUID()) && !recipients.contains(actor)) {
			recipients.add(actor);
		}
		return recipients;
	}

	/**
	 * Sends every online member all of their (shared) knowledge, EMC and their own slots.
	 */
	void syncAll(@Nullable ServerPlayer actor) {
		for (ServerPlayer player : recipients(actor)) {
			PacketHandler.sendTo(new KnowledgeSyncPKT(view(player, PlayerData.personalKnowledge(player)).serializeNBT()), player);
			PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, pool.getEmc());
		}
		knowledgeDirty = false;
		lastSyncedEmc = pool.getEmc();
	}

	void syncEmc(@Nullable ServerPlayer actor) {
		BigInteger emc = pool.getEmc();
		for (ServerPlayer player : recipients(actor)) {
			PacketHandler.sendTo(new KnowledgeSyncEmcPKT(emc), player);
			PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, emc);
		}
		lastSyncedEmc = emc;
	}

	void syncChange(@Nullable ServerPlayer actor, ItemInfo change, boolean learned) {
		for (ServerPlayer player : recipients(actor)) {
			PacketHandler.sendTo(new KnowledgeSyncChangePKT(change, learned), player);
		}
		knowledgeDirty = false;
	}

	void syncClear(@Nullable ServerPlayer actor) {
		for (ServerPlayer player : recipients(actor)) {
			PacketHandler.sendTo(new KnowledgeClearPKT(), player);
		}
		knowledgeDirty = false;
	}

	/**
	 * Sends what changed without a sync since the last tick.
	 */
	void syncPending() {
		if (knowledgeDirty) {
			syncAll(null);
		} else if (!pool.getEmc().equals(lastSyncedEmc)) {
			syncEmc(null);
		}
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putUUID("owner", owner);
		tag.putString("ownerName", name(owner));
		ListTag memberList = new ListTag();
		for (UUID member : members) {
			CompoundTag memberTag = new CompoundTag();
			memberTag.putUUID("id", member);
			memberTag.putString("name", name(member));
			memberList.add(memberTag);
		}
		tag.put("members", memberList);
		tag.put("pool", pool.serializeNBT());
		return tag;
	}

	static ShareGroup load(ShareData data, CompoundTag tag) {
		ShareGroup group = new ShareGroup(data, tag.getUUID("owner"), tag.getString("ownerName"));
		group.loading = true;
		ListTag memberList = tag.getList("members", Tag.TAG_COMPOUND);
		for (int i = 0; i < memberList.size(); i++) {
			CompoundTag memberTag = memberList.getCompound(i);
			group.addMember(memberTag.getUUID("id"), memberTag.getString("name"));
		}
		group.pool.deserializeNBT(tag.getCompound("pool"));
		group.lastSyncedEmc = group.pool.getEmc();
		group.loading = false;
		return group;
	}
}
