package cofh.lib.fluid;

import cofh.lib.client.fluid.IFluidRenderInfo;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import ports.fluidphysics.FluidPhysics;
import ports.fluidphysics.FluidProperties;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The physical and display properties CoFH gives each of its fluids: light, density, temperature, viscosity, rarity,
 * sounds, entity physics (through the Fluid Physics library) and, on the client, its {@link IFluidRenderInfo}.
 * Bound to the still and flowing fluids once they are registered, and published to other mods through Fabric's
 * {@link FluidVariantAttributes}.
 */
public class FluidAttributes {

    public static final int BUCKET_VOLUME = FluidStack.BUCKET_VOLUME;

    public enum SoundAction {
        BUCKET_FILL,
        BUCKET_EMPTY
    }

    private static final Map<Fluid, FluidAttributes> BY_FLUID = new IdentityHashMap<>();
    private static final FluidAttributes DEFAULT = new FluidAttributes(Properties.create());

    private final int lightLevel;
    private final int density;
    private final int temperature;
    private final int viscosity;
    private final Rarity rarity;
    private final boolean canDrown;
    private final boolean canSwim;
    private final boolean canPushEntity;
    private final boolean canExtinguish;
    private final boolean supportsBoating;
    private final float fallDistanceModifier;
    private final double motionScale;
    private final boolean entityPhysics;
    private final Map<SoundAction, SoundEvent> sounds;
    private String descriptionId;

    private IFluidRenderInfo renderInfo;

    public FluidAttributes(Properties properties) {

        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.temperature = properties.temperature;
        this.viscosity = properties.viscosity;
        this.rarity = properties.rarity;
        this.canDrown = properties.canDrown;
        this.canSwim = properties.canSwim;
        this.canPushEntity = properties.canPushEntity;
        this.canExtinguish = properties.canExtinguish;
        this.supportsBoating = properties.supportsBoating;
        this.fallDistanceModifier = properties.fallDistanceModifier;
        this.motionScale = properties.motionScale;
        this.entityPhysics = properties.entityPhysics;
        this.sounds = new EnumMap<>(properties.sounds);
        this.descriptionId = properties.descriptionId;
    }

    /**
     * A memoizing supplier, so a fluid's attributes are created once on first use.
     */
    public static Supplier<FluidAttributes> lazy(Supplier<FluidAttributes> factory) {

        return new Supplier<>() {

            private FluidAttributes value;

            @Override
            public FluidAttributes get() {

                if (value == null) {
                    value = factory.get();
                }
                return value;
            }
        };
    }

    /**
     * The attributes bound to a fluid, or defaults for fluids CoFH does not own.
     */
    public static FluidAttributes of(Fluid fluid) {

        return BY_FLUID.getOrDefault(fluid, DEFAULT);
    }

    public static boolean isCoFH(Fluid fluid) {

        return BY_FLUID.containsKey(fluid);
    }

    /**
     * Binds these attributes to a still and flowing fluid pair. Call after both are registered.
     */
    public void bind(Fluid still, @Nullable Fluid flowing) {

        if (descriptionId == null) {
            ResourceLocation id = Registry.FLUID.getKey(still);
            descriptionId = "fluid_type." + id.getNamespace() + "." + id.getPath();
        }
        BY_FLUID.put(still, this);
        if (entityPhysics) {
            FluidPhysicsHolder.register(still, flowing, this);
        }
        FluidVariantAttributes.register(still, handler());
        if (flowing != null) {
            BY_FLUID.put(flowing, this);
            FluidVariantAttributes.register(flowing, handler());
        }
    }

    protected FluidVariantAttributeHandler handler() {

        return new FluidVariantAttributeHandler() {

            @Override
            public Component getName(FluidVariant variant) {

                return getDescription(new FluidStack(variant, FluidStack.BUCKET_VOLUME));
            }

            @Override
            public Optional<SoundEvent> getFillSound(FluidVariant variant) {

                return Optional.ofNullable(getSound(SoundAction.BUCKET_FILL));
            }

            @Override
            public Optional<SoundEvent> getEmptySound(FluidVariant variant) {

                return Optional.ofNullable(getSound(SoundAction.BUCKET_EMPTY));
            }

            @Override
            public int getLuminance(FluidVariant variant) {

                return getLightLevel(new FluidStack(variant, FluidStack.BUCKET_VOLUME));
            }

            @Override
            public int getTemperature(FluidVariant variant) {

                return FluidAttributes.this.getTemperature(new FluidStack(variant, FluidStack.BUCKET_VOLUME));
            }

            @Override
            public int getViscosity(FluidVariant variant, @Nullable Level world) {

                // Fabric's viscosity scale makes water 5; Forge-style values make water 1000.
                return Math.max(1, FluidAttributes.this.getViscosity(new FluidStack(variant, FluidStack.BUCKET_VOLUME)) * 5 / 1000);
            }

            @Override
            public boolean isLighterThanAir(FluidVariant variant) {

                return getDensity(new FluidStack(variant, FluidStack.BUCKET_VOLUME)) <= 0;
            }
        };
    }

    // region GETTERS
    public String getDescriptionId() {

        return descriptionId == null ? "fluid_type.unknown" : descriptionId;
    }

    public String getDescriptionId(FluidStack stack) {

        return getDescriptionId();
    }

    public Component getDescription() {

        return Component.translatable(getDescriptionId());
    }

    public Component getDescription(FluidStack stack) {

        return Component.translatable(getDescriptionId(stack));
    }

    public int getLightLevel() {

        return lightLevel;
    }

    public int getLightLevel(FluidStack stack) {

        return getLightLevel();
    }

    public int getDensity() {

        return density;
    }

    public int getDensity(FluidStack stack) {

        return getDensity();
    }

    public int getTemperature() {

        return temperature;
    }

    public int getTemperature(FluidStack stack) {

        return getTemperature();
    }

    public int getViscosity() {

        return viscosity;
    }

    public int getViscosity(FluidStack stack) {

        return getViscosity();
    }

    public Rarity getRarity() {

        return rarity;
    }

    public Rarity getRarity(FluidStack stack) {

        return getRarity();
    }

    public boolean canDrown() {

        return canDrown;
    }

    public boolean canSwim() {

        return canSwim;
    }

    public boolean supportsBoating() {

        return supportsBoating;
    }

    public float getFallDistanceModifier() {

        return fallDistanceModifier;
    }

    @Nullable
    public SoundEvent getSound(SoundAction action) {

        return sounds.get(action);
    }
    // endregion

    // region CLIENT

    /**
     * Client only: supplies this fluid's textures, tint and fog. Called once, from {@link #getRenderInfo()}.
     */
    public void initializeClient(Consumer<IFluidRenderInfo> consumer) {

    }

    /**
     * Client only.
     */
    public IFluidRenderInfo getRenderInfo() {

        if (renderInfo == null) {
            IFluidRenderInfo[] holder = new IFluidRenderInfo[1];
            initializeClient(info -> holder[0] = info);
            renderInfo = holder[0] != null ? holder[0] : IFluidRenderInfo.DEFAULT;
        }
        return renderInfo;
    }
    // endregion

    public static class Properties {

        private int lightLevel = 0;
        private int density = 1000;
        private int temperature = 300;
        private int viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;
        private boolean canDrown = true;
        private boolean canSwim = true;
        private boolean canPushEntity = true;
        private boolean canExtinguish = false;
        private boolean supportsBoating = false;
        private float fallDistanceModifier = 0.5F;
        private double motionScale = 0.014D;
        private boolean entityPhysics = true;
        private final Map<SoundAction, SoundEvent> sounds = new EnumMap<>(SoundAction.class);
        private String descriptionId;

        public static Properties create() {

            return new Properties();
        }

        public Properties descriptionId(String descriptionId) {

            this.descriptionId = descriptionId;
            return this;
        }

        public Properties lightLevel(int lightLevel) {

            this.lightLevel = lightLevel;
            return this;
        }

        public Properties density(int density) {

            this.density = density;
            return this;
        }

        public Properties temperature(int temperature) {

            this.temperature = temperature;
            return this;
        }

        public Properties viscosity(int viscosity) {

            this.viscosity = viscosity;
            return this;
        }

        public Properties rarity(Rarity rarity) {

            this.rarity = rarity;
            return this;
        }

        public Properties canDrown(boolean canDrown) {

            this.canDrown = canDrown;
            return this;
        }

        public Properties canSwim(boolean canSwim) {

            this.canSwim = canSwim;
            return this;
        }

        public Properties canPushEntity(boolean canPushEntity) {

            this.canPushEntity = canPushEntity;
            return this;
        }

        public Properties canExtinguish(boolean canExtinguish) {

            this.canExtinguish = canExtinguish;
            return this;
        }

        public Properties supportsBoating(boolean supportsBoating) {

            this.supportsBoating = supportsBoating;
            return this;
        }

        public Properties fallDistanceModifier(float fallDistanceModifier) {

            this.fallDistanceModifier = fallDistanceModifier;
            return this;
        }

        public Properties motionScale(double motionScale) {

            this.motionScale = motionScale;
            return this;
        }

        /**
         * Whether entities inside the fluid get fluid physics (travel, swimming, drowning, pushing...) through the
         * Fluid Physics library. Off for fluids entities are never "in", such as Thermal Foundation 1.12's
         * lighter-than-air Aerotheum, which applies its own effects to entities touching it.
         */
        public Properties entityPhysics(boolean entityPhysics) {

            this.entityPhysics = entityPhysics;
            return this;
        }

        public Properties sound(SoundAction action, SoundEvent sound) {

            sounds.put(action, sound);
            return this;
        }

    }

    /**
     * Keeps the Fluid Physics classes out of {@link FluidAttributes}' own constant pool.
     */
    private static final class FluidPhysicsHolder {

        static void register(Fluid still, @Nullable Fluid flowing, FluidAttributes attributes) {

            FluidProperties properties = FluidProperties.create()
                    .canSwim(attributes.canSwim)
                    .canDrown(attributes.canDrown)
                    .canPushEntity(attributes.canPushEntity)
                    .canExtinguish(attributes.canExtinguish)
                    .supportsBoating(attributes.supportsBoating)
                    .fallDistanceModifier(attributes.fallDistanceModifier)
                    .motionScale(attributes.motionScale)
                    .pathType(BlockPathTypes.WATER);
            if (flowing != null) {
                FluidPhysics.register(still, flowing, properties);
            } else {
                FluidPhysics.register(still, properties);
            }
        }

    }

}
