/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.fluid;

/**
 * Names for the sounds a fluid type plays.
 */
public record SoundActions(String name) {

    public static final SoundActions BUCKET_FILL = new SoundActions("bucket_fill");
    public static final SoundActions BUCKET_EMPTY = new SoundActions("bucket_empty");
    public static final SoundActions FLUID_VAPORIZE = new SoundActions("fluid_vaporize");
}
