package cofh.thermalexpansion.block.storage;

import cofh.core.init.CoreEnchantments;
import cofh.core.item.BlockItemCoFH;
import cofh.lib.api.item.IFluidContainerItem;
import cofh.lib.api.upgrade.IUpgradeItem;
import cofh.lib.api.upgrade.IUpgradeableItem;
import cofh.lib.api.upgrade.UpgradeType;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FluidStorageCoFH;
import cofh.lib.transfer.IFluidHandler.FluidAction;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.Levels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.nbt.Tag.TAG_COMPOUND;

/**
 * Thermal Expansion 1.12's {@code ItemBlockTank}: one item for every level ("Portable Tank (Resonant)") that keeps the
 * tank's fluid, lock and settings when broken and is itself a fluid container (Fabric Transfer API item storage), as in
 * 1.12. A creative tank item is an endless source that cannot be filled; a locked tank keeps its fluid type when empty.
 */
public class ItemBlockTank extends BlockItemCoFH implements IFluidContainerItem, IUpgradeableItem {

    public static final String TAG_BLOCK = "BlockEntityTag";

    public ItemBlockTank(Block block, Properties properties) {

        super(block, properties);
        setEnchantability(10);
    }

    public ItemStack create(int level, boolean creative) {

        ItemStack stack = new ItemStack(this);
        setItemLevel(stack, level, creative);
        return stack;
    }

    public ItemStack create(int level, boolean creative, FluidStack fluid) {

        ItemStack stack = create(level, creative);
        if (!fluid.isEmpty()) {
            CompoundTag tag = getOrCreateTankTag(stack);
            FluidStorageCoFH tank = new FluidStorageCoFH(TileTank.CAPACITY_BASE).setCapacity(getCapacity(stack));
            tank.setFluidStack(new FluidStack(fluid, creative ? getCapacity(stack) : Math.min(fluid.getAmount(), getCapacity(stack))));
            tank.write(tag);
        }
        return stack;
    }

    @Override
    public boolean allowsCreative(ItemStack stack) {

        return TileTank.enableCreative;
    }

    @Override
    public boolean allowsGridUpgrade(ItemStack stack, ItemStack kit) {

        boolean creativeKit = kit.getItem() instanceof IUpgradeItem upgrade && upgrade.getUpgradeType(kit) == UpgradeType.CREATIVE;
        if (creativeKit && !TileTank.enableCreative) {
            return false;
        }
        return TileTank.enableUpgradeKitCrafting && (creativeKit || !TileTank.enableClassicRecipes);
    }

    @Override
    public ItemStack upgradeItem(ItemStack stack, ItemStack kit) {

        ItemStack result = IUpgradeableItem.super.upgradeItem(stack, kit);
        if (!result.isEmpty() && Levels.isCreative(result)) {
            // 1.12 TileTank#setLevel: a creative tank's fluid fills it.
            FluidStack fluid = getFluid(result);
            if (!fluid.isEmpty()) {
                CompoundTag tag = getOrCreateTankTag(result);
                FluidStorageCoFH tank = new FluidStorageCoFH(TileTank.CAPACITY_BASE).setCapacity(getCapacity(result));
                tank.setFluidStack(new FluidStack(fluid, getCapacity(result)));
                tank.write(tag);
            }
        }
        return result;
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (allowedIn(group)) {
            for (int level = 0; level <= Levels.MAX; level++) {
                items.add(create(level, false));
            }
            items.add(create(Levels.MAX, true));
        }
    }

    @Override
    public Component getName(ItemStack stack) {

        return Levels.name(Component.translatable("tile.thermalexpansion.storage.tank.name"), Levels.getLevel(stack), Levels.isCreative(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return Levels.rarity(stack);
    }

    public static boolean isLocked(ItemStack stack) {

        CompoundTag tag = stack.getTagElement(TAG_BLOCK);
        return tag != null && tag.getBoolean(TileTank.TAG_LOCK);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        // 1.12 ItemBlockTank#addInformation.
        tooltip.add(Component.translatable("info.thermalexpansion.storage.tank").withStyle(ChatFormatting.GREEN));
        FluidStack fluid = getFluid(stack);
        boolean creative = Levels.isCreative(stack);
        if (!fluid.isEmpty()) {
            tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(StringHelper.getFluidName(fluid)).withStyle(ChatFormatting.GRAY));
            tooltip.add(creative ? Component.translatable("info.cofh.infiniteSource").withStyle(ChatFormatting.GRAY)
                    : Component.translatable("info.cofh.level").append(": " + StringHelper.format(fluid.getAmount()) + " / " + StringHelper.format(getCapacity(stack)) + " mB").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(isLocked(stack) ? "info.cofh.locked" : "info.cofh.unlocked").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.translatable("info.cofh.fluid").append(": ").append(Component.translatable("info.cofh.empty")).withStyle(ChatFormatting.GRAY));
            tooltip.add(creative ? Component.translatable("info.cofh.infiniteSource").withStyle(ChatFormatting.GRAY)
                    : Component.translatable("info.cofh.level").append(": 0 / " + StringHelper.format(getCapacity(stack)) + " mB").withStyle(ChatFormatting.GRAY));
        }
    }

    // region IFluidContainerItem
    @Override
    public boolean exposesFluidHandler() {

        return true;
    }

    @Override
    public boolean isCreative(ItemStack container, cofh.lib.api.ContainerType type) {

        return Levels.isCreative(container);
    }

    @Override
    public CompoundTag getOrCreateTankTag(ItemStack container) {

        CompoundTag blockTag = container.getOrCreateTagElement(TAG_BLOCK);
        ListTag tanks = blockTag.getList("TankInv", TAG_COMPOUND);
        if (tanks.isEmpty()) {
            CompoundTag tag = new CompoundTag();
            tag.putByte("Tank", (byte) 0);
            new FluidStorageCoFH(TileTank.CAPACITY_BASE).write(tag);
            tanks.add(tag);
            blockTag.put("TankInv", tanks);
        }
        return tanks.getCompound(0);
    }

    @Override
    public FluidStack getFluid(ItemStack container) {

        CompoundTag tag = container.getTagElement(TAG_BLOCK);
        if (tag == null || tag.getList("TankInv", TAG_COMPOUND).isEmpty()) {
            return FluidStack.EMPTY;
        }
        return FluidStack.loadFluidStackFromNBT(getOrCreateTankTag(container));
    }

    @Override
    public int getCapacity(ItemStack container) {

        return TileTank.capacity(Levels.getLevel(container), EnchantmentHelper.getItemEnchantmentLevel(CoreEnchantments.HOLDING.get(), container));
    }

    /** The fluid a locked, empty tank still accepts. */
    @Nullable
    protected static Fluid lockedFluid(ItemStack container) {

        CompoundTag tag = container.getTagElement(TAG_BLOCK);
        if (tag == null || !tag.getBoolean(TileTank.TAG_LOCK) || !tag.contains(TileTank.TAG_LOCKED_FLUID)) {
            return null;
        }
        Fluid fluid = Registry.FLUID.get(new ResourceLocation(tag.getString(TileTank.TAG_LOCKED_FLUID)));
        return fluid == Fluids.EMPTY ? null : fluid;
    }

    @Override
    public boolean isFluidValid(ItemStack container, FluidStack resource) {

        Fluid locked = lockedFluid(container);
        return locked == null || resource.getFluid() == locked;
    }

    /** 1.12: a creative tank item cannot be filled. */
    @Override
    public int fill(ItemStack container, FluidStack resource, FluidAction action) {

        if (resource.isEmpty() || Levels.isCreative(container) || !isFluidValid(container, resource)) {
            return 0;
        }
        CompoundTag tag = getOrCreateTankTag(container);
        FluidStorageCoFH tank = new FluidStorageCoFH(TileTank.CAPACITY_BASE).setCapacity(getCapacity(container)).read(tag);
        int filled = tank.fill(resource, action);
        if (action.execute()) {
            tank.write(tag);
        }
        return filled;
    }

    @Override
    public FluidStack drain(ItemStack container, int maxDrain, FluidAction action) {

        CompoundTag tag = getOrCreateTankTag(container);
        FluidStorageCoFH tank = new FluidStorageCoFH(TileTank.CAPACITY_BASE).setCapacity(getCapacity(container)).read(tag);
        if (tank.isEmpty() || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        if (Levels.isCreative(container)) {
            return new FluidStack(tank.getFluidStack(), maxDrain);
        }
        Fluid fluid = tank.getFluidStack().getFluid();
        FluidStack drained = tank.drain(maxDrain, action);
        if (action.execute()) {
            tank.write(tag);
            if (tank.isEmpty() && isLocked(container) && !container.getOrCreateTagElement(TAG_BLOCK).contains(TileTank.TAG_LOCKED_FLUID)) {
                container.getOrCreateTagElement(TAG_BLOCK).putString(TileTank.TAG_LOCKED_FLUID, Registry.FLUID.getKey(fluid).toString());
            }
        }
        return drained;
    }
    // endregion

}
