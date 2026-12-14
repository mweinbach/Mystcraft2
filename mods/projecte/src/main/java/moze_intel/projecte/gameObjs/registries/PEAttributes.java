package moze_intel.projecte.gameObjs.registries;

import moze_intel.projecte.PECore;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * Entity attributes ProjectE adds. Upstream used Forge's {@code forge:step_height_addition}; on Fabric ProjectE owns
 * {@code projecte:step_height_addition}, which the step assist (Gem Boots, Swiftwolf's Rending Gale) raises and the port's
 * entity mixin adds to every step.
 */
public final class PEAttributes {

	private static Attribute stepHeightAddition;

	private PEAttributes() {
	}

	/**
	 * The step-height attribute, registered on first use. Living entities build their default attributes during bootstrap,
	 * before mod initializers run, so the attribute registry is already frozen then; it is opened for this one entry.
	 */
	public static synchronized Attribute stepHeightAddition() {
		if (stepHeightAddition == null) {
			Attribute attribute = new RangedAttribute("projecte.stepHeight", 0.0D, -512.0D, 512.0D).setSyncable(true);
			if (Registry.ATTRIBUTE instanceof MappedRegistry<Attribute> mapped) {
				boolean frozen = mapped.frozen;
				mapped.frozen = false;
				try {
					Registry.register(Registry.ATTRIBUTE, PECore.rl("step_height_addition"), attribute);
				} finally {
					mapped.frozen = frozen;
				}
			} else {
				Registry.register(Registry.ATTRIBUTE, PECore.rl("step_height_addition"), attribute);
			}
			stepHeightAddition = attribute;
		}
		return stepHeightAddition;
	}
}
