package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.TileGridHooks;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Consumer;

/**
 * Registers the Viaduct vehicle (1.12's {@code EntityRegistry.registerModEntity("thermaldynamics:transport")}) and
 * lets travellers pass through duct collision boxes. The client side of 1.12's {@code TransportHandler} (view control
 * and passenger rendering) is {@code cofh.thermaldynamics.render.RenderTransportHandler}.
 */
public final class TransportHandler {

    public static final ResourceLocation ID_TRANSPORT = new ResourceLocation(ThermalDynamics.MOD_ID, "transport");

    public static EntityType<EntityTransport> TRANSPORT;

    /** Run on the client when a vehicle first ticks with a rider: starts the woosh sound. */
    public static Consumer<EntityTransport> clientStart = transport -> {
    };

    private TransportHandler() {

    }

    public static void register() {

        if (TRANSPORT != null) {
            return;
        }
        // 1.12: tracking range CoreProps.ENTITY_TRACKING_DISTANCE (64), update frequency 1, velocity updates.
        TRANSPORT = Registry.register(Registry.ENTITY_TYPE, ID_TRANSPORT, FabricEntityTypeBuilder.<EntityTransport>create(MobCategory.MISC, EntityTransport::new)
                .dimensions(EntityDimensions.fixed(0.25F, 0.25F))
                .trackRangeBlocks(64)
                .trackedUpdateRate(1)
                .forceTrackedVelocityUpdates(true)
                .fireImmune()
                .disableSummon()
                .build());

        TileGridHooks.passesThroughDucts = TileGridHooks.passesThroughDucts.or(TransportHandler::isTravelling);
    }

    /** The vehicle itself and anything riding it ignore duct collision boxes (1.12 skipped the vehicle). */
    public static boolean isTravelling(net.minecraft.world.entity.Entity entity) {

        return entity instanceof EntityTransport || entity.getVehicle() instanceof EntityTransport;
    }

}
