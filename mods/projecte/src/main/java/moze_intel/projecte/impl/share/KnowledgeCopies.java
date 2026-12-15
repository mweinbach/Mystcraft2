/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.util.LinkedHashSet;
import java.util.Set;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * Copies learned items between knowledge providers through upstream's saved form ({@code knowledge} and
 * {@code fullknowledge}), leaving the target's EMC ({@code transmutationEmc}) and input and lock slots ({@code inputlock})
 * as they were.
 */
final class KnowledgeCopies {

	static final String EMC = "transmutationEmc";
	static final String KNOWLEDGE = "knowledge";
	static final String FULL_KNOWLEDGE = "fullknowledge";
	static final String INPUT_LOCKS = "inputlock";

	private KnowledgeCopies() {
	}

	/**
	 * @return The provider's learned items and Tome flag, without its EMC or slots.
	 */
	static CompoundTag knowledgeOf(IKnowledgeProvider provider) {
		CompoundTag all = provider.serializeNBT();
		CompoundTag knowledge = new CompoundTag();
		knowledge.put(KNOWLEDGE, all.getList(KNOWLEDGE, Tag.TAG_COMPOUND).copy());
		knowledge.putBoolean(FULL_KNOWLEDGE, all.getBoolean(FULL_KNOWLEDGE));
		return knowledge;
	}

	/**
	 * Makes the target know exactly the given items.
	 */
	static void replaceKnowledge(IKnowledgeProvider target, CompoundTag knowledge) {
		CompoundTag tag = target.serializeNBT();
		tag.put(KNOWLEDGE, knowledge.getList(KNOWLEDGE, Tag.TAG_COMPOUND).copy());
		tag.putBoolean(FULL_KNOWLEDGE, knowledge.getBoolean(FULL_KNOWLEDGE));
		target.clearKnowledge();
		target.deserializeNBT(tag);
	}

	/**
	 * Teaches the target the given items too; it keeps what it knew.
	 */
	static void mergeKnowledge(IKnowledgeProvider target, CompoundTag knowledge) {
		CompoundTag tag = target.serializeNBT();
		Set<ItemInfo> union = new LinkedHashSet<>();
		read(tag, union);
		read(knowledge, union);
		ListTag list = new ListTag();
		for (ItemInfo info : union) {
			list.add(info.write(new CompoundTag()));
		}
		tag.put(KNOWLEDGE, list);
		tag.putBoolean(FULL_KNOWLEDGE, tag.getBoolean(FULL_KNOWLEDGE) || knowledge.getBoolean(FULL_KNOWLEDGE));
		target.clearKnowledge();
		target.deserializeNBT(tag);
	}

	private static void read(CompoundTag tag, Set<ItemInfo> into) {
		ListTag list = tag.getList(KNOWLEDGE, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			ItemInfo info = ItemInfo.read(list.getCompound(i));
			if (info != null) {
				into.add(info);
			}
		}
	}
}
