package cofh.thermalfoundation;

import cofh.lib.util.DeferredRegisterCoFH;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Registry;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Team CoFH's Thermal Foundation for Minecraft 1.12 (legacy content modern Thermal Foundation lacks: upgrade and
 * conversion kits, the elemental fluids and dusts, the metal equipment Tools Complement does not cover), ported to
 * 1.19.2 Fabric as a module of the Thermal Series jar under the 1.12 namespace {@code thermalfoundation}.
 * <p>
 * Each part registers itself through {@link #addPart}: the constructor of a part's registration class queues its
 * blocks and items in these registers, which {@link cofh.ThermalSuite} registers with everything else.
 */
public class ThermalFoundationLegacy {

    public static final String MOD_ID = "thermalfoundation";
    public static final Logger LOG = LogManager.getLogger(MOD_ID);

    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<Fluid> FLUIDS = DeferredRegisterCoFH.create(Registry.FLUID_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<BlockEntityType<?>> TILE_ENTITIES = DeferredRegisterCoFH.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, MOD_ID);

    /** A part of the module (kits, fluids, equipment...). */
    public interface Part {

        default void commonSetup() {

        }

        @Environment (EnvType.CLIENT)
        default void clientSetup() {

        }

    }

    private static final List<Part> PARTS = new ArrayList<>();

    public static void addPart(Part part) {

        PARTS.add(part);
    }

    public ThermalFoundationLegacy() {

        cofh.thermalfoundation.init.TFLegacyParts.register();
    }

    public void commonSetup() {

        PARTS.forEach(Part::commonSetup);
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        PARTS.forEach(Part::clientSetup);
    }

}
