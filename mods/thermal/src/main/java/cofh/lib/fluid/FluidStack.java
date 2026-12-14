package cofh.lib.fluid;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * An amount of one fluid with optional NBT. Amounts are in millibuckets, as in the rest of Thermal; the Fabric
 * Transfer API counts droplets, so convert with {@link #toDroplets(long)} and {@link #fromDroplets(long)} wherever a
 * stack crosses into a {@code Storage<FluidVariant>}.
 */
public final class FluidStack {

    /** Droplets per millibucket (81000 droplets per bucket). */
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    public static final int BUCKET_VOLUME = 1000;

    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid;
    private int amount;
    @Nullable
    private CompoundTag tag;
    private boolean isEmpty;

    public FluidStack(Fluid fluid, int amount) {

        this(fluid, amount, null);
    }

    public FluidStack(Fluid fluid, int amount, @Nullable CompoundTag tag) {

        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = amount;
        this.tag = tag == null ? null : tag.copy();
        updateEmpty();
    }

    public FluidStack(FluidStack stack, int amount) {

        this(stack.getFluid(), amount, stack.tag);
    }

    public FluidStack(FluidVariant variant, int amount) {

        this(variant.getFluid(), amount, variant.copyNbt());
    }

    // region CONVERSION
    public static long toDroplets(long mb) {

        return mb * DROPLETS_PER_MB;
    }

    public static int fromDroplets(long droplets) {

        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB);
    }

    public FluidVariant variant() {

        return isEmpty() ? FluidVariant.blank() : FluidVariant.of(fluid, tag);
    }
    // endregion

    // region NBT / NETWORK
    public static FluidStack loadFluidStackFromNBT(@Nullable CompoundTag nbt) {

        if (nbt == null || !nbt.contains("FluidName", 8)) {
            return EMPTY;
        }
        Fluid fluid = Registry.FLUID.get(new ResourceLocation(nbt.getString("FluidName")));
        if (fluid == Fluids.EMPTY) {
            return EMPTY;
        }
        FluidStack stack = new FluidStack(fluid, nbt.getInt("Amount"));
        if (nbt.contains("Tag", 10)) {
            stack.tag = nbt.getCompound("Tag");
        }
        return stack;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {

        nbt.putString("FluidName", Registry.FLUID.getKey(fluid).toString());
        nbt.putInt("Amount", amount);
        if (tag != null) {
            nbt.put("Tag", tag);
        }
        return nbt;
    }

    public void writeToPacket(FriendlyByteBuf buf) {

        if (isEmpty()) {
            buf.writeBoolean(false);
            return;
        }
        buf.writeBoolean(true);
        buf.writeVarInt(Registry.FLUID.getId(fluid));
        buf.writeVarInt(amount);
        buf.writeNbt(tag);
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {

        if (!buf.readBoolean()) {
            return EMPTY;
        }
        Fluid fluid = Registry.FLUID.byId(buf.readVarInt());
        int amount = buf.readVarInt();
        return new FluidStack(fluid, amount, buf.readNbt());
    }
    // endregion

    public Fluid getFluid() {

        return isEmpty ? Fluids.EMPTY : fluid;
    }

    public Fluid getRawFluid() {

        return fluid;
    }

    public boolean isEmpty() {

        return isEmpty;
    }

    private void updateEmpty() {

        isEmpty = fluid == Fluids.EMPTY || amount <= 0;
    }

    public int getAmount() {

        return isEmpty ? 0 : amount;
    }

    public void setAmount(int amount) {

        if (fluid == Fluids.EMPTY) {
            throw new IllegalStateException("Can't modify the empty stack.");
        }
        this.amount = amount;
        updateEmpty();
    }

    public void grow(int amount) {

        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {

        setAmount(this.amount - amount);
    }

    public boolean hasTag() {

        return tag != null;
    }

    @Nullable
    public CompoundTag getTag() {

        return tag;
    }

    public void setTag(@Nullable CompoundTag tag) {

        if (fluid == Fluids.EMPTY) {
            throw new IllegalStateException("Can't modify the empty stack.");
        }
        this.tag = tag;
    }

    public CompoundTag getOrCreateTag() {

        if (tag == null) {
            setTag(new CompoundTag());
        }
        return tag;
    }

    public CompoundTag getOrCreateChildTag(String childName) {

        CompoundTag root = getOrCreateTag();
        if (!root.contains(childName, 10)) {
            root.put(childName, new CompoundTag());
        }
        return root.getCompound(childName);
    }

    public Component getDisplayName() {

        return FluidVariantAttributes.getName(variant());
    }

    public String getTranslationKey() {

        return getFluid().defaultFluidState().createLegacyBlock().getBlock().getDescriptionId();
    }

    public FluidStack copy() {

        return new FluidStack(getFluid(), amount, tag);
    }

    public boolean isFluidEqual(@Nonnull FluidStack other) {

        return getFluid() == other.getFluid() && areFluidStackTagsEqual(this, other);
    }

    public boolean containsFluid(@Nonnull FluidStack other) {

        return isFluidEqual(other) && amount >= other.amount;
    }

    public boolean isFluidStackIdentical(FluidStack other) {

        return isFluidEqual(other) && amount == other.amount;
    }

    public static boolean areFluidStackTagsEqual(@Nonnull FluidStack stack1, @Nonnull FluidStack stack2) {

        return Objects.equals(stack1.tag, stack2.tag);
    }

    @Override
    public int hashCode() {

        int code = 1;
        code = 31 * code + getFluid().hashCode();
        if (tag != null) {
            code = 31 * code + tag.hashCode();
        }
        return code;
    }

    /** Equal fluid and tag; the amount is ignored, as in {@link #isFluidEqual(FluidStack)}. */
    @Override
    public boolean equals(Object o) {

        return o instanceof FluidStack other && isFluidEqual(other);
    }

    @Override
    public String toString() {

        return getAmount() + "mB " + Registry.FLUID.getKey(getFluid());
    }

}
