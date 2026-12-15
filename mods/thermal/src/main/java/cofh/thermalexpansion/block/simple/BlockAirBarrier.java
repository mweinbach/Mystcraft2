package cofh.thermalexpansion.block.simple;

import net.minecraft.world.level.block.AirBlock;

/**
 * Thermal Expansion 1.7.10's {@code BlockAirBarrier}: the invisible block a Sponge places around itself. It counts as
 * air (it can be built into and does not collide), but its material is {@code STRUCTURAL_AIR}, which vanilla fluids
 * never flow into (1.7.10 used a replaceable "barrier" material for the same purpose). It has no item and drops
 * nothing; the Sponge that placed it removes it when broken.
 */
public class BlockAirBarrier extends AirBlock {

    public BlockAirBarrier(Properties properties) {

        super(properties);
    }

}
