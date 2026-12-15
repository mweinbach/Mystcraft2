package cofh.thermal.innovation.init;

import cofh.lib.util.RegistryObject;
import cofh.thermal.innovation.entity.GrappleHook;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import static cofh.thermal.core.ThermalCore.ENTITIES;
import static cofh.thermal.innovation.init.TInoIDs.ID_FLUX_GRAPPLE;

public class TInoEntities {

    private TInoEntities() {

    }

    public static void register() {

    }

    // Port: upstream's commented-out registration, finished by the port (GrappleHook). Updated every tick so the cable
    // follows the hook smoothly.
    public static final RegistryObject<EntityType<GrappleHook>> GRAPPLE_HOOK = ENTITIES.register(ID_FLUX_GRAPPLE, () -> EntityType.Builder.<GrappleHook>of(GrappleHook::new, MobCategory.MISC).sized(0.25F, 0.25F).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(ID_FLUX_GRAPPLE));

}
