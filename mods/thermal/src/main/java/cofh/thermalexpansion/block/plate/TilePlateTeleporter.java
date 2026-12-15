package cofh.thermalexpansion.block.plate;

import cofh.thermalexpansion.gui.container.plate.ContainerPlate;
import cofh.thermalexpansion.init.TE1710Plates;
import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Thermal Expansion 1.7.10's {@code TilePlateTeleporter} (Teleport Plate). A plate may hold a named frequency on its
 * channel (public, or its owner's when secured; see {@link TeleportRegistry}) so other plates can pick it as their
 * destination. A living thing that stands still on a plate with a destination for 130 ticks (sparks gathering for the
 * first 80) is teleported onto the destination plate; items and other entities go at once. A jump costs 100,000 RF
 * (1,000,000 RF to another dimension; double for Endermen, a thousandth for items) from the plate's 2,000,000 RF
 * buffer. Arrivals must step off the plate before they can leave again. Redstone control as 1.7.10.
 */
public class TilePlateTeleporter extends TilePlatePoweredBase {

    public static final int TELEPORT_COST = 100000;
    public static final int DIMENSION_TELEPORT_COST = 1000000;
    public static final int PARTICLE_DELAY = 80;
    public static final int TELEPORT_DELAY = PARTICLE_DELAY + 50;
    public static final int CAPACITY = 2000000;

    protected int frequency = -1;
    protected int destination = -1;
    protected String channel = "";
    protected boolean playerOnly = false;

    /** Client copy of the channel's frequencies, for the screen. */
    public final List<Frequency> frequencies = new ArrayList<>();

    public record Frequency(int freq, String name) {

    }

    private final Map<Integer, Waiting> waiting = new HashMap<>();

    private static final class Waiting {

        int ticks;
        long qx, qy, qz;

    }

    public TilePlateTeleporter(BlockPos pos, BlockState state) {

        super(TE1710Plates.PLATE_TELEPORT_TILE.get(), pos, state, CAPACITY, CAPACITY);
        filterSecure = true;
    }

    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    public int getFrequency() {

        return frequency;
    }

    public int getDestination() {

        return destination;
    }

    /** 1.7.10 {@code getChannelString}. */
    public String channel() {

        return hasSecurity() && !getAccess().isPublic() ? getOwner().getId().toString() : TeleportRegistry.PUBLIC;
    }

    protected TeleportRegistry registry() {

        return TeleportRegistry.get(level.getServer());
    }

    // region FREQUENCIES
    /** Gives this plate a free frequency named {@code name} (the screen's "enable" button). */
    public boolean assignFrequency(String name) {

        if (level == null || level.isClientSide || frequency != -1 || name.isBlank()) {
            return false;
        }
        String ch = channel();
        int freq = registry().freeFrequency(ch);
        if (registry().add(ch, freq, name.length() > 25 ? name.substring(0, 25) : name, level.dimension(), worldPosition)) {
            frequency = freq;
            channel = ch;
            if (destination == frequency) {
                destination = -1;
            }
            setChanged();
            return true;
        }
        return false;
    }

    public void clearFrequency() {

        if (level == null || level.isClientSide || frequency == -1) {
            return;
        }
        registry().remove(channel, frequency, level.dimension(), worldPosition);
        frequency = -1;
        setChanged();
    }

    public boolean setDestination(int freq) {

        if (level == null || level.isClientSide) {
            return false;
        }
        if (freq != -1 && (freq == frequency || registry().get(channel(), freq) == null)) {
            return false;
        }
        destination = freq;
        channel = channel();
        setChanged();
        cofh.core.network.packet.client.TileStatePacket.sendToClient(this);
        return true;
    }

    @Override
    public void onLoad() {

        super.onLoad();
        if (level instanceof ServerLevel && frequency != -1) {
            TeleportRegistry.Entry entry = registry().get(channel, frequency);
            if (entry == null) {
                if (!registry().add(channel, frequency, "?", level.dimension(), worldPosition)) {
                    frequency = -1;
                }
            } else if (!entry.dimension().equals(level.dimension()) || !entry.pos().equals(worldPosition)) {
                frequency = -1;
            }
        }
    }

    @Override
    public void blockBroken() {

        clearFrequency();
    }

    /** Changing the plate's security moves it to another channel: its frequency and destination are dropped (1.7.10). */
    @Override
    public void onControlUpdate() {

        super.onControlUpdate();
        if (level != null && !level.isClientSide && (frequency != -1 || destination != -1) && !channel().equals(channel)) {
            clearFrequency();
            destination = -1;
            channel = channel();
        }
    }
    // endregion

    // region TELEPORT
    @Override
    public void tickServer() {

        if (destination == -1 || !redstoneControl.getState()) {
            waiting.clear();
            return;
        }
        Set<Integer> present = new HashSet<>();
        for (Entity entity : getEntitiesOnPlate()) {
            present.add(entity.getId());
            tryTeleport(entity);
        }
        waiting.keySet().retainAll(present);
    }

    protected void tryTeleport(Entity entity) {

        if (entity.isPassenger() || entity.isVehicle() || (playerOnly && !(entity instanceof Player))) {
            return;
        }
        if (entity.isOnPortalCooldown()) {
            // Arrivals must step off first (1.7.10 timeUntilPortal).
            entity.setPortalCooldown();
            return;
        }
        TeleportRegistry.Entry dest = registry().get(channel(), destination);
        if (dest == null) {
            destination = -1;
            setChanged();
            return;
        }
        ServerLevel destLevel = level.getServer().getLevel(dest.dimension());
        if (destLevel == null) {
            return;
        }
        int cost = dest.dimension().equals(level.dimension()) ? TELEPORT_COST : DIMENSION_TELEPORT_COST;
        if (entity instanceof EnderMan) {
            cost *= 2;
        } else if (entity instanceof ItemEntity) {
            cost /= 1000;
        }
        if (energyStorage.getEnergyStored() < cost || !passesSecurity(entity)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        if (entity instanceof LivingEntity) {
            Waiting w = waiting.computeIfAbsent(entity.getId(), id -> new Waiting());
            long qx = (long) (entity.getX() * 64), qy = (long) (entity.getY() * 64), qz = (long) (entity.getZ() * 64);
            if (w.ticks > 0 && (qx != w.qx || qy != w.qy || qz != w.qz)) {
                w.ticks = 0;
            }
            w.qx = qx;
            w.qy = qy;
            w.qz = qz;
            ++w.ticks;
            if (w.ticks < TELEPORT_DELAY) {
                if (w.ticks <= PARTICLE_DELAY && w.ticks % (PARTICLE_DELAY / 5) == 0) {
                    int amount = w.ticks * 5 / PARTICLE_DELAY;
                    serverLevel.sendParticles(ParticleTypes.PORTAL, entity.getX(), entity.getY() + entity.getBbHeight() * 0.75, entity.getZ(), 10 + amount * 15, 0.3, 0.6, 0.3, 0.5 + amount * 0.3);
                }
                return;
            }
            waiting.remove(entity.getId());
        }
        energyStorage.modify(-cost);
        double x = dest.pos().getX() + 0.5, y = dest.pos().getY() + 0.2, z = dest.pos().getZ() + 0.5;
        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + entity.getBbHeight() * 0.75, entity.getZ(), 60, 0.3, 0.5, 0.3, 0.15);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
        Entity moved = entity;
        if (destLevel == level) {
            entity.teleportTo(x, y, z);
        } else if (entity instanceof ServerPlayer player) {
            player.teleportTo(destLevel, x, y, z, player.getYRot(), player.getXRot());
        } else {
            moved = FabricDimensions.teleport(entity, destLevel, new PortalInfo(new Vec3(x, y, z), Vec3.ZERO, entity.getYRot(), entity.getXRot()));
        }
        if (moved != null) {
            moved.setPortalCooldown();
            moved.fallDistance = 0;
            destLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 0.5, z, 60, 0.3, 0.5, 0.3, 0.15);
            destLevel.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }
    // endregion

    @Override
    public void handleAction(ServerPlayer player, int action, FriendlyByteBuf buffer) {

        switch (action) {
            case ContainerPlate.ACTION_ASSIGN -> assignFrequency(buffer.readUtf(64));
            case ContainerPlate.ACTION_CLEAR -> clearFrequency();
            case ContainerPlate.ACTION_DESTINATION -> setDestination(buffer.readInt());
            default -> super.handleAction(player, action, buffer);
        }
    }

    // region NETWORK
    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        buffer.writeInt(frequency);
        buffer.writeInt(destination);
        List<Map.Entry<Integer, TeleportRegistry.Entry>> list = registry().list(channel());
        buffer.writeVarInt(list.size());
        for (Map.Entry<Integer, TeleportRegistry.Entry> e : list) {
            buffer.writeVarInt(e.getKey());
            buffer.writeUtf(e.getValue().name());
        }
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        frequency = buffer.readInt();
        destination = buffer.readInt();
        frequencies.clear();
        int n = buffer.readVarInt();
        for (int i = 0; i < n; ++i) {
            frequencies.add(new Frequency(buffer.readVarInt(), buffer.readUtf()));
        }
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        buffer.writeInt(destination);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        destination = buffer.readInt();
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        frequency = nbt.contains("Frequency") ? nbt.getInt("Frequency") : -1;
        destination = nbt.contains("Destination") ? nbt.getInt("Destination") : -1;
        channel = nbt.getString("Channel");
        playerOnly = nbt.getBoolean("PlayerOnly");
        if (!nbt.contains("SecureFilter")) {
            filterSecure = true;
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt("Frequency", frequency);
        nbt.putInt("Destination", destination);
        nbt.putString("Channel", channel);
        nbt.putBoolean("PlayerOnly", playerOnly);
    }
    // endregion

    /** The client shows teleport sparks over an active plate (1.7.10 randomDisplayTick). */
    public boolean isActiveClient() {

        return destination != -1 && redstoneControl.getState();
    }

}
