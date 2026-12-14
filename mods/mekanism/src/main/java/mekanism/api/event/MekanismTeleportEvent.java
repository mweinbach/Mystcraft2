package mekanism.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Base Mekanism teleport event. Upstream extends Forge's {@code EntityTeleportEvent}; the Fabric port keeps the same accessors on a
 * Mekanism-owned class and fires each kind through a Fabric {@link Event}.
 *
 * @since 10.3.9
 */
public class MekanismTeleportEvent {

    private final Entity entity;
    protected double targetX;
    protected double targetY;
    protected double targetZ;
    private boolean canceled;

    /**
     * @param entity  Entity teleporting.
     * @param targetX Destination x position.
     * @param targetY Destination y position.
     * @param targetZ Destination z position.
     */
    protected MekanismTeleportEvent(Entity entity, double targetX, double targetY, double targetZ) {
        this.entity = entity;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }

    public Entity getEntity() {
        return entity;
    }

    public double getTargetX() {
        return targetX;
    }

    public void setTargetX(double targetX) {
        this.targetX = targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public void setTargetY(double targetY) {
        this.targetY = targetY;
    }

    public double getTargetZ() {
        return targetZ;
    }

    public void setTargetZ(double targetZ) {
        this.targetZ = targetZ;
    }

    public Vec3 getTarget() {
        return new Vec3(targetX, targetY, targetZ);
    }

    public double getPrevX() {
        return getEntity().getX();
    }

    public double getPrevY() {
        return getEntity().getY();
    }

    public double getPrevZ() {
        return getEntity().getZ();
    }

    public Vec3 getPrev() {
        return getEntity().position();
    }

    public boolean isCanceled() {
        return canceled;
    }

    /**
     * Cancels the teleport. Listeners registered after the one that cancels are not called.
     */
    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    /**
     * This event is fired before a player teleports using the Meka-Tool's Teleportation Unit.
     * <br>
     * If the event is not canceled, the entity will be teleported.
     * <br>
     * This event <strong>does not</strong> allow changing the target position.
     * <br>
     * This event is fired through {@link #EVENT}, only on the logical server.
     */
    public static class MekaTool extends MekanismTeleportEvent {

        /**
         * Listeners for Meka-Tool teleports.
         */
        public static final Event<Listener> EVENT = EventFactory.createArrayBacked(Listener.class, listeners -> event -> {
            for (Listener listener : listeners) {
                listener.onMekaToolTeleport(event);
                if (event.isCanceled()) {
                    return;
                }
            }
        });

        private final BlockHitResult targetBlock;
        private final ItemStack mekaTool;

        /**
         * @param player      Player teleporting using the Meka-Tool.
         * @param targetX     Destination x position.
         * @param targetY     Destination y position.
         * @param targetZ     Destination z position.
         * @param mekaTool    Meka-Tool used for teleportation.
         * @param targetBlock The hit result representing the target block.
         */
        public MekaTool(Player player, double targetX, double targetY, double targetZ, ItemStack mekaTool, BlockHitResult targetBlock) {
            super(player, targetX, targetY, targetZ);
            this.mekaTool = mekaTool;
            this.targetBlock = targetBlock;
        }

        /**
         * Fires this event.
         *
         * @return {@code true} if a listener canceled the teleport.
         */
        public boolean post() {
            EVENT.invoker().onMekaToolTeleport(this);
            return isCanceled();
        }

        @Override
        public Player getEntity() {
            return (Player) super.getEntity();
        }

        /**
         * @return The ItemStack for the Meka-Tool the player is using to teleport.
         */
        public ItemStack getMekaTool() {
            return mekaTool;
        }

        /**
         * Gets the hit result representing the targeted block. This result will have different values than the values returned by {@link #getTarget()} as that method
         * represents the adjusted position that the player is being teleported to, rather than the block that was targeted.
         *
         * @return The hit result representing the target block for this event.
         */
        public BlockHitResult getTargetBlock() {
            return targetBlock;
        }

        @FunctionalInterface
        public interface Listener {

            void onMekaToolTeleport(MekaTool event);
        }
    }
}
