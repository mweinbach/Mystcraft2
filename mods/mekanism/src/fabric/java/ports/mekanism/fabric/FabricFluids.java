/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.util.Collection;
import java.util.Optional;
import mekanism.common.fluid.MekanismFlowingFluid;
import mekanism.common.registration.impl.FluidDeferredRegister.MekanismFluidType;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import ports.fluidphysics.FluidPhysics;
import ports.fluidphysics.FluidProperties;

/**
 * Hands each of the port's fluids' {@link MekanismFluidType} to Fabric: the name, sounds, light level, temperature,
 * viscosity and buoyancy to {@link FluidVariantAttributes}, which other Fabric mods and Mekanism's own code read, and the
 * entity physics Forge applied from its fluid types (swimming, drowning, current pushing, the fall distance modifier,
 * extinguishing, boating and the path types) to the bundled Fluid Physics library. Vanilla Fabric gives those physics
 * only to water and lava.
 */
public final class FabricFluids {

    private FabricFluids() {
    }

    /**
     * Registers every {@link MekanismFlowingFluid} source the given mods put in the fluid registry, with its flowing
     * form. Runs after registration, once every fluid exists.
     */
    static void registerAll(Collection<String> modIds) {
        for (Fluid fluid : Registry.FLUID) {
            if (fluid instanceof MekanismFlowingFluid.Source source && modIds.contains(Registry.FLUID.getKey(fluid).getNamespace())) {
                register(source);
            }
        }
    }

    public static void register(MekanismFlowingFluid.Source source) {
        MekanismFluidType type = source.getMekanismFluidType();
        FluidPhysics.register(source, source.getFlowing(), properties(type));
        AttributeHandler attributes = new AttributeHandler(type);
        FluidVariantAttributes.register(source, attributes);
        FluidVariantAttributes.register(source.getFlowing(), attributes);
    }

    public static FluidProperties properties(MekanismFluidType type) {
        return FluidProperties.create()
              .motionScale(type.getMotionScale())
              .canPushEntity(type.canPushEntity())
              .canSwim(type.canSwim())
              .canDrown(type.canDrown())
              .fallDistanceModifier(type.getFallDistanceModifier())
              .supportsBoating(type.supportsBoating())
              .canExtinguish(type.canExtinguish())
              .pathType(type.getPathType())
              .adjacentPathType(type.getAdjacentPathType());
    }

    /**
     * Forge's viscosity is 1000 for water; Fabric's is {@link FluidConstants#WATER_VISCOSITY}.
     */
    static int fabricViscosity(int forgeViscosity) {
        return Math.max(1, forgeViscosity * FluidConstants.WATER_VISCOSITY / 1000);
    }

    private record AttributeHandler(MekanismFluidType type) implements FluidVariantAttributeHandler {

        @Override
        public Component getName(FluidVariant variant) {
            return type.getDescription();
        }

        @Override
        public Optional<SoundEvent> getFillSound(FluidVariant variant) {
            return Optional.ofNullable(type.getFillSound());
        }

        @Override
        public Optional<SoundEvent> getEmptySound(FluidVariant variant) {
            return Optional.ofNullable(type.getEmptySound());
        }

        @Override
        public int getLuminance(FluidVariant variant) {
            return type.getLightLevel();
        }

        @Override
        public int getTemperature(FluidVariant variant) {
            return type.getTemperature();
        }

        @Override
        public int getViscosity(FluidVariant variant, @Nullable Level world) {
            return fabricViscosity(type.getViscosity());
        }

        @Override
        public boolean isLighterThanAir(FluidVariant variant) {
            return type.isLighterThanAir();
        }
    }
}
