package cofh.thermalexpansion.block.apparatus;

import cofh.core.util.control.IReconfigurableTile;
import cofh.core.util.control.ITransferControllableTile;
import cofh.core.util.control.ReconfigControlModule;
import cofh.core.util.control.TransferControlModule;
import cofh.core.util.helpers.AugmentDataHelper;
import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.api.block.entity.IAreaEffectTile;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.client.model.ModelData;
import cofh.lib.energy.EnergyStorageCoFH;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.util.Utils;
import cofh.core.util.helpers.InventoryHelper;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.util.ThermalEnergyHelper;
import cofh.thermal.lib.util.ThermalTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static cofh.core.util.helpers.AugmentableHelper.getAttributeMod;
import static cofh.core.util.helpers.AugmentableHelper.getAttributeModWithDefault;
import static cofh.lib.api.StorageGroup.INTERNAL;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;
import static cofh.lib.util.constants.NBTTags.*;
import static cofh.thermal.lib.common.ThermalAugmentRules.createAllowValidator;

/**
 * Thermal Expansion 1.12's {@code TileApparatusBase}: a powered, levelled block facing any of the six directions that
 * acts on the area in front of it every 16 ticks while redstone control allows, and pushes what it gathers out of its
 * Output sides (by default the back) into adjacent inventories. Anything an inventory does not take waits in the
 * {@code StuffedInv} buffer, which is retried, and the apparatus does nothing new until it is empty. Side types are
 * None and Output; the face is never configured. 1.12's charge slot is kept.
 * <p>
 * Finished by the port (1.12 left these empty or commented out):
 * <ul>
 *     <li>energy: 1.12 never set an energy configuration or a cost ({@code postAugmentInstall}: "calculate energy
 *     cost"). Here an operation that does something costs {@link #getEnergyPerOperation()} RF (16 ticks of a modern
 *     machine's base 20 RF/t), and the storage and transfer are a modern powered device's (50,000 RF, 200 RF/t);</li>
 *     <li>levels: 1.12's apparatus item had a level ({@code ItemBlockApparatus#setDefaultTag}) but nothing read it.
 *     Levels use the Machine profile (augment slots 0-4; storage and transfer scale with it) and speed the cycle:
 *     {@code 16 / scale} ticks (16, 11, 8, 6, 5);</li>
 *     <li>augments: 1.12's {@code APPARATUS_RADIUS}/{@code APPARATUS_DEPTH} augments are modern's Area augments
 *     ({@code Radius}, {@code Depth}), which add to the apparatus' base area instead of replacing it (1.12's
 *     {@code preAugmentInstall} reset the area to 0 on every augment update);</li>
 *     <li>the buffer is dropped when the block is broken (1.12 lost it).</li>
 * </ul>
 */
public abstract class TileApparatusBase extends AugmentableBlockEntity implements ITickableTile.IServerTickable, IReconfigurableTile, ITransferControllableTile, IAreaEffectTile {

    /** 1.12 {@code CoreProps.TIME_CONSTANT_HALF}. */
    public static final int TIME_CONSTANT_HALF = 16;
    public static final int NUM_AUGMENTS = 4;
    public static final String TAG_STUFFED = "StuffedInv";

    public static final BiPredicate<ItemStack, List<ItemStack>> AUG_VALIDATOR = createAllowValidator(TAG_AUGMENT_TYPE_RF, TAG_AUGMENT_TYPE_AREA_EFFECT);

    protected ReconfigControlModule reconfigControl = new ApparatusReconfigModule(this);
    protected TransferControlModule transferControl = new TransferControlModule(this) {

        @Override
        public boolean hasTransferIn() {

            return false;
        }
    };

    protected ItemStorageCoFH chargeSlot = new ItemStorageCoFH(1, ThermalEnergyHelper::hasEnergyHandlerCap);
    protected LinkedList<ItemStack> stuffedItems = new LinkedList<>();

    protected int baseRadius;
    protected int baseDepth;
    protected int radius;
    protected int depth;
    protected int cycle = TIME_CONSTANT_HALF;
    protected int process;
    protected AABB area;

    public TileApparatusBase(BlockEntityType<?> type, BlockPos pos, BlockState state, int baseRadius, int baseDepth) {

        super(type, pos, state);
        this.baseRadius = this.radius = baseRadius;
        this.baseDepth = this.depth = baseDepth;

        Direction facing = state.hasProperty(FACING_ALL) ? state.getValue(FACING_ALL) : Direction.NORTH;
        reconfigControl.setFacing(facing);
        // 1.12 setDefaultSides: the face None, the back Output.
        SideConfig[] sides = {SideConfig.SIDE_NONE, SideConfig.SIDE_NONE, SideConfig.SIDE_NONE, SideConfig.SIDE_NONE, SideConfig.SIDE_NONE, SideConfig.SIDE_NONE};
        sides[facing.getOpposite().ordinal()] = SideConfig.SIDE_OUTPUT;
        reconfigControl.initSideConfig(sides);
        transferControl.initControl(false, true);

        energyStorage = new EnergyStorageCoFH(BASE_ENERGY, getBaseProcessTick() * 10);
        inventory.addSlot(chargeSlot, INTERNAL);
        addAugmentSlots(NUM_AUGMENTS);
        initHandlers();
    }

    @Override
    public ThermalTiers.Profile tierProfile() {

        return ThermalTiers.MACHINE;
    }

    // region 1.12 BEHAVIOUR
    @Override
    public void tickServer() {

        boolean prevActive = isActive;
        boolean enabled = redstoneControl.getState();
        if (enabled && --process <= 0) {
            process = cycle;
            if (!isStuffingEmpty()) {
                outputBuffer();
            }
            if (isStuffingEmpty() && energyStorage.getEnergyStored() >= getEnergyPerOperation()) {
                if (activate()) {
                    energyStorage.modify(-getEnergyPerOperation());
                }
                if (!isStuffingEmpty()) {
                    outputBuffer();
                }
            }
        }
        // 1.12 drew the active face while redstone control allowed; here it also needs the energy for an operation.
        isActive = enabled && energyStorage.getEnergyStored() >= getEnergyPerOperation();
        updateActiveState(prevActive);
        chargeEnergy();
    }

    /** Acts on the area once; returns whether it did anything (which costs energy). */
    protected abstract boolean activate();

    public boolean isStuffingEmpty() {

        return stuffedItems.isEmpty();
    }

    public List<ItemStack> getStuffedItems() {

        return stuffedItems;
    }

    /** 1.12 {@code outputBuffer}: offers every buffered stack to the inventory on each Output side. */
    protected boolean outputBuffer() {

        if (!transferControl.getTransferOut() || level == null) {
            return isStuffingEmpty();
        }
        for (Direction side : Direction.values()) {
            if (stuffedItems.isEmpty()) {
                break;
            }
            if (reconfigControl.getSideConfig(side) != SideConfig.SIDE_OUTPUT) {
                continue;
            }
            IItemHandler handler = FabricTransfer.getItemHandler(level, worldPosition.relative(side), side.getOpposite());
            if (handler == null) {
                continue;
            }
            LinkedList<ItemStack> newStuffed = new LinkedList<>();
            for (ItemStack stack : stuffedItems) {
                if (!stack.isEmpty()) {
                    stack = InventoryHelper.insertStackIntoInventory(handler, stack, false);
                }
                if (!stack.isEmpty()) {
                    newStuffed.add(stack);
                }
            }
            stuffedItems = newStuffed;
        }
        setChanged();
        return isStuffingEmpty();
    }

    protected void stuff(ItemStack stack) {

        if (!stack.isEmpty()) {
            stuffedItems.add(stack);
        }
    }

    protected void chargeEnergy() {

        if (!chargeSlot.isEmpty()) {
            java.util.Optional.ofNullable(FabricTransfer.getEnergyStorage(chargeSlot.getItemStack()))
                    .ifPresent(c -> energyStorage.receiveEnergy(c.extractEnergy(Math.min(energyStorage.getMaxReceive(), energyStorage.getSpace()), false), false));
        }
    }

    public int getEnergyPerOperation() {

        return getBaseProcessTick() * TIME_CONSTANT_HALF;
    }

    /** Ticks between operations at the current level. */
    public int getCycle() {

        return cycle;
    }

    public int getRadius() {

        return radius;
    }

    public int getDepth() {

        return depth;
    }

    /**
     * 1.12 {@code TileCollector#collectItemsInArea}: {@code 2 * radius + 1} wide and high, {@code depth + 1} deep,
     * starting at the block in front of the face.
     */
    @Override
    public AABB getArea() {

        if (area == null) {
            Direction f = getFacing();
            BlockPos p = worldPosition;
            int r = radius;
            double minX = p.getX() - r, minY = p.getY() - r, minZ = p.getZ() - r;
            double maxX = p.getX() + 1 + r, maxY = p.getY() + 1 + r, maxZ = p.getZ() + 1 + r;
            switch (f) {
                case DOWN -> { minY = p.getY() - 1 - depth; maxY = p.getY(); }
                case UP -> { minY = p.getY() + 1; maxY = p.getY() + 2 + depth; }
                case NORTH -> { minZ = p.getZ() - 1 - depth; maxZ = p.getZ(); }
                case SOUTH -> { minZ = p.getZ() + 1; maxZ = p.getZ() + 2 + depth; }
                case WEST -> { minX = p.getX() - 1 - depth; maxX = p.getX(); }
                default -> { minX = p.getX() + 1; maxX = p.getX() + 2 + depth; }
            }
            area = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        }
        return area;
    }

    @Override
    public int getColor() {

        return isActive ? 0x1C9CA8 : 0x555555;
    }
    // endregion

    // region BLOCK
    @Override
    public void setLevel(Level level) {

        super.setLevel(level);
        updateHandlers();
    }

    @Override
    public void setBlockState(BlockState state) {

        super.setBlockState(state);
        updateFacing();
    }

    /** 1.12 {@code setFacing}: a new face is cleared and the side opposite it becomes an Output. */
    protected void updateFacing() {

        if (!getBlockState().hasProperty(FACING_ALL)) {
            return;
        }
        Direction prevFacing = getFacing();
        Direction curFacing = getBlockState().getValue(FACING_ALL);
        if (prevFacing != curFacing) {
            ((ApparatusReconfigModule) reconfigControl).setFacingRaw(curFacing);
            reconfigControl.getSideConfig()[curFacing.getOpposite().ordinal()] = SideConfig.SIDE_OUTPUT;
            area = null;
            if (level != null && !level.isClientSide) {
                onControlUpdate();
            }
        }
        updateHandlers();
    }

    @Override
    public void onPlacedBy(Level worldIn, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {

        // The item's stored sides were saved for another facing; the face itself is never configured.
        if (state.hasProperty(FACING_ALL)) {
            ((ApparatusReconfigModule) reconfigControl).setFacingRaw(state.getValue(FACING_ALL));
        }
        super.onPlacedBy(worldIn, pos, state, placer, stack);
    }

    @Override
    public void onReplaced(BlockState state, Level worldIn, BlockPos pos, BlockState newState) {

        super.onReplaced(state, worldIn, pos, newState);
        for (ItemStack stack : stuffedItems) {
            Utils.dropItemStackIntoWorldWithRandomness(stack, worldIn, pos);
        }
        stuffedItems.clear();
    }

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(ModelUtils.SIDES, reconfigControl.getRawSideConfig())
                .with(ModelUtils.FACING, getFacing())
                .with(ModelUtils.LEVEL, getBlockState().hasProperty(ACTIVE) && getBlockState().getValue(ACTIVE) ? 1 : 0)
                .build();
    }
    // endregion

    // region NETWORK
    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {

        super.onDataPacket(net, pkt);
        if (level != null) {
            ModelData.requestRefresh(this);
        }
    }

    @Override
    public FriendlyByteBuf getControlPacket(FriendlyByteBuf buffer) {

        super.getControlPacket(buffer);
        reconfigControl.writeToBuffer(buffer);
        transferControl.writeToBuffer(buffer);
        return buffer;
    }

    @Override
    public void handleControlPacket(FriendlyByteBuf buffer) {

        super.handleControlPacket(buffer);
        reconfigControl.readFromBuffer(buffer);
        transferControl.readFromBuffer(buffer);
        if (level != null) {
            ModelData.requestRefresh(this);
        }
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(radius);
        buffer.writeInt(depth);
        buffer.writeInt(cycle);
        buffer.writeInt(stuffedItems.size());
        return buffer;
    }

    protected int stuffedClient;

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        radius = buffer.readInt();
        depth = buffer.readInt();
        cycle = buffer.readInt();
        stuffedClient = buffer.readInt();
        area = null;
    }

    /** Stacks waiting in the buffer (server: the buffer; client: the last GUI update). */
    public int getStuffedCount() {

        return level != null && level.isClientSide ? stuffedClient : stuffedItems.size();
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeInt(radius);
        buffer.writeInt(depth);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        radius = buffer.readInt();
        depth = buffer.readInt();
        area = null;
        if (level != null) {
            ModelData.requestRefresh(this);
        }
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        if (getBlockState().hasProperty(FACING_ALL)) {
            reconfigControl.setFacing(getBlockState().getValue(FACING_ALL));
        }
        reconfigControl.read(nbt);
        transferControl.read(nbt);
        reconfigControl.getSideConfig()[getFacing().ordinal()] = SideConfig.SIDE_NONE;

        stuffedItems.clear();
        ListTag list = nbt.getList(TAG_STUFFED, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                stuffedItems.add(stack);
            }
        }
        process = nbt.getInt(TAG_PROCESS);
        updateHandlers();
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte(TAG_FACING, (byte) getFacing().get3DDataValue());
        reconfigControl.write(nbt);
        transferControl.write(nbt);

        ListTag list = new ListTag();
        for (ItemStack stack : stuffedItems) {
            if (!stack.isEmpty()) {
                list.add(stack.save(new CompoundTag()));
            }
        }
        nbt.put(TAG_STUFFED, list);
        nbt.putInt(TAG_PROCESS, process);
    }
    // endregion

    // region AUGMENTS
    @Override
    protected Predicate<ItemStack> augValidator() {

        return item -> AugmentDataHelper.hasAugmentData(item) && AUG_VALIDATOR.test(item, getAugmentsAsList());
    }

    @Override
    protected void resetAttributes() {

        super.resetAttributes();
        radius = baseRadius;
        depth = baseDepth;
    }

    @Override
    protected void setAttributesFromAugment(CompoundTag augmentData) {

        super.setAttributesFromAugment(augmentData);
        radius += getAttributeMod(augmentData, TAG_AUGMENT_RADIUS);
        depth += getAttributeMod(augmentData, TAG_AUGMENT_DEPTH);
    }

    @Override
    protected void finalizeAttributes(Map<Enchantment, Integer> enchantmentMap) {

        super.finalizeAttributes(enchantmentMap);
        float baseMod = getAttributeModWithDefault(augmentNBT, TAG_AUGMENT_BASE_MOD, 1.0F);
        cycle = Math.max(1, Math.round(TIME_CONSTANT_HALF / Math.max(1.0F, baseMod)));
        process = Math.min(process, cycle);
        area = null;
    }

    @Override
    protected boolean defaultReconfigState() {

        return true;
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    @Override
    protected boolean defaultXpStorageState() {

        return false;
    }
    // endregion

    // region MODULES
    @Override
    public ReconfigControlModule reconfigControl() {

        return reconfigControl;
    }

    @Override
    public TransferControlModule transferControl() {

        return transferControl;
    }
    // endregion

    // region IConveyableData
    @Override
    public void readConveyableData(Player player, CompoundTag tag) {

        reconfigControl.readSettings(tag);
        transferControl.readSettings(tag);
        reconfigControl.getSideConfig()[getFacing().ordinal()] = SideConfig.SIDE_NONE;
        super.readConveyableData(player, tag);
    }

    @Override
    public void writeConveyableData(Player player, CompoundTag tag) {

        reconfigControl.writeSettings(tag);
        transferControl.writeSettings(tag);
        super.writeConveyableData(player, tag);
    }
    // endregion

}
