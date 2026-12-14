package cofh.core.event;

import cofh.core.client.model.FluidContainerItemModel;
import cofh.core.client.particle.impl.*;
import cofh.lib.api.item.IColorableItem;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.item.Item;

import cofh.lib.client.model.GeometryLoaders;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

import static cofh.core.client.CoreKeys.MULTIMODE_DECREMENT;
import static cofh.core.client.CoreKeys.MULTIMODE_INCREMENT;
import static cofh.core.init.CoreParticles.*;
import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

@Environment (EnvType.CLIENT)
public class CoreClientSetupEvents {

    private static final List<Item> COLORABLE_ITEMS = new ArrayList<>();

    private CoreClientSetupEvents() {

    }

    public static void register() {

        KeyBindingHelper.registerKeyBinding(MULTIMODE_INCREMENT);
        KeyBindingHelper.registerKeyBinding(MULTIMODE_DECREMENT);

        for (Item colorable : COLORABLE_ITEMS) {
            ColorProviderRegistry.ITEM.register(((IColorableItem) colorable)::getColor, colorable);
        }
        GeometryLoaders.addNamespace(ID_COFH_CORE);
        GeometryLoaders.register(new ResourceLocation(ID_COFH_CORE, "fluid_container"), new FluidContainerItemModel.Loader());
        GeometryLoaders.register(new ResourceLocation(ID_COFH_CORE, "dynamic_fluid"), new FluidContainerItemModel.Loader());
        // Port: Forge's separate_transforms model loader (Redstone Arsenal's Flux Trident).
        GeometryLoaders.register(new ResourceLocation("forge", "separate_transforms"), new cofh.lib.client.model.SeparateTransformsModel.Loader());
        registerParticleFactories(ParticleFactoryRegistry.getInstance());
    }

    private static void registerParticleFactories(final ParticleFactoryRegistry event) {

        event.register(FROST.get(), FrostParticle::factory);
        event.register(PLASMA.get(), PlasmaBallParticle::factory);
        event.register(SPARK.get(), SparkParticle::factory);

        event.register(FIRE.get(), FireParticle::factory);
        event.register(BLAST.get(), BlastParticle::factory);
        event.register(MIST.get(), MistParticle::factory);

        event.register(SHOCKWAVE.get(), ShockwaveParticle::factory);
        event.register(BLAST_WAVE.get(), BlastWaveParticle::factory);
        event.register(WIND_VORTEX.get(), WindVortexParticle::factory);
        event.register(WIND_SPIRAL.get(), WindSpiralParticle::factory);

        event.register(BEAM.get(), BeamParticle::factory);
        event.register(STRAIGHT_ARC.get(), ArcParticle::factory);
        event.register(SHARD.get(), ShardParticle::factory);
        event.register(STREAM.get(), StreamParticle::factory);
    }

    // region HELPERS
    public static void addColorable(Item colorable) {

        if (colorable instanceof IColorableItem) {
            COLORABLE_ITEMS.add(colorable);
        }
    }
    // endregion
}
