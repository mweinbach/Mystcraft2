/*
 * ProjectE 1.19.2 port - client player capability lookups for client-bound packets.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.network.packets.to_client;

import java.util.Optional;
import moze_intel.projecte.api.capabilities.PECapabilities;
import net.fabricmc.fabric.api.lookup.v1.entity.EntityApiLookup;
import net.minecraft.client.Minecraft;

/**
 * Finds a lookup on the client player. Packet classes are verified on the dedicated server too, and
 * passing a {@code LocalPlayer} straight to {@link PECapabilities#find} makes the verifier load that
 * client-only class there. Keeping the call here means this class only loads when a packet is handled.
 */
public final class ClientCapabilities {

	private ClientCapabilities() {
	}

	public static <T> Optional<T> find(EntityApiLookup<T, Void> lookup) {
		return PECapabilities.find(lookup, Minecraft.getInstance().player);
	}
}
