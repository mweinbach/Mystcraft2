/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import java.math.BigInteger;
import moze_intel.projecte.impl.capability.KnowledgeImpl;
import net.minecraft.nbt.CompoundTag;

/**
 * The knowledge and EMC a {@link ShareGroup} pools: upstream's knowledge implementation with no player behind it. Its
 * input and lock slots are never used; each member keeps their own ({@link SharedKnowledgeView}).
 */
public final class SharedKnowledgePool extends KnowledgeImpl.DefaultImpl {

	private final ShareGroup group;

	SharedKnowledgePool(ShareGroup group) {
		super(null);
		this.group = group;
	}

	@Override
	protected void fireChangedEvent() {
		group.onKnowledgeChanged();
	}

	@Override
	public void setEmc(BigInteger emc) {
		super.setEmc(emc);
		group.markDirty();
	}

	@Override
	public void deserializeNBT(CompoundTag properties) {
		super.deserializeNBT(properties);
		group.markDirty();
	}
}
