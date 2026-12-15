package cofh.core.compat.trinkets;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

/**
 * Port of upstream's {@code cofh.core.compat.curios.CuriosProxy}: the worn accessory slots ("curios") the suite's
 * helpers search besides the armor slots and the inventory. On Fabric the accessory mod is Trinkets; without it every
 * method is a no-op, and no class referencing the Trinkets API is loaded.
 * <p>
 * {@link #getAllWorn(LivingEntity)} returns one vanilla {@link Container} over every Trinkets slot of the entity
 * ({@code getContainerSize/getItem/setItem} where upstream used Forge's {@code getSlots/getStackInSlot/setStackInSlot}).
 */
public class TrinketsProxy {

    public static final String ID_TRINKETS = "trinkets";

    /**
     * Items upstream tags for Curios slots ({@code data/curios/tags/items}). While worn in a Trinkets slot they tick as
     * they do in the inventory, which is what Curios does for every worn stack ({@code ItemStack#inventoryTick} with
     * slot -1). Their Trinkets slot tags live in {@code data/trinkets/tags/items}.
     */
    public static final List<String> WORN_ITEMS = List.of(
            ID_THERMAL + ":satchel",
            ID_THERMAL + ":potion_quiver",
            ID_THERMAL + ":flux_capacitor",
            ID_THERMAL + ":flux_magnet",
            ID_THERMAL + ":fluid_reservoir",
            ID_THERMAL + ":potion_infuser",
            // Port: Thermal Expansion 1.12's Flux Capacitor and Reservoir were Baubles (trinkets).
            "thermalexpansion:capacitor",
            "thermalexpansion:reservoir"
    );

    private static final Container EMPTY = new SimpleContainer(0);

    private static TrinketsProxy instance = new TrinketsProxy();

    /**
     * Called once from {@code CoFHCore#commonSetup}, after registration.
     */
    public static void register() {

        if (FabricLoader.getInstance().isModLoaded(ID_TRINKETS)) {
            instance = TrinketsIntegration.create();
        }
    }

    public static boolean isLoaded() {

        return instance != null && instance.getClass() != TrinketsProxy.class;
    }

    /**
     * Every worn accessory slot of the entity, as one container; empty without Trinkets.
     */
    public static Container getAllWorn(LivingEntity living) {

        return living == null ? EMPTY : instance.getAllWornItems(living);
    }

    protected TrinketsProxy() {

    }

    protected Container getAllWornItems(LivingEntity living) {

        return EMPTY;
    }

}
