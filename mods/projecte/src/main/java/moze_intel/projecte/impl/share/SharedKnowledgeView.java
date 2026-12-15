/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.impl.capability.PlayerData;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_client.knowledge.KnowledgeSyncPKT;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import ports.projecte.inventory.IItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * What a share group member's knowledge lookup answers: the group's knowledge and EMC, and the member's own
 * transmutation input and lock slots (which hold real items, so they are never shared). Changes are sent to every
 * online member.
 */
public final class SharedKnowledgeView implements IKnowledgeProvider {

	private final ShareGroup group;
	private final ServerPlayer player;
	private final IKnowledgeProvider personal;

	SharedKnowledgeView(ShareGroup group, ServerPlayer player, IKnowledgeProvider personal) {
		this.group = group;
		this.player = player;
		this.personal = personal;
	}

	boolean isFor(ServerPlayer player, IKnowledgeProvider personal) {
		return this.player == player && this.personal == personal;
	}

	public ShareGroup group() {
		return group;
	}

	private IKnowledgeProvider pool() {
		return group.rawPool();
	}

	@Override
	public boolean hasFullKnowledge() {
		return pool().hasFullKnowledge();
	}

	@Override
	public void setFullKnowledge(boolean fullKnowledge) {
		pool().setFullKnowledge(fullKnowledge);
	}

	@Override
	public void clearKnowledge() {
		boolean hadKnowledge = pool().hasFullKnowledge() || !pool().getKnowledge().isEmpty();
		pool().clearKnowledge();
		if (hadKnowledge) {
			//Callers only tell the player they asked for; every member's client must forget it
			group.syncClear(player);
		}
	}

	@Override
	public boolean hasKnowledge(@NotNull ItemInfo info) {
		return pool().hasKnowledge(info);
	}

	@Override
	public boolean addKnowledge(@NotNull ItemInfo info) {
		return pool().addKnowledge(info);
	}

	@Override
	public boolean removeKnowledge(@NotNull ItemInfo info) {
		return pool().removeKnowledge(info);
	}

	@NotNull
	@Override
	public Set<ItemInfo> getKnowledge() {
		return pool().getKnowledge();
	}

	@NotNull
	@Override
	public IItemHandler getInputAndLocks() {
		return personal.getInputAndLocks();
	}

	@Override
	public BigInteger getEmc() {
		return pool().getEmc();
	}

	@Override
	public void setEmc(BigInteger emc) {
		pool().setEmc(emc);
	}

	/**
	 * Sends this player everything, as upstream does on login, respawn and dimension change. Other members already
	 * have it.
	 */
	@Override
	public void sync(@NotNull ServerPlayer player) {
		PacketHandler.sendTo(new KnowledgeSyncPKT(group.view(player, PlayerData.personalKnowledge(player)).serializeNBT()), player);
	}

	@Override
	public void syncEmc(@NotNull ServerPlayer player) {
		group.syncEmc(player);
	}

	@Override
	public void syncKnowledgeChange(@NotNull ServerPlayer player, ItemInfo change, boolean learned) {
		group.syncChange(player, change, learned);
	}

	@Override
	public void syncInputAndLocks(@NotNull ServerPlayer player, List<Integer> slotsChanged, TargetUpdateType updateTargets) {
		personal.syncInputAndLocks(player, slotsChanged, updateTargets);
	}

	@Override
	public void receiveInputsAndLocks(Map<Integer, ItemStack> changes) {
		personal.receiveInputsAndLocks(changes);
	}

	/**
	 * @return The group's knowledge and EMC with this member's slots, in upstream's format (what the client loads).
	 */
	@Override
	public CompoundTag serializeNBT() {
		CompoundTag tag = pool().serializeNBT();
		tag.put(KnowledgeCopies.INPUT_LOCKS, personal.serializeNBT().getCompound(KnowledgeCopies.INPUT_LOCKS));
		return tag;
	}

	/**
	 * Loads slots into this member's own data, and adds the knowledge to the group's and sets its EMC.
	 */
	@Override
	public void deserializeNBT(CompoundTag nbt) {
		if (nbt.contains(KnowledgeCopies.INPUT_LOCKS, Tag.TAG_COMPOUND)) {
			CompoundTag own = personal.serializeNBT();
			own.put(KnowledgeCopies.INPUT_LOCKS, nbt.getCompound(KnowledgeCopies.INPUT_LOCKS));
			personal.deserializeNBT(own);
		}
		KnowledgeCopies.mergeKnowledge(pool(), nbt);
		if (nbt.contains(KnowledgeCopies.EMC, Tag.TAG_STRING)) {
			String emc = nbt.getString(KnowledgeCopies.EMC);
			pool().setEmc(emc.isEmpty() ? BigInteger.ZERO : new BigInteger(emc));
		}
	}
}
