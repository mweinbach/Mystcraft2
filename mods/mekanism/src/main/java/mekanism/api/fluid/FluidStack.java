/*
 * Mekanism 1.19.2 port - Mekanism's own fluid API on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.api.fluid;


import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ports.mekanism.lib.fluids.FluidUtil;

/**
 * Mekanism's mutable fluid stack: a fluid, an amount in millibuckets and an optional tag. Mekanism's tanks, recipes and
 * networks change stacks in place, so they keep this type; the Fabric Transfer API sees it as a {@link FluidVariant}
 * and an amount in droplets ({@link #DROPLETS_PER_MB} per millibucket). The NBT ({@code FluidName}, {@code Amount},
 * {@code Tag}) and packet layouts are unchanged, so existing worlds and saved items load as before.
 */
public class FluidStack {

    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    /**
     * Droplets in one millibucket: the Fabric Transfer API counts {@link FluidConstants#BUCKET} droplets per bucket.
     */
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    /**
     * Millibuckets in a bucket.
     */
    public static final int BUCKET_VOLUME = 1000;

    private static final String EMPTY_KEY = "block.minecraft.air";

    public static final Codec<FluidStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
          ResourceLocation.CODEC.fieldOf("FluidName").forGetter(stack -> Registry.FLUID.getKey(stack.getFluid())),
          Codec.INT.fieldOf("Amount").forGetter(FluidStack::getAmount),
          CompoundTag.CODEC.optionalFieldOf("Tag").forGetter(stack -> Optional.ofNullable(stack.getTag()))
    ).apply(instance, (name, amount, tag) -> {
        FluidStack stack = new FluidStack(Registry.FLUID.get(name), amount);
        tag.ifPresent(stack::setTag);
        return stack;
    }));

    private final Fluid fluid;
    private int amount;
    @Nullable
    private CompoundTag tag;
    private boolean isEmpty;

    public FluidStack(Fluid fluid, int amount) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = amount;
        updateEmpty();
    }

    public FluidStack(Fluid fluid, int amount, @Nullable CompoundTag nbt) {
        this(fluid, amount);
        if (nbt != null) {
            tag = nbt.copy();
        }
    }

    public FluidStack(FluidStack stack, int amount) {
        this(stack.getFluid(), amount, stack.tag);
    }

    /**
     * A stack of a Transfer API variant. Droplets that do not make a whole millibucket are dropped; amounts past
     * {@link Integer#MAX_VALUE} millibuckets are capped.
     */
    public static FluidStack of(FluidVariant variant, long droplets) {
        if (variant.isBlank() || droplets < DROPLETS_PER_MB) {
            return EMPTY;
        }
        return new FluidStack(variant.getFluid(), (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB), variant.getNbt());
    }

    /**
     * This stack's fluid and tag as a Transfer API variant; blank when the stack is empty.
     */
    public FluidVariant toVariant() {
        return isEmpty() ? FluidVariant.blank() : FluidVariant.of(getFluid(), tag);
    }

    /**
     * This stack's amount in Transfer API droplets.
     */
    public long getDropletAmount() {
        return getAmount() * DROPLETS_PER_MB;
    }

    public static FluidStack loadFluidStackFromNBT(@Nullable CompoundTag nbt) {
        if (nbt == null || !nbt.contains("FluidName", 8)) {
            return EMPTY;
        }
        ResourceLocation name = ResourceLocation.tryParse(nbt.getString("FluidName"));
        if (name == null || !Registry.FLUID.containsKey(name)) {
            return EMPTY;
        }
        FluidStack stack = new FluidStack(Registry.FLUID.get(name), nbt.getInt("Amount"));
        if (nbt.contains("Tag", 10)) {
            stack.tag = nbt.getCompound("Tag");
        }
        return stack;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt.putString("FluidName", Registry.FLUID.getKey(getFluid()).toString());
        nbt.putInt("Amount", amount);
        if (tag != null) {
            nbt.put("Tag", tag);
        }
        return nbt;
    }

    public void writeToPacket(FriendlyByteBuf buf) {
        if (isEmpty()) {
            buf.writeBoolean(false);
        } else {
            buf.writeBoolean(true);
            buf.writeId(Registry.FLUID, getFluid());
            buf.writeVarInt(getAmount());
            buf.writeNbt(tag);
        }
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return EMPTY;
        }
        Fluid fluid = buf.readById(Registry.FLUID);
        int amount = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        if (fluid == null || fluid == Fluids.EMPTY) {
            return EMPTY;
        }
        return new FluidStack(fluid, amount, tag);
    }

    @NotNull
    public final Fluid getFluid() {
        return isEmpty ? Fluids.EMPTY : fluid;
    }

    @NotNull
    public final Fluid getRawFluid() {
        return fluid;
    }

    public boolean isEmpty() {
        return isEmpty;
    }

    protected void updateEmpty() {
        isEmpty = getRawFluid() == Fluids.EMPTY || amount <= 0;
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

    @Nullable
    public CompoundTag getChildTag(String childName) {
        return tag == null ? null : tag.getCompound(childName);
    }

    public CompoundTag getOrCreateChildTag(String childName) {
        getOrCreateTag();
        CompoundTag child = tag.getCompound(childName);
        if (!tag.contains(childName, 10)) {
            tag.put(childName, child);
        }
        return child;
    }

    public void removeChildTag(String childName) {
        if (tag != null) {
            tag.remove(childName);
        }
    }

    /**
     * The name Fabric's {@link FluidVariantAttributes} give this fluid and tag; Mekanism registers its own fluids' names
     * there.
     */
    public Component getDisplayName() {
        return isEmpty() ? Component.translatable(EMPTY_KEY) : FluidVariantAttributes.getName(toVariant());
    }

    /**
     * The translation key of {@link #getDisplayName()}, or of the fluid's block when the name is not a translation.
     */
    public String getTranslationKey() {
        if (isEmpty()) {
            return EMPTY_KEY;
        } else if (getDisplayName().getContents() instanceof TranslatableContents translatable) {
            return translatable.getKey();
        }
        return getFluid().defaultFluidState().createLegacyBlock().getBlock().getDescriptionId();
    }

    public FluidStack copy() {
        return new FluidStack(getFluid(), amount, tag);
    }

    public boolean isFluidEqual(@NotNull FluidStack other) {
        return getFluid() == other.getFluid() && isFluidStackTagEqual(other);
    }

    private boolean isFluidStackTagEqual(FluidStack other) {
        return tag == null ? other.tag == null : other.tag != null && tag.equals(other.tag);
    }

    public static boolean areFluidStackTagsEqual(@NotNull FluidStack stack1, @NotNull FluidStack stack2) {
        return stack1.isFluidStackTagEqual(stack2);
    }

    public boolean containsFluid(@NotNull FluidStack other) {
        return isFluidEqual(other) && amount >= other.amount;
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return isFluidEqual(other) && amount == other.amount;
    }

    public boolean isFluidEqual(@NotNull ItemStack other) {
        return FluidUtil.getFluidContained(other).map(this::isFluidEqual).orElse(false);
    }

    @Override
    public final int hashCode() {
        int code = 1;
        code = 31 * code + getFluid().hashCode();
        if (tag != null) {
            code = 31 * code + tag.hashCode();
        }
        return code;
    }

    /**
     * Same fluid and tag; the amount is ignored, as on Forge.
     */
    @Override
    public final boolean equals(Object o) {
        return o instanceof FluidStack other && isFluidEqual(other);
    }

    @Override
    public String toString() {
        return getAmount() + " " + Objects.toString(Registry.FLUID.getKey(getFluid()));
    }
}
