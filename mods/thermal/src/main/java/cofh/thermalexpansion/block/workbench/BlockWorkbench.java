package cofh.thermalexpansion.block.workbench;

import cofh.core.block.TileBlockCoFH;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code BlockWorkbench}: the Machinist's Workbench in four tiers plus Creative, one block
 * each (1.7.10 used metadata). Higher tiers are crafted from lower ones and keep their contents (1.7.10
 * {@code RecipeUpgrade}). See {@link TileWorkbench}.
 */
public class BlockWorkbench extends TileBlockCoFH {

    public enum Type {
        BASIC(18, 3, 5.0F, 15F, 1), HARDENED(27, 6, 15.0F, 90F, 2), REINFORCED(33, 9, 20.0F, 120F, 3), RESONANT(36, 12, 20.0F, 120F, 4), CREATIVE(36, 12, -1.0F, 3600000F, 4);

        public final int inventory;
        public final int schematics;
        public final float hardness;
        public final float resistance;
        /** The 1.7.10 screen ({@code Workbench1-4.png}). */
        public final int gui;

        Type(int inventory, int schematics, float hardness, float resistance, int gui) {

            this.inventory = inventory;
            this.schematics = schematics;
            this.hardness = hardness;
            this.resistance = resistance;
            this.gui = gui;
        }

        public String id() {

            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Type type;

    public BlockWorkbench(Properties properties, Type type, Supplier<BlockEntityType<?>> tileType) {

        super(properties, TileWorkbench.class, tileType);
        this.type = type;
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.workbench." + type.id() + ".name";
    }

}
