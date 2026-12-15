package cofh.thermalexpansion.block.sponge;

import cofh.lib.fluid.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ExtractionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Thermal Expansion 1.7.10's {@code ItemBlockSponge}: named "Dry"/"Soaked", holds the absorbed fluid in its
 * {@code Fluid} tag, and is a fluid container that can only be drained (1.7.10 {@code IFluidContainerItem} with
 * {@code fill} returning 0), exposed to the Fabric Transfer API by {@link Storage}.
 */
public class ItemBlockSponge extends BlockItem {

    public ItemBlockSponge(Block block, Properties properties) {

        super(block, properties);
    }

    @Nullable
    public static FluidStack getFluid(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TileSponge.TAG_FLUID)) {
            return null;
        }
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag.getCompound(TileSponge.TAG_FLUID));
        return fluid.isEmpty() ? null : fluid;
    }

    public static ItemStack withFluid(ItemStack stack, @Nullable FluidStack fluid) {

        if (fluid == null || fluid.isEmpty()) {
            if (stack.getTag() != null) {
                stack.getTag().remove(TileSponge.TAG_FLUID);
                if (stack.getTag().isEmpty()) {
                    stack.setTag(null);
                }
            }
        } else {
            stack.getOrCreateTag().put(TileSponge.TAG_FLUID, fluid.writeToNBT(new CompoundTag()));
        }
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {

        return Component.translatable(getFluid(stack) == null ? "info.cofh.dry" : "info.cofh.soaked").append(" ").append(Component.translatable(getDescriptionId()));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return getBlock() instanceof BlockSponge sponge && sponge.type == BlockSponge.Type.CREATIVE ? Rarity.EPIC : Rarity.COMMON;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {

        FluidStack fluid = getFluid(stack);
        if (fluid == null) {
            tooltip.add(Component.translatable("info.cofh.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(fluid.getDisplayName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("info.cofh.amount").append(": " + fluid.getAmount()).withStyle(ChatFormatting.GRAY));
    }

    /** The fluid in a soaked sponge item, which may be drained but never filled. */
    public static class Storage implements ExtractionOnlyStorage<FluidVariant>, SingleSlotStorage<FluidVariant> {

        private final ContainerItemContext context;

        public Storage(ContainerItemContext context) {

            this.context = context;
        }

        private FluidStack fluid() {

            FluidStack fluid = getFluid(context.getItemVariant().toStack());
            return fluid == null ? FluidStack.EMPTY : fluid;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {

            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            FluidStack fluid = fluid();
            if (fluid.isEmpty() || !resource.equals(fluid.variant())) {
                return 0;
            }
            int mb = (int) Math.min(fluid.getAmount(), maxAmount / FluidStack.DROPLETS_PER_MB);
            if (mb <= 0) {
                return 0;
            }
            ItemStack stack = context.getItemVariant().toStack();
            withFluid(stack, mb >= fluid.getAmount() ? null : new FluidStack(fluid, fluid.getAmount() - mb));
            if (context.exchange(ItemVariant.of(stack), 1, transaction) == 1) {
                return mb * FluidStack.DROPLETS_PER_MB;
            }
            return 0;
        }

        @Override
        public boolean isResourceBlank() {

            return fluid().isEmpty();
        }

        @Override
        public FluidVariant getResource() {

            FluidStack fluid = fluid();
            return fluid.isEmpty() ? FluidVariant.blank() : fluid.variant();
        }

        @Override
        public long getAmount() {

            return fluid().getAmount() * FluidStack.DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {

            return getAmount();
        }

    }

}
