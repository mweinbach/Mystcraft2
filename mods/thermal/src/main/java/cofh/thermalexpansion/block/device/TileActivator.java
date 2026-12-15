package cofh.thermalexpansion.block.device;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.energy.EnergyStorageCoFH;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.gui.container.device.ContainerDevice1710;
import cofh.thermalexpansion.init.TE1710Devices;
import cofh.thermalexpansion.util.FakePlayer1710;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

import static cofh.lib.api.StorageGroup.ACCESSIBLE;
import static cofh.lib.api.StorageGroup.INTERNAL;
import static cofh.lib.api.control.IReconfigurable.SideConfig.*;

/**
 * Thermal Expansion 1.7.10's {@code TileActivator} (Autonomous Activator): a fake player ("[CoFH]") that uses the
 * items in its nine slots on whatever is in front of it, every 16 ticks while its redstone control allows (and once
 * on a redstone pulse when the space in front is empty). Right click (the default) uses the item on the block in
 * front (placing blocks, using tools, opening nothing: menus go nowhere), else on an entity there, else in the air
 * (eating, throwing, drawing a bow, which it keeps using between activations); left click mines the block in front
 * over time as a player would, or attacks an entity there. Settings: left/right click, sneaking, slot order (round
 * robin, random, first slot) and aim (45 degrees down, level, 45 degrees up). Each action costs 20 RF (24,000 RF
 * buffer, 60 RF/t; the tenth slot charges it from an energy item). Items the fake player ends up holding go back into
 * the slots. Everything goes through Fabric's player interaction and block-break events, so claim and protection
 * mods treat it as a player.
 */
public class TileActivator extends TileDevice1710Base {

    public static int ACTIVATION_ENERGY = 20;
    public static int BASE_POWER = 20;
    public static final int SLOTS = 9;
    public static final int TIME_CONSTANT_HALF = 16;

    public boolean leftClick = false;
    public byte tickSlot = 0;
    public boolean actsSneaking = false;
    public byte angle = 1;

    protected final ItemStorageCoFH[] slots = new ItemStorageCoFH[SLOTS];
    protected final ItemStorageCoFH chargeSlot = new ItemStorageCoFH(1, cofh.thermal.lib.util.ThermalEnergyHelper::hasEnergyHandlerCap);
    protected int slotTracker;
    protected boolean wasPowered;
    /** Left click mining progress (1.7.10 durabilityRemainingOnBlock): -1 when not mining. */
    protected float mining = -1;
    protected BlockPos miningPos;
    protected int usingSlot = -1;

    public TileActivator(BlockPos pos, BlockState state) {

        super(TE1710Devices.ACTIVATOR_TILE.get(), pos, state);
        energyStorage = new EnergyStorageCoFH(BASE_POWER * 1200, BASE_POWER * 3, 0);
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = new ItemStorageCoFH();
            inventory.addSlot(slots[i], ACCESSIBLE);
        }
        inventory.addSlot(chargeSlot, INTERNAL);
        initHandlers();
        updateAugmentState();
        updateHandlers();
    }

    @Override
    protected List<SideConfig> allowedSides() {

        return List.of(SIDE_NONE, SIDE_INPUT, SIDE_OUTPUT, SIDE_BOTH);
    }

    @Override
    protected SideConfig defaultSide() {

        return SIDE_INPUT;
    }

    @Override
    protected SideConfig backSide() {

        return SIDE_OUTPUT;
    }

    public ItemStorageCoFH getSlotStorage(int i) {

        return slots[i];
    }

    @Override
    protected boolean keepEnergy() {

        return true;
    }

    // region ACTIVATION
    @Override
    public void tickServer() {

        boolean powered = redstoneControl.getState();
        if (energyStorage.getEnergyStored() >= ACTIVATION_ENERGY) {
            updateActive(true);
            boolean work = false;
            if (level.getGameTime() % TIME_CONSTANT_HALF == 0 && powered) {
                work = doDeploy();
            } else if (leftClick && mining >= 0) {
                work = continueMining();
            } else if (!leftClick && usingSlot >= 0) {
                work = continueUsing();
            }
            if (work) {
                energyStorage.modify(-ACTIVATION_ENERGY);
            }
        } else {
            updateActive(false);
        }
        // 1.7.10 onRedstoneUpdate: a pulse deploys at once into empty space.
        if (redstoneControl.getPower() > 0 && !wasPowered && redstoneControl.isControllable() && powered && level.isEmptyBlock(front())
                && energyStorage.getEnergyStored() >= ACTIVATION_ENERGY && level.getGameTime() % TIME_CONSTANT_HALF != 0 && doDeploy()) {
            energyStorage.modify(-ACTIVATION_ENERGY);
        }
        wasPowered = redstoneControl.getPower() > 0;
        if (!powered && usingSlot >= 0 && fakePlayer != null) {
            fakePlayer.stopUsingItem();
            usingSlot = -1;
        }
        chargeEnergy();
    }

    protected void chargeEnergy() {

        ItemStack stack = chargeSlot.getItemStack();
        if (stack.isEmpty() || energyStorage.getSpace() <= 0) {
            return;
        }
        cofh.lib.transfer.IEnergyStorage handler = cofh.lib.transfer.FabricTransfer.getEnergyStorage(stack);
        if (handler != null) {
            energyStorage.receiveEnergy(handler.extractEnergy(Math.min(energyStorage.getSpace(), energyStorage.getMaxReceive()), false), false);
        }
    }

    public BlockPos front() {

        return worldPosition.relative(getFacing());
    }

    /** 1.7.10 {@code doDeploy}. */
    public boolean doDeploy() {

        FakePlayer1710 player = fakePlayer();
        if (player == null) {
            return false;
        }
        int slot = nextSlot();
        updateFakePlayer(player, slot);
        boolean worked = leftClick ? simLeftClick(player, slot) : simRightClick(player, slot);
        checkItemsUpdated(player);
        return worked;
    }

    /** 1.7.10 {@code getNextStackIndex}: round robin, random, or always the first slot. */
    protected int nextSlot() {

        if (mining >= 0 || usingSlot >= 0) {
            return slotTracker;
        }
        if (tickSlot == 0) {
            return incrementTracker();
        } else if (tickSlot == 1) {
            int[] filled = new int[SLOTS];
            int n = 0;
            for (int k = 0; k < SLOTS; k++) {
                if (!slots[k].isEmpty()) {
                    filled[n++] = k;
                }
            }
            if (n == 0) {
                return incrementTracker();
            }
            int v = MathHelper.RANDOM.nextInt(n + 1);
            return v == n ? incrementTracker() : (slotTracker = filled[v]);
        }
        return slotTracker = 0;
    }

    protected int incrementTracker() {

        slotTracker = (slotTracker + 1) % SLOTS;
        for (int k = 0; k < SLOTS; k++) {
            int i = (slotTracker + k) % SLOTS;
            if (!slots[i].isEmpty()) {
                return slotTracker = i;
            }
        }
        return slotTracker = 0;
    }

    /** 1.7.10 {@code updateFakePlayer}: the fake player holds the slots, stands at the face and looks out at the set angle. */
    protected void updateFakePlayer(FakePlayer1710 player, int slot) {

        Inventory inv = player.getInventory();
        inv.clearContent();
        for (int i = 0; i < SLOTS; i++) {
            inv.items.set(i, slots[i].getItemStack());
        }
        inv.selected = slot;
        Direction facing = getFacing();
        double x = worldPosition.getX() + 0.5 + facing.getStepX() * 0.51;
        double y = worldPosition.getY() + 0.5 + facing.getStepY() * 0.51 - player.getEyeHeight();
        double z = worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.51;
        float pitch;
        float yaw = facing.getAxis().isHorizontal() ? facing.toYRot() : 0;
        if (facing == Direction.DOWN) {
            pitch = 90;
        } else if (facing == Direction.UP) {
            pitch = -90;
        } else {
            pitch = angle == 0 ? 45 : angle == 1 ? 0 : -45;
        }
        player.moveTo(x, y, z, yaw, pitch);
        player.setShiftKeyDown(actsSneaking);
    }

    /** The block the right click aims at: the one in front, or the one below or above it at 45 degrees (1.7.10 angle). */
    protected BlockPos rightClickTarget() {

        BlockPos pos = front();
        if (getFacing().getAxis().isHorizontal() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            if (angle == 0) {
                pos = pos.below();
            } else if (angle == 2) {
                pos = pos.above();
            }
        }
        return pos;
    }

    /** 1.7.10 {@code simRightClick}/{@code simRightClick2}. */
    protected boolean simRightClick(FakePlayer1710 player, int slot) {

        ServerLevel level = (ServerLevel) this.level;
        ItemStack stack = player.getMainHandItem();
        if (usingSlot >= 0) {
            // Port: items used on release (bows, tridents) are let go at the next activation; 1.7.10 held them forever.
            if (player.isUsingItem() && player.getUseItem().useOnRelease()) {
                player.releaseUsingItem();
                usingSlot = -1;
            }
            return true;
        }
        BlockPos target = rightClickTarget();
        Direction face = getFacing().getOpposite();
        if (!target.equals(front())) {
            face = angle == 0 ? Direction.UP : Direction.DOWN;
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5), face, target, false);
        InteractionResult result = player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
        if (result.consumesAction()) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        // An entity in front.
        List<Entity> entities = level.getEntities(player, new AABB(front()), e -> e.isAlive() && e.isPickable());
        if (!entities.isEmpty()) {
            Entity entity = entities.get(entities.size() > 1 ? MathHelper.RANDOM.nextInt(entities.size()) : 0);
            InteractionResult event = UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, entity, null);
            if (event == InteractionResult.FAIL) {
                return false;
            }
            if (event.consumesAction() || player.interactOn(entity, InteractionHand.MAIN_HAND).consumesAction()) {
                return true;
            }
        }
        // Use in the air (food, potions, bows...).
        result = player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND);
        if (player.isUsingItem()) {
            usingSlot = slot;
        }
        return result.consumesAction();
    }

    /** Keeps using a held item (1.7.10 tickItemInUse), every tick between activations. */
    protected boolean continueUsing() {

        FakePlayer1710 player = fakePlayer();
        if (player == null || !player.isUsingItem() || usingSlot >= SLOTS || slots[usingSlot].isEmpty()) {
            if (player != null) {
                player.stopUsingItem();
            }
            usingSlot = -1;
            return false;
        }
        updateFakePlayer(player, usingSlot);
        player.tickUsingItem();
        if (!player.isUsingItem()) {
            usingSlot = -1;
        }
        checkItemsUpdated(player);
        return true;
    }

    /** 1.7.10 {@code simLeftClick}: start mining the block in front, or attack an entity there. */
    protected boolean simLeftClick(FakePlayer1710 player, int slot) {

        ServerLevel level = (ServerLevel) this.level;
        BlockPos target = front();
        BlockState state = level.getBlockState(target);
        if (!state.isAir()) {
            if (mining < 0) {
                if (AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, target, getFacing().getOpposite()) != InteractionResult.PASS) {
                    return false;
                }
                if (state.getDestroySpeed(level, target) < 0) {
                    return false;
                }
                state.attack(level, target, player);
                mining = 0;
                miningPos = target;
            }
            return continueMining();
        }
        cancelMining();
        List<Entity> entities = level.getEntities(player, new AABB(target), e -> e.isAlive() && e.isAttackable());
        if (entities.isEmpty()) {
            return false;
        }
        Entity entity = entities.get(entities.size() > 1 ? MathHelper.RANDOM.nextInt(entities.size()) : 0);
        if (AttackEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, entity, null) != InteractionResult.PASS) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        player.getAttributes().addTransientAttributeModifiers(held.getAttributeModifiers(EquipmentSlot.MAINHAND));
        player.readyAttack();
        player.attack(entity);
        player.getAttributes().removeAttributeModifiers(held.getAttributeModifiers(EquipmentSlot.MAINHAND));
        return true;
    }

    /** One tick of mining (1.7.10 updateBlockRemoving); the block breaks as a player would break it once done. */
    protected boolean continueMining() {

        FakePlayer1710 player = fakePlayer();
        ServerLevel level = (ServerLevel) this.level;
        if (player == null || miningPos == null || !miningPos.equals(front())) {
            cancelMining();
            return false;
        }
        BlockState state = level.getBlockState(miningPos);
        if (state.isAir()) {
            cancelMining();
            return false;
        }
        updateFakePlayer(player, slotTracker);
        mining += state.getDestroyProgress(player, level, miningPos);
        level.destroyBlockProgress(player.getId(), miningPos, (int) (Math.min(mining, 1) * 10) - 1);
        if (mining >= 1) {
            BlockPos pos = miningPos;
            cancelMining();
            player.gameMode.destroyBlock(pos);
        }
        checkItemsUpdated(player);
        return true;
    }

    protected void cancelMining() {

        if (miningPos != null && level != null && fakePlayer != null) {
            level.destroyBlockProgress(fakePlayer.getId(), miningPos, -1);
        }
        mining = -1;
        miningPos = null;
    }

    @Override
    protected void onFacingChanged() {

        cancelMining();
    }

    /** 1.7.10 {@code checkItemsUpdated}: the fake player's hotbar goes back into the slots, anything else it picked up too. */
    protected void checkItemsUpdated(FakePlayer1710 player) {

        Inventory inv = player.getInventory();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = inv.items.get(i);
            slots[i].setItemStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        for (int i = SLOTS; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            for (int s = 0; s < SLOTS && !stack.isEmpty(); s++) {
                stack = slots[s].insertItem(0, stack, false);
            }
            if (!stack.isEmpty()) {
                cofh.lib.util.Utils.dropItemStackIntoWorldWithRandomness(stack, level, front());
            }
            inv.setItem(i, ItemStack.EMPTY);
        }
        setChanged();
    }
    // endregion

    // region ITEM ACCESS (1.7.10 side config: input, output, both)
    @Override
    public IItemHandler getItemHandler(@Nullable Direction side) {

        if (side == null) {
            return super.getItemHandler(null);
        }
        SideConfig config = reconfigControl.getSideConfig(side);
        if (config == SIDE_NONE || side == getFacing()) {
            return null;
        }
        IItemHandler handler = super.getItemHandler(side);
        if (handler == null || config == SIDE_BOTH) {
            return handler;
        }
        boolean insert = config == SIDE_INPUT;
        return new IItemHandler() {

            @Override
            public int getSlots() {

                return handler.getSlots();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {

                return handler.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {

                return insert ? handler.insertItem(slot, stack, simulate) : stack;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {

                return insert ? ItemStack.EMPTY : handler.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {

                return handler.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {

                return insert && handler.isItemValid(slot, stack);
            }
        };
    }
    // endregion

    // region GUI
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerDevice1710(i, level, worldPosition, inventory, player);
    }

    /** Screen actions: 0 click, 1 sneak, 2 slot order, 3 angle. */
    public void handleAction(int action) {

        switch (action) {
            case 0 -> {
                leftClick = !leftClick;
                cancelMining();
            }
            case 1 -> actsSneaking = !actsSneaking;
            case 2 -> tickSlot = (byte) ((tickSlot + 1) % 3);
            case 3 -> angle = (byte) ((angle + 1) % 3);
            default -> {
            }
        }
        setChanged();
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(leftClick);
        buffer.writeBoolean(actsSneaking);
        buffer.writeByte(tickSlot);
        buffer.writeByte(angle);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        leftClick = buffer.readBoolean();
        actsSneaking = buffer.readBoolean();
        tickSlot = buffer.readByte();
        angle = buffer.readByte();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        actsSneaking = nbt.getBoolean("Sneaking");
        leftClick = nbt.getBoolean("LeftClick");
        tickSlot = nbt.getByte("TickSlot");
        angle = nbt.contains("Angle") ? nbt.getByte("Angle") : 1;
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean("Sneaking", actsSneaking);
        nbt.putBoolean("LeftClick", leftClick);
        nbt.putByte("TickSlot", tickSlot);
        nbt.putByte("Angle", angle);
    }
    // endregion

    // region CONFIG
    /** 1.7.10 {@code [Device.Activator]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Integer> power;
        private Supplier<Integer> activation;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Device").push("Activator");
            power = builder.comment("Base power (RF/t) of the Autonomous Activator: it stores 1,200 times this and receives three times this per tick.").defineInRange("BasePower", 20, 0, 500);
            activation = builder.comment("This value sets how much energy the Activator uses when it actually does something. Set to 0 to disable it requiring energy.").defineInRange("ActivationEnergy", 20, 0, 500);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            BASE_POWER = power.get();
            ACTIVATION_ENERGY = activation.get();
        }
    };
    // endregion

}
