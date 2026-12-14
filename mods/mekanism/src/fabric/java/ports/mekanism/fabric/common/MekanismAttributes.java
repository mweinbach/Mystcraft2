/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.common;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * The player attributes Forge adds and Mekanism's gear changes: swim speed, reach distance and step height. On Fabric the attributes are registered under the
 * {@code mekanism} namespace so they cannot clash with another port's copy of Forge's; the port's mixins apply them
 * to players.
 */
public final class MekanismAttributes {

    public static final Entry SWIM_SPEED = new Entry(new ResourceLocation("mekanism", "swim_speed"));
    public static final Entry REACH_DISTANCE = new Entry(new ResourceLocation("mekanism", "reach_distance"));
    public static final Entry STEP_HEIGHT_ADDITION = new Entry(new ResourceLocation("mekanism", "step_height_addition"));

    private static boolean registered;

    private MekanismAttributes() {
    }

    /** A registered attribute, looked up by id. */
    public record Entry(ResourceLocation getId) {

        public Attribute get() {
            registerAttributes();
            Attribute attribute = Registry.ATTRIBUTE.get(getId);
            if (attribute == null) {
                throw new IllegalStateException("Attribute " + getId + " is not registered");
            }
            return attribute;
        }
    }

    /**
     * Registers the attributes. Called once by the Fabric entrypoint before any Mekanism registry event.
     */
    public static synchronized void registerAttributes() {
        if (registered) {
            return;
        }
        registered = true;
        register(SWIM_SPEED, new RangedAttribute("forge.swimSpeed", 1.0D, 0.0D, 1024.0D).setSyncable(true));
        register(REACH_DISTANCE, new RangedAttribute("generic.reachDistance", 4.5D, 0.0D, 1024.0D).setSyncable(true));
        register(STEP_HEIGHT_ADDITION, new RangedAttribute("forge.stepHeight", 0.0D, -512.0D, 512.0D).setSyncable(true));
    }

    private static void register(Entry object, Attribute attribute) {
        // Living attributes are built while this registry is already frozen. Open it for these Forge attributes only.
        if (Registry.ATTRIBUTE instanceof MappedRegistry<Attribute> mapped) {
            boolean frozen = mapped.frozen;
            mapped.frozen = false;
            try {
                Registry.register(Registry.ATTRIBUTE, object.getId(), attribute);
            } finally {
                mapped.frozen = frozen;
            }
        } else {
            Registry.register(Registry.ATTRIBUTE, object.getId(), attribute);
        }
    }
}
