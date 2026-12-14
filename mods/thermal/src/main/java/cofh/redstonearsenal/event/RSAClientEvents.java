package cofh.redstonearsenal.event;

import cofh.core.network.packet.server.ItemLeftClickPacket;
import cofh.core.util.ProxyUtils;
import cofh.redstonearsenal.item.FluxCrossbowItem;
import cofh.redstonearsenal.item.FluxSickleItem;
import cofh.redstonearsenal.item.FluxSwordItem;
import cofh.redstonearsenal.item.FluxTridentItem;
import cofh.redstonearsenal.util.FluxShieldingHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

/**
 * Port: upstream's client Forge event subscribers. The attack-key handler is called by
 * {@code cofh.redstonearsenal.mixin.client.MinecraftMixin} where Forge fired
 * {@code InputEvent.InteractionKeyMappingTriggered}; the HUD refresh runs on Fabric's client tick.
 */
@Environment (EnvType.CLIENT)
public class RSAClientEvents {

    private RSAClientEvents() {

    }

    public static void register() {

        ClientTickEvents.END_CLIENT_TICK.register(client -> onClientTick());
    }

    /**
     * The outcome of the attack-key handler: whether the attack is cancelled, and if so whether the hand still swings.
     */
    public record ClickResult(boolean canceled, boolean swingHand) {

        static final ClickResult PASS = new ClickResult(false, true);

    }

    public static ClickResult handleClickInputEvent() {

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return ClickResult.PASS;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return ClickResult.PASS;
        }
        boolean canceled = false;
        boolean swingHand = true;
        Item item = stack.getItem();
        // Flux Sword and Sickle
        if (item instanceof FluxSwordItem || item instanceof FluxSickleItem) {
            ItemLeftClickPacket.createAndSend();
        }
        // Flux Trident
        if (item instanceof FluxTridentItem trident) {
            if (trident.isEmpowered(stack) && trident.hasEnergy(stack, true) && trident.startPlunge(player)) {
                canceled = true;
                swingHand = false;
                ItemLeftClickPacket.createAndSend();
            }
        }
        // Flux Crossbow
        if (item instanceof FluxCrossbowItem crossbow && crossbow.getLoadedAmmoCount(stack) > 0) {
            HitResult result = Minecraft.getInstance().hitResult;
            if (result == null || !result.getType().equals(HitResult.Type.BLOCK)) {
                ItemLeftClickPacket.createAndSend();
            } else if (player.attackStrengthTicker > 5) {
                ItemLeftClickPacket.createAndSend();
                player.resetAttackStrengthTicker();
            }
            swingHand = false;
            canceled = true;
        }
        return canceled ? new ClickResult(true, swingHand) : ClickResult.PASS;
    }

    public static void onClientTick() {

        // Flux Shielding
        if (ProxyUtils.isClient()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && (player.level.getGameTime() & 7) == 0) {
                FluxShieldingHelper.updateHUD(player);
            }
        }
    }

}
