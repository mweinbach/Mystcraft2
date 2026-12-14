package cofh.thermal.core.fluid;

import cofh.lib.fluid.FluidCoFH;
import cofh.lib.util.Utils;
import cofh.thermal.lib.common.ThermalItemGroups;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Vector3f;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FlowingFluidCoFH;
import cofh.lib.util.RegistryObject;
import javax.annotation.Nonnull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static cofh.lib.util.helpers.BlockHelper.lightValue;
import static cofh.thermal.core.ThermalCore.*;
import static cofh.thermal.lib.common.ThermalIDs.ID_FLUID_ENDER;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

public class EnderFluid extends FluidCoFH {

    private static final Material ENDER_FLUID = (new Material.Builder(MaterialColor.COLOR_CYAN)).noCollider().notSolidBlocking().nonSolid().destroyOnPush().replaceable().liquid().build();

    private static EnderFluid INSTANCE;

    public static EnderFluid instance() {

        if (INSTANCE == null) {
            INSTANCE = new EnderFluid();
        }
        return INSTANCE;
    }

    protected EnderFluid() {

        super(FLUIDS, ID_FLUID_ENDER);

        particleColor = new Vector3f(0.035F, 0.215F, 0.333F);

        block = BLOCKS.register(fluid(ID_FLUID_ENDER), () -> new FluidBlock(stillFluid, of(ENDER_FLUID).lightLevel(lightValue(3)).noCollission().strength(1200.0F).noLootTable()));
        bucket = ITEMS.register(bucket(ID_FLUID_ENDER), () -> new BucketItem(stillFluid.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).tab(ThermalItemGroups.THERMAL_ITEMS)));
    }

    @Override
    protected FlowingFluidCoFH.Properties fluidProperties() {

        return new FlowingFluidCoFH.Properties(type(), stillFluid, flowingFluid).block(block).bucket(bucket).levelDecreasePerBlock(2);
    }

    @Override
    protected Supplier<FluidAttributes> type() {

        return TYPE;
    }

    public static final Supplier<FluidAttributes> TYPE = FluidAttributes.lazy(() -> new FluidAttributes(FluidAttributes.Properties.create()
            .lightLevel(3)
            .density(4000)
            .viscosity(2500)
            .rarity(Rarity.UNCOMMON)
            .canDrown(true)
            .canSwim(false)
            .sound(FluidAttributes.SoundAction.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(FluidAttributes.SoundAction.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {

        @Override
        public void initializeClient(Consumer<IFluidRenderInfo> consumer) {

            consumer.accept(new IFluidRenderInfo() {

                private static final ResourceLocation
                        STILL = new ResourceLocation("thermal:block/fluids/ender_still"),
                        FLOW = new ResourceLocation("thermal:block/fluids/ender_flow");

                @Override
                public ResourceLocation getStillTexture() {

                    return STILL;
                }

                @Override
                public ResourceLocation getFlowingTexture() {

                    return FLOW;
                }

                @Nullable
                @Override
                public ResourceLocation getOverlayTexture() {

                    return WATER_OVERLAY;
                }

                @Override
                public ResourceLocation getRenderOverlayTexture(Minecraft mc) {

                    return UNDERWATER_LOCATION;
                }

                @Override
                public @Nonnull Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {

                    return instance().particleColor;
                }

                @Override
                public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {

                    nearDistance = -8F;
                    farDistance = 4F;

                    if (farDistance > renderDistance) {
                        farDistance = renderDistance;
                        shape = FogShape.CYLINDER;
                    }

                    RenderSystem.setShaderFogStart(nearDistance);
                    RenderSystem.setShaderFogEnd(farDistance);
                    RenderSystem.setShaderFogShape(shape);
                }

            });
        }
    });

    // region BLOCK CLASS
    public static class FluidBlock extends LiquidBlock {

        public FluidBlock(Supplier<? extends FlowingFluid> fluidSup, Properties properties) {

            super(fluidSup.get(), properties);
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

            if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
                return;
            }
            if (level.getGameTime() % 8 == 0) {
                BlockPos randPos = pos.offset(-8 + level.getRandom().nextInt(17), level.getRandom().nextInt(8), -8 + level.getRandom().nextInt(17));

                if (!level.getBlockState(randPos).getMaterial().isSolid()) {
                    if (entity instanceof LivingEntity) {
                        Utils.teleportEntityTo(entity, randPos);
                    } else {
                        entity.setPos(pos.getX(), pos.getY(), pos.getZ());
                        entity.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                    }
                }
            }

        }

    }
    // endregion
}
