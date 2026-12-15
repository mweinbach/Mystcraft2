package cofh.thermalexpansion.item;

import cofh.core.item.ItemCoFH;
import cofh.core.util.helpers.FluidHelper;
import cofh.lib.api.item.IFluidContainerItem;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.entity.projectile.EntityFlorb;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static net.minecraft.ChatFormatting.GRAY;

/**
 * Thermal Expansion 1.12's {@code ItemFlorb}: a throwable ball of 1,000 mB of fluid that places the fluid's source block
 * where it lands. The (Standard) Florb holds fluids below 1,000 K and the Magmatic Florb hotter ones; they are filled in
 * the Fluid Encapsulator (1.12 Fluid Transposer), which has a fill recipe for every fluid with a block that is not
 * blacklisted. The fluid is kept as its id under the 1.12 key {@code Fluid}. The Florbs creative tab holds a Florb of
 * every such fluid.
 */
public class ItemFlorb extends ItemCoFH implements IFluidContainerItem {

    public static final String TAG_FLUID = "Fluid";
    /** 1.12 {@code CoreProps.MAGMATIC_TEMPERATURE}. */
    public static final int MAGMATIC_TEMPERATURE = 1000;

    public static List<String> blacklist = new ArrayList<>();

    protected final boolean magmatic;

    public ItemFlorb(Properties builder, boolean magmatic) {

        super(builder);
        this.magmatic = magmatic;
    }

    public boolean isMagmatic() {

        return magmatic;
    }

    @Override
    public String getDescriptionId() {

        return "item.thermalexpansion.florb." + (magmatic ? "magmatic" : "standard") + ".name";
    }

    // region HELPERS
    @Nullable
    public static Fluid getFluidType(ItemStack stack) {

        if (stack.getTag() == null || !stack.getTag().contains(TAG_FLUID)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(stack.getTag().getString(TAG_FLUID));
        if (id == null || !Registry.FLUID.containsKey(id)) {
            return null;
        }
        Fluid fluid = Registry.FLUID.get(id);
        return fluid == Fluids.EMPTY ? null : fluid;
    }

    public static ItemStack setTag(ItemStack container, Fluid fluid) {

        if (canBePlaced(fluid)) {
            CompoundTag tag = new CompoundTag();
            tag.putString(TAG_FLUID, Registry.FLUID.getKey(fluid).toString());
            container.setTag(tag);
        }
        return container;
    }

    /** 1.12 {@code Fluid#canBePlacedInWorld}: a source fluid with a block. */
    public static boolean canBePlaced(Fluid fluid) {

        return fluid != null && fluid != Fluids.EMPTY && fluid.isSource(fluid.defaultFluidState()) && !fluid.defaultFluidState().createLegacyBlock().isAir();
    }

    /** Fluids at or above 1,000 K need a Magmatic Florb. */
    public static boolean isHot(Fluid fluid) {

        return FluidVariantAttributes.getTemperature(FluidVariant.of(fluid)) >= MAGMATIC_TEMPERATURE;
    }

    public static boolean isGaseous(Fluid fluid) {

        return FluidHelper.density(new FluidStack(fluid, 1000)) < 0;
    }

    /** 1.12 {@code parseFlorbs}: every placeable fluid that is not blacklisted. */
    public static List<Fluid> florbFluids() {

        List<Fluid> fluids = new ArrayList<>();
        for (Fluid fluid : Registry.FLUID) {
            if (canBePlaced(fluid) && !blacklist.contains(Registry.FLUID.getKey(fluid).toString())) {
                fluids.add(fluid);
            }
        }
        return fluids;
    }
    // endregion

    @Override
    public Component getName(ItemStack stack) {

        Fluid fluid = getFluidType(stack);
        Component fluidName = fluid == null ? Component.translatable("info.cofh.empty") : StringHelper.getFluidName(new FluidStack(fluid, 1000));
        return Component.translatable(getDescriptionId(stack)).append(" (").append(fluidName).append(")");
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        Fluid fluid = getFluidType(stack);
        if (fluid == null) {
            tooltip.add(Component.translatable("info.thermalexpansion.florb." + (magmatic ? "b" : "a") + ".0").withStyle(GRAY));
            tooltip.add(Component.translatable("info.thermalexpansion.florb.c.0").withStyle(GRAY));
            tooltip.add(Component.translatable("info.thermalexpansion.florb.c.1").withStyle(GRAY));
        } else if (isGaseous(fluid)) {
            tooltip.add(Component.translatable("info.thermalexpansion.florb.d.0").withStyle(GRAY));
            tooltip.add(Component.translatable("info.thermalexpansion.florb.d.1").withStyle(GRAY));
        }
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (!allowedIn(group)) {
            return;
        }
        items.add(new ItemStack(this));
        for (Fluid fluid : florbFluids()) {
            if (isHot(fluid) == magmatic) {
                items.add(setTag(new ItemStack(this), fluid));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        Fluid fluid = getFluidType(stack);
        if (fluid == null) {
            return InteractionResultHolder.pass(stack);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1.0F, 1.0F / (world.random.nextFloat() * 0.4F + 0.8F));
        if (!world.isClientSide) {
            ItemStack thrown = stack.copy();
            thrown.setCount(1);
            EntityFlorb florb = new EntityFlorb(world, player, thrown);
            florb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
            world.addFreshEntity(florb);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    // region IFluidContainerItem (read only: the fluid model and tooltips; Florbs are filled by recipes)
    @Override
    public FluidStack getFluid(ItemStack container) {

        Fluid fluid = getFluidType(container);
        return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, 1000);
    }

    @Override
    public int getCapacity(ItemStack container) {

        return 1000;
    }

    @Override
    public boolean isFluidValid(ItemStack container, FluidStack resource) {

        return false;
    }

    @Override
    public int fill(ItemStack container, FluidStack resource, cofh.lib.transfer.IFluidHandler.FluidAction action) {

        return 0;
    }

    @Override
    public FluidStack drain(ItemStack container, int maxDrain, cofh.lib.transfer.IFluidHandler.FluidAction action) {

        return FluidStack.EMPTY;
    }
    // endregion

}
