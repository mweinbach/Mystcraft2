/*
 * ProjectE 1.19.2 port - Fabric replacement for an upstream class.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.integration;

import moze_intel.projecte.PECore;
import moze_intel.projecte.integration.curios.CuriosIntegration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

/**
 * The Fabric counterpart of upstream's {@code IntegrationHelper}. Curios has no Fabric build; Trinkets, which Tekxit 4
 * ships, takes its place under the same names, so the shared items that upstream gives the "curio" capability go in
 * Trinkets slots instead. The One Probe has no Fabric build and is not offered.
 */
public class IntegrationHelper {

	public static final String CURIO_MODID = "trinkets";
	public static final String TOP_MODID = "theoneprobe";

	public static final ResourceLocation CURIOS_KLEIN_STAR = PECore.rl("curios/empty_klein_star");

	public static void sendIMCMessages() {
		if (FabricLoader.getInstance().isModLoaded(CURIO_MODID)) {
			CuriosIntegration.sendIMC();
		}
	}
}
