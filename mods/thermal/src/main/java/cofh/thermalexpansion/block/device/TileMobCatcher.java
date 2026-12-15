package cofh.thermalexpansion.block.device;

import cofh.core.config.IBaseConfig;
import cofh.core.util.helpers.InventoryHelper;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.thermalexpansion.gui.container.device.ContainerMobCatcher;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemMorb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

import static cofh.lib.api.StorageGroup.INPUT;
import static cofh.lib.api.StorageGroup.OUTPUT;

/**
 * Thermal Expansion 1.12's {@code TileMobCatcher} (Creature Encaptulator): every 60 ticks (offset at random) it moves
 * captured Morbs out and empty Morbs in (16 at a time), and, while enabled, catches mobs within {@code Radius} blocks
 * (default 5) into its four output slots, one empty Morb each: all mobs, only hostile or only passive ones (mode
 * button). Tamed mobs, mobs with riders and mobs without spawn eggs are skipped. 1.12 accepted any Morb in the input
 * slot; here it takes empty Morbs only, so a captured mob is never overwritten.
 */
public class TileMobCatcher extends TileDeviceBase {

    public static final String TYPE = "mob_catcher";
    public static final byte MODE_ALL = 0;
    public static final byte MODE_HOSTILE = 1;
    public static final byte MODE_FRIENDLY = 2;
    protected static final int TIME_CONSTANT_CATCHER = 60;
    protected static final int ITEM_TRANSFER = 16;

    public static int radius = 5;

    public byte mode;
    protected final int offset;

    protected final ItemStorageCoFH inputSlot = new ItemStorageCoFH(stack -> stack.getItem() instanceof ItemMorb && !ItemMorb.hasEntity(stack));
    protected final ItemStorageCoFH[] outputSlots = new ItemStorageCoFH[4];

    public TileMobCatcher(BlockPos pos, BlockState state) {

        super(TEDevices.MOB_CATCHER_TILE.get(), pos, state, sides(1, 1, 2, 2, 2, 2));
        inventory.addSlot(inputSlot, INPUT);
        for (int i = 0; i < outputSlots.length; ++i) {
            outputSlots[i] = new ItemStorageCoFH(stack -> stack.getItem() instanceof ItemMorb);
            inventory.addSlot(outputSlots[i], OUTPUT);
        }
        offset = (int) (Math.abs(pos.asLong()) % TIME_CONSTANT_CATCHER);
        initHandlers();
    }

    @Override
    public void tickServer() {

        if ((level.getGameTime() + offset) % TIME_CONSTANT_CATCHER != 0) {
            return;
        }
        transferOutput();
        transferInput();
        if (isActive) {
            captureMobs();
            if (!redstoneEnabled()) {
                setActive(false);
            }
        } else if (redstoneEnabled()) {
            setActive(true);
        }
    }

    /** Runs one 60-tick cycle at once (used by tests). */
    public void captureNow() {

        if (redstoneEnabled()) {
            setActive(true);
            captureMobs();
        }
    }

    protected void captureMobs() {

        if (inputSlot.isEmpty() || !(inputSlot.getItemStack().getItem() instanceof ItemMorb morb)) {
            return;
        }
        AABB area = new AABB(worldPosition.offset(-radius, -radius, -radius), worldPosition.offset(1 + radius, 1 + radius, 1 + radius));
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, area, Mob::isAlive);
        mobs.removeIf(mob -> mob instanceof TamableAnimal tamable && tamable.isTame());
        mobs.removeIf(mob -> !mob.getPassengers().isEmpty());
        if (mode == MODE_HOSTILE) {
            mobs.removeIf(mob -> !(mob instanceof Enemy));
        } else if (mode == MODE_FRIENDLY) {
            mobs.removeIf(mob -> mob instanceof Enemy);
        }
        if (mobs.isEmpty()) {
            return;
        }
        for (ItemStorageCoFH slot : outputSlots) {
            if (slot.isEmpty()) {
                capture(mobs, slot, morb);
            }
            if (inputSlot.isEmpty()) {
                break;
            }
        }
    }

    protected void capture(List<Mob> mobs, ItemStorageCoFH slot, ItemMorb morb) {

        for (Iterator<Mob> iterator = mobs.iterator(); iterator.hasNext(); ) {
            Mob mob = iterator.next();
            if (ItemMorb.isValidMob(mob)) {
                slot.setItemStack(ItemMorb.getMorb(morb, ItemMorb.serializeEntity(mob)));
                inputSlot.modify(-1);
                BlockPos mobPos = mob.blockPosition();
                ((ServerLevel) level).sendParticles(ParticleTypes.CLOUD, mobPos.getX() + 0.5, mobPos.getY() + 0.2, mobPos.getZ() + 0.5, 2, 0, 0, 0, 0.0);
                mob.discard();
                iterator.remove();
                return;
            }
        }
    }

    @Override
    protected void transferInput() {

        if (!transferControl.getTransferIn()) {
            return;
        }
        for (int i = inputTracker + 1; i <= inputTracker + 6; ++i) {
            int side = i % 6;
            if (isSideInput(side) && InventoryHelper.extractFromAdjacent(this, inputSlot, Math.min(ITEM_TRANSFER, inputSlot.getSpace()), Direction.from3DDataValue(side))) {
                inputTracker = side;
                break;
            }
        }
    }

    @Override
    protected void transferOutput() {

        if (!transferControl.getTransferOut()) {
            return;
        }
        for (int i = outputTracker + 1; i <= outputTracker + 6; ++i) {
            int side = i % 6;
            if (!isSideOutput(side)) {
                continue;
            }
            boolean foundOutput = false;
            for (ItemStorageCoFH slot : outputSlots) {
                if (InventoryHelper.insertIntoAdjacent(this, slot, ITEM_TRANSFER, Direction.from3DDataValue(side))) {
                    foundOutput = true;
                }
            }
            if (foundOutput) {
                outputTracker = side;
                break;
            }
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerMobCatcher(i, level, worldPosition, inventory, player);
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeByte(mode);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        mode = (byte) Math.floorMod(buffer.readByte(), 3);
        setChanged();
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeByte(mode);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        mode = buffer.readByte();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        mode = (byte) Math.floorMod(nbt.getByte("Mode"), 3);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putByte("Mode", mode);
    }
    // endregion

    /** 1.12 {@code [Device.MobCatcher]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Integer> radiusValue;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Device").push("MobCatcher");
            radiusValue = builder.comment("Adjust this value to change the capture radius for the Creature Encaptulator.").defineInRange("Radius", 5, 2, 16);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            radius = radiusValue.get();
        }
    };

}
