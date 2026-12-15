package cofh.thermalexpansion.block.apparatus;

import cofh.lib.util.SocialUtils;
import cofh.thermalexpansion.gui.container.apparatus.ContainerCollector;
import cofh.thermalexpansion.init.TEApparatus;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.Team;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

import static cofh.lib.util.constants.NBTTags.TAG_BLOCK_ENTITY;

/**
 * Thermal Expansion 1.12's {@code TileCollector}, the Acquisition Apparatus ({@code thermalexpansion:apparatus_collector}):
 * every cycle it takes the dropped items in the area in front of its face (3 x 3, 2 deep by default) and pushes them out
 * of its Output sides; it has no inventory of its own.
 * <p>
 * Finished by the port: 1.12 declared an {@code augmentEntityCollection} flag that nothing set, so the equipment
 * collection it guarded could not be switched on. It is a mode here, toggled in the GUI: the apparatus also takes the
 * equipment of living things in its area that would always drop it (1.12: a drop chance of at least 100%, which mobs
 * have for items they picked up; armour stands always), and the equipment of players other than its owner, the owner's
 * friends and the owner's team (1.12's {@code ignoreOwner}/{@code ignoreFriends}/{@code ignoreTeam}). Players in
 * creative or spectator mode, and every player when the apparatus has no owner, are left alone (1.12 stripped every
 * player when the apparatus was not secured).
 */
public class TileCollector extends TileApparatusBase {

    public static final String TYPE = "collector";
    public static final String TAG_COLLECT_EQUIPMENT = "CollectEquipment";

    protected boolean collectEquipment;

    public TileCollector(BlockPos pos, BlockState state) {

        super(TEApparatus.COLLECTOR_TILE.get(), pos, state, 1, 1);
    }

    public boolean collectsEquipment() {

        return collectEquipment;
    }

    public void setCollectEquipment(boolean collectEquipment) {

        this.collectEquipment = collectEquipment;
        setChanged();
    }

    @Override
    protected boolean activate() {

        boolean worked = false;
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, getArea());
        for (ItemEntity item : items) {
            if (!item.isAlive() || item.getItem().isEmpty()) {
                continue;
            }
            stuff(item.getItem().copy());
            item.discard();
            worked = true;
        }
        if (collectEquipment) {
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getArea(), LivingEntity::isAlive)) {
                if (entity instanceof Player player && !canStripPlayer(player)) {
                    continue;
                }
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack equipment = entity.getItemBySlot(slot);
                    if (equipment.isEmpty() || !alwaysDrops(entity, slot)) {
                        continue;
                    }
                    stuff(equipment);
                    entity.setItemSlot(slot, ItemStack.EMPTY);
                    worked = true;
                }
            }
        }
        return worked;
    }

    /** 1.12: mobs give up equipment whose drop chance is at least 100%; other living things give up everything. */
    protected static boolean alwaysDrops(LivingEntity entity, EquipmentSlot slot) {

        if (entity instanceof Mob mob) {
            return mob.getEquipmentDropChance(slot) >= 1.0F;
        }
        return true;
    }

    /** 1.12 {@code doNotCollectItemsFrom}, with the owner's team (1.12's unused {@code ignoreTeam}). */
    public boolean canStripPlayer(Player player) {

        if (player.isCreative() || player.isSpectator() || !hasSecurity()) {
            return false;
        }
        GameProfile owner = securityControl.getOwner();
        UUID ownerId = owner.getId();
        if (ownerId == null || ownerId.equals(player.getUUID())) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer && SocialUtils.isFriendOrSelf(owner, serverPlayer)) {
            return false;
        }
        Team team = player.getTeam();
        return team == null || !team.getPlayers().contains(owner.getName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerCollector(i, level, worldPosition, inventory, player);
    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        if (collectEquipment) {
            stack.getOrCreateTagElement(TAG_BLOCK_ENTITY).putBoolean(TAG_COLLECT_EQUIPMENT, true);
        }
        return super.createItemStackTag(stack);
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        super.getConfigPacket(buffer);
        buffer.writeBoolean(collectEquipment);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        super.handleConfigPacket(buffer);
        collectEquipment = buffer.readBoolean();
        setChanged();
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeBoolean(collectEquipment);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        collectEquipment = buffer.readBoolean();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        collectEquipment = nbt.getBoolean(TAG_COLLECT_EQUIPMENT);
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean(TAG_COLLECT_EQUIPMENT, collectEquipment);
    }

    @Override
    public void readConveyableData(Player player, CompoundTag tag) {

        collectEquipment = tag.getBoolean(TAG_COLLECT_EQUIPMENT);
        super.readConveyableData(player, tag);
    }

    @Override
    public void writeConveyableData(Player player, CompoundTag tag) {

        tag.putBoolean(TAG_COLLECT_EQUIPMENT, collectEquipment);
        super.writeConveyableData(player, tag);
    }
    // endregion

}
