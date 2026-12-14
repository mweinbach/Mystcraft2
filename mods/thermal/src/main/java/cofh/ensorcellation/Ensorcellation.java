package cofh.ensorcellation;

import cofh.core.config.ConfigManager;
import cofh.core.event.CoreClientEvents;
import cofh.ensorcellation.config.BaseEnchantmentConfig;
import cofh.ensorcellation.config.OverrideEnchantmentConfig;
import cofh.ensorcellation.event.*;
import cofh.ensorcellation.init.EnsorcEnchantments;
import cofh.lib.util.DeferredRegisterCoFH;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Registry;
import net.minecraft.world.item.enchantment.Enchantment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;

/**
 * Ensorcellation. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader.
 * <p>
 * Upstream also had an {@code OVERRIDES} register for the {@code minecraft} namespace that replaced vanilla
 * enchantments; on Fabric the vanilla enchantments delegate to the overrides instead
 * ({@link EnsorcEnchantments#registerOverrides()}).
 */
public class Ensorcellation {

    public static final Logger LOG = LogManager.getLogger(ID_ENSORCELLATION);
    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ID_ENSORCELLATION);

    public static final DeferredRegisterCoFH<Enchantment> ENCHANTMENTS = DeferredRegisterCoFH.create(Registry.ENCHANTMENT_REGISTRY, ID_ENSORCELLATION);

    public Ensorcellation() {

        CONFIG_MANAGER
                .addServerConfig(new BaseEnchantmentConfig())
                .addServerConfig(new OverrideEnchantmentConfig());

        EnsorcEnchantments.register();
    }

    // region INITIALIZATION

    /**
     * Called by {@code ThermalSuite} after {@code DeferredRegisterCoFH.registerAll()}, before the server config is
     * loaded (its refresh configures the registered enchantments and the overrides).
     */
    public void registerOverrides() {

        EnsorcEnchantments.registerOverrides();
    }

    public void commonSetup() {

        CommonEvents.register();
        SoulboundEvents.register();
    }

    @Environment (EnvType.CLIENT)
    public void clientSetup() {

        CoreClientEvents.addNamespace(ID_ENSORCELLATION);
    }
    // endregion
}
