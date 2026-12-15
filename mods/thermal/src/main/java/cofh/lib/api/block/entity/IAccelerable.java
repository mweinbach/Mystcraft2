package cofh.lib.api.block.entity;

/**
 * CoFH Core 1.12's {@code IAccelerable}: a block entity that a neighbour (Thermal Expansion 1.12's Thermal Mediator)
 * can run for one extra process tick.
 */
public interface IAccelerable {

    /**
     * Runs one extra process tick.
     *
     * @return the energy (RF) that tick used or produced, 0 if the block did nothing.
     */
    int updateAccelerable();

}
