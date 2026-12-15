/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * The world's share groups and the transfers owed to players who were offline when they left one, saved with the
 * overworld as {@code data/projecte_shared_knowledge.dat}.
 */
public final class ShareData extends SavedData {

	public static final String NAME = "projecte_shared_knowledge";

	private final Map<UUID, ShareGroup> groupsByOwner = new LinkedHashMap<>();
	private final Map<UUID, ShareGroup> groupsByPlayer = new HashMap<>();
	private final Map<UUID, PendingTransfer> pending = new HashMap<>();

	public static ShareData get(ServerLevel overworld) {
		return overworld.getDataStorage().computeIfAbsent(ShareData::load, ShareData::new, NAME);
	}

	/**
	 * @return The group the player owns or is a member of.
	 */
	@Nullable
	public ShareGroup groupOf(UUID player) {
		return groupsByPlayer.get(player);
	}

	public Collection<ShareGroup> groups() {
		return Collections.unmodifiableCollection(groupsByOwner.values());
	}

	/**
	 * @return What a player who left a group while offline is owed at their next login, if anything.
	 */
	@Nullable
	public PendingTransfer pending(UUID player) {
		return pending.get(player);
	}

	ShareGroup create(UUID owner, String ownerName) {
		ShareGroup group = new ShareGroup(this, owner, ownerName);
		groupsByOwner.put(owner, group);
		groupsByPlayer.put(owner, group);
		setDirty();
		return group;
	}

	void addMember(ShareGroup group, UUID player, String name) {
		group.addMember(player, name);
		groupsByPlayer.put(player, group);
		setDirty();
	}

	void removeMember(ShareGroup group, UUID player) {
		group.removeMember(player);
		groupsByPlayer.remove(player, group);
		setDirty();
	}

	void remove(ShareGroup group) {
		groupsByOwner.remove(group.owner(), group);
		for (UUID player : group.everyone()) {
			groupsByPlayer.remove(player, group);
		}
		group.forgetViews();
		setDirty();
	}

	void addPending(UUID player, @Nullable CompoundTag knowledge, BigInteger emc) {
		PendingTransfer previous = pending.get(player);
		if (previous != null) {
			//Never lose owed EMC; the latest knowledge copy is a superset of what they could have had before
			emc = emc.add(previous.emc());
			if (knowledge == null) {
				knowledge = previous.knowledge();
			}
		}
		pending.put(player, new PendingTransfer(knowledge, emc));
		setDirty();
	}

	@Nullable
	PendingTransfer takePending(UUID player) {
		PendingTransfer transfer = pending.remove(player);
		if (transfer != null) {
			setDirty();
		}
		return transfer;
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		ListTag groupList = new ListTag();
		for (ShareGroup group : groupsByOwner.values()) {
			groupList.add(group.save());
		}
		tag.put("groups", groupList);
		ListTag pendingList = new ListTag();
		for (Map.Entry<UUID, PendingTransfer> entry : pending.entrySet()) {
			CompoundTag transfer = new CompoundTag();
			transfer.putUUID("player", entry.getKey());
			if (entry.getValue().knowledge() != null) {
				transfer.put("knowledge", entry.getValue().knowledge());
			}
			transfer.putString("emc", entry.getValue().emc().toString());
			pendingList.add(transfer);
		}
		tag.put("pending", pendingList);
		return tag;
	}

	public static ShareData load(CompoundTag tag) {
		ShareData data = new ShareData();
		ListTag groupList = tag.getList("groups", Tag.TAG_COMPOUND);
		for (int i = 0; i < groupList.size(); i++) {
			ShareGroup group = ShareGroup.load(data, groupList.getCompound(i));
			if (data.groupsByPlayer.containsKey(group.owner())) {
				//A player can only be in one group; keep the first, as the second could never have been made
				continue;
			}
			data.groupsByOwner.put(group.owner(), group);
			for (UUID player : group.everyone()) {
				data.groupsByPlayer.putIfAbsent(player, group);
			}
		}
		ListTag pendingList = tag.getList("pending", Tag.TAG_COMPOUND);
		for (int i = 0; i < pendingList.size(); i++) {
			CompoundTag transfer = pendingList.getCompound(i);
			String emc = transfer.getString("emc");
			data.pending.put(transfer.getUUID("player"), new PendingTransfer(transfer.contains("knowledge", Tag.TAG_COMPOUND) ? transfer.getCompound("knowledge") : null,
					emc.isEmpty() ? BigInteger.ZERO : new BigInteger(emc)));
		}
		return data;
	}

	/**
	 * @param knowledge The learned items to replace the player's own with, or null to keep theirs.
	 * @param emc       EMC to add to the player's own.
	 */
	public record PendingTransfer(@Nullable CompoundTag knowledge, BigInteger emc) {
	}
}
