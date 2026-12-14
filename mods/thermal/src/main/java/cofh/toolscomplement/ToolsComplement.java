package cofh.toolscomplement;

import cofh.lib.util.DeferredRegisterCoFH;
import cofh.toolscomplement.init.TComItems;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.lib.util.constants.ModIds.ID_TOOLS_COMPLEMENT;
import static cofh.toolscomplement.init.TComFlags.*;

/**
 * Tools Complement. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 */
public class ToolsComplement {

    public static final Logger LOG = LogManager.getLogger(ID_TOOLS_COMPLEMENT);
    // public static final ConfigManager CONFIG_MANAGER = new ConfigManager();

    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_TOOLS_COMPLEMENT);

    // Port: Forge's index-less CreativeModeTab constructor; Fabric API grows the tab array.
    public static CreativeModeTab TCOM_GROUP = FabricItemGroupBuilder.build(new ResourceLocation(ID_TOOLS_COMPLEMENT, ID_TOOLS_COMPLEMENT), () -> new ItemStack(ITEMS.get("diamond_sickle")));

    public ToolsComplement() {

        //        CONFIG_MANAGER.register(modEventBus)
        //                .addServerConfig(new ArmorConfigGroup())
        //                .addServerConfig(new ToolConfigGroup());

        TComItems.register();

        // TODO: Temporary; waiting on new config system.
        setFlag(FLAG_IRON_TOOLS, true);
        setFlag(FLAG_GOLD_TOOLS, true);
        setFlag(FLAG_DIAMOND_TOOLS, true);
        setFlag(FLAG_NETHERITE_TOOLS, true);

        setFlag(FLAG_COPPER_TOOLS, true);
        setFlag(FLAG_TIN_TOOLS, true);
        setFlag(FLAG_LEAD_TOOLS, true);
        setFlag(FLAG_SILVER_TOOLS, true);
        setFlag(FLAG_NICKEL_TOOLS, true);
        setFlag(FLAG_BRONZE_TOOLS, true);
        setFlag(FLAG_ELECTRUM_TOOLS, true);
        setFlag(FLAG_INVAR_TOOLS, true);
        setFlag(FLAG_CONSTANTAN_TOOLS, true);

        setFlag(FLAG_COPPER_ARMOR, true);
        setFlag(FLAG_TIN_ARMOR, true);
        setFlag(FLAG_LEAD_ARMOR, true);
        setFlag(FLAG_SILVER_ARMOR, true);
        setFlag(FLAG_NICKEL_ARMOR, true);
        setFlag(FLAG_BRONZE_ARMOR, true);
        setFlag(FLAG_ELECTRUM_ARMOR, true);
        setFlag(FLAG_INVAR_ARMOR, true);
        setFlag(FLAG_CONSTANTAN_ARMOR, true);
    }

    // region INITIALIZATION
    public void commonSetup() {

        manager().setup();
    }
    // endregion
}
