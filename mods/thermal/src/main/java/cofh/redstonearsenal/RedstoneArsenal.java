package cofh.redstonearsenal;

import cofh.core.config.ConfigManager;
import cofh.core.event.CoreClientEvents;
import cofh.lib.network.PacketHandler;
import cofh.lib.util.DeferredRegisterCoFH;
import cofh.redstonearsenal.config.RSAConfig;
import cofh.redstonearsenal.event.RSAClientEvents;
import cofh.redstonearsenal.event.RSAClientSetupEvents;
import cofh.redstonearsenal.event.RSAEvents;
import cofh.redstonearsenal.init.*;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.lib.util.constants.ModIds.ID_REDSTONE_ARSENAL;
import static cofh.redstonearsenal.init.RSAIDs.ID_FLUX_SWORD;

/**
 * Redstone Arsenal. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader; the flux
 * shielding capability became {@code IFluxShieldedItem}, implemented by the items themselves.
 */
public class RedstoneArsenal {

    public static final Logger LOG = LogManager.getLogger(ID_REDSTONE_ARSENAL);
    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_REDSTONE_ARSENAL);

    public static final PacketHandler PACKET_HANDLER = new PacketHandler(new ResourceLocation(ID_REDSTONE_ARSENAL, "flux_shielding"), LOG);
    public static final DeferredRegisterCoFH<Block> BLOCKS = DeferredRegisterCoFH.create(Registry.BLOCK_REGISTRY, ID_REDSTONE_ARSENAL);
    public static final DeferredRegisterCoFH<Item> ITEMS = DeferredRegisterCoFH.create(Registry.ITEM_REGISTRY, ID_REDSTONE_ARSENAL);
    public static final DeferredRegisterCoFH<EntityType<?>> ENTITIES = DeferredRegisterCoFH.create(Registry.ENTITY_TYPE_REGISTRY, ID_REDSTONE_ARSENAL);
    public static final DeferredRegisterCoFH<SoundEvent> SOUND_EVENTS = DeferredRegisterCoFH.create(Registry.SOUND_EVENT_REGISTRY, ID_REDSTONE_ARSENAL);

    // Port: Forge's index-less CreativeModeTab constructor; Fabric API grows the tab array.
    public static final CreativeModeTab RSA_GROUP = FabricItemGroupBuilder.build(new ResourceLocation(ID_REDSTONE_ARSENAL, ID_REDSTONE_ARSENAL), () -> new ItemStack(ITEMS.get(ID_FLUX_SWORD)));

    public RedstoneArsenal() {

        CONFIG_MANAGER.addServerConfig(new RSAConfig());

        RSABlocks.register();
        RSAItems.register();
        RSAEntities.register();
        RSAPackets.register();
        RSASounds.register();
    }

    // region INITIALIZATION
    public void commonSetup() {

        RSAItems.setup();
        RSAEvents.register();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        CoreClientEvents.addNamespace(ID_REDSTONE_ARSENAL);
        RSAClientSetupEvents.register();
        RSAClientEvents.register();
    }
    // endregion
}
