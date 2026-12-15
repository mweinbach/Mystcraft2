package cofh.thermalexpansion;

import cofh.lib.network.PacketHandler;
import cofh.lib.util.DeferredRegisterCoFH;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Team CoFH's Thermal Expansion for Minecraft 1.12 (and, where 1.12 dropped them, its 1.7.10 blocks), ported to
 * 1.19.2 Fabric as a module of the Thermal Series jar under the 1.12 namespace {@code thermalexpansion}. Only content
 * modern Thermal lacks is ported (tiered storage blocks, Tesseracts, legacy devices and items); see PARITY.md.
 * <p>
 * Each part (cells, tanks, Tesseract...) has a registration class that queues its content in these registers from
 * {@code TELegacyParts#register} and adds a {@link Part} for its setup.
 */
public class ThermalExpansionLegacy {

    public static final String MOD_ID = "thermalexpansion";
    public static final Logger LOG = LogManager.getLogger(MOD_ID);
    public static final PacketHandler PACKET_HANDLER = new PacketHandler(new ResourceLocation(MOD_ID, "general"), LOG);

    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<BlockEntityType<?>> TILE_ENTITIES = DeferredRegisterCoFH.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<MenuType<?>> CONTAINERS = DeferredRegisterCoFH.create(Registry.MENU_REGISTRY, MOD_ID);
    public static final DeferredRegisterCoFH<EntityType<?>> ENTITIES = DeferredRegisterCoFH.create(Registry.ENTITY_TYPE_REGISTRY, MOD_ID);

    /** A part of the module. */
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

    public ThermalExpansionLegacy() {

        cofh.thermalexpansion.init.TELegacyParts.register();
        cofh.thermalexpansion.init.TEConfig.load();
    }

    public void commonSetup() {

        PARTS.forEach(Part::commonSetup);
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        PARTS.forEach(Part::clientSetup);
    }

}
