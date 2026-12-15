package cofh.omgourd;

import cofh.lib.util.DeferredRegisterCoFH;
import cofh.omgourd.event.CommonEvents;
import cofh.omgourd.init.OMGBlocks;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.lib.util.constants.ModIds.ID_OMGOURD;

/**
 * Oh My Gourd. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 */
public class OMGourd {

    public static final Logger LOG = LogManager.getLogger(ID_OMGOURD);
    // public static final ConfigManager CONFIG_MANAGER = new ConfigManager();

    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, ID_OMGOURD);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_OMGOURD);

    // Port: Forge's index-less CreativeModeTab constructor; Fabric API grows the tab array.
    public static final CreativeModeTab OMG_GROUP = FabricItemGroupBuilder.build(new ResourceLocation(ID_OMGOURD, ID_OMGOURD), () -> new ItemStack(ITEMS.get("carved_pumpkin_1")));

    public OMGourd() {

        OMGBlocks.register();
        // Port: Forge's PlayerInteractEvent.RightClickBlock subscriber becomes a Fabric UseBlockCallback.
        CommonEvents.register();
    }

    // region INITIALIZATION
    public void commonSetup() {

        OMGBlocks.setup();
    }
    // endregion
}
