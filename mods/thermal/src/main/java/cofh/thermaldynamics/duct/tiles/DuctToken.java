package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.DuctUnitStructural;
import cofh.thermaldynamics.duct.GridStructural;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportBase;
import cofh.thermaldynamics.duct.entity.GridTransport;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.fluid.GridFluid;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.duct.item.GridItem;
import cofh.thermaldynamics.duct.light.DuctUnitLight;
import cofh.thermaldynamics.duct.light.GridLight;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;

import javax.annotation.Nonnull;

public class DuctToken<T extends DuctUnit<T, G, C>, G extends MultiBlockGrid<T>, C> implements Comparable<DuctToken> {

    // Structure grid, for redstone signals relays
    public static final DuctToken<DuctUnitStructural, GridStructural, Void> STRUCTURAL = new DuctToken<>("Structural", 0);

    // Energy grid, for any energy transfer
    public static final DuctToken<DuctUnitEnergy, GridEnergy, DuctUnitEnergy.Cache> ENERGY = new DuctToken<>("Energy", 1);

    // Item grid
    public static final DuctToken<DuctUnitItem, GridItem, DuctUnitItem.Cache> ITEMS = new DuctToken<>("Items", 2);

    // Fluid grid
    public static final DuctToken<DuctUnitFluid, GridFluid, DuctUnitFluid.Cache> FLUID = new DuctToken<>("Fluid", 3);

    // Viaduct grid, for players travelling through Viaducts
    public static final DuctToken<DuctUnitTransportBase, GridTransport, DuctUnitTransportBase.TransportDestination> TRANSPORT = new DuctToken<>("Transport", 4);

    // Luxduct grid, for light ducts lit by a redstone signal
    public static final DuctToken<DuctUnitLight, GridLight, Void> LIGHT = new DuctToken<>("Light", 5);

    /**
     * Indexed by id. The ids are those of 1.12 ({@code STRUCTURAL, ENERGY, ITEMS, FLUID, TRANSPORT, LIGHT}); they
     * route GUI information packets.
     */
    public static final DuctToken[] TOKENS = new DuctToken[6];

    static {
        TOKENS[0] = STRUCTURAL;
        TOKENS[1] = ENERGY;
        TOKENS[2] = ITEMS;
        TOKENS[3] = FLUID;
        TOKENS[4] = TRANSPORT;
        TOKENS[5] = LIGHT;
    }

    public final String key;
    private final byte id;

    public DuctToken(String key, int id) {

        this.key = key;
        this.id = (byte) id;
    }

    public byte getId() {

        return id;
    }

    @Override
    public String toString() {

        return "[" + key + "=" + id + "]";
    }

    @Override
    public int compareTo(@Nonnull DuctToken o) {

        return Integer.compare(id, o.id);
    }

}
