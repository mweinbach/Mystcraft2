package mekanism.common;

import mekanism.common.advancements.MekanismCriteriaTriggers;
import mekanism.common.block.BlockCardboardBox;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.radiation.RadiationManager;
import mekanism.common.lib.radiation.capability.DefaultRadiationEntity;
import mekanism.common.network.to_client.PacketPlayerData;
import mekanism.common.network.to_client.PacketRadiationData;
import mekanism.common.network.to_client.PacketResetPlayerClient;
import mekanism.common.network.to_client.PacketSecurityUpdate;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class CommonPlayerTracker {

    /*private static final Component ALPHA_WARNING = MekanismLang.LOG_FORMAT.translateColored(EnumColor.RED, MekanismLang.MEKANISM, EnumColor.GRAY,
          MekanismLang.ALPHA_WARNING.translate(EnumColor.INDIGO, ChatFormatting.UNDERLINE, new ClickEvent(Action.OPEN_URL,
                "https://github.com/mekanism/Mekanism#alpha-status"), MekanismLang.ALPHA_WARNING_HERE));*/

    private static boolean registered;

    public CommonPlayerTracker() {
        if (registered) {
            return;
        }
        registered = true;
        //Capabilities are still attached through the port's capability layer
        MinecraftForge.EVENT_BUS.register(this);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onPlayerLoginEvent(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onPlayerLogoutEvent(handler.getPlayer()));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(this::onPlayerDimChangedEvent);
        EntityTrackingEvents.START_TRACKING.register(this::onPlayerStartTrackingEvent);
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> cloneEvent(oldPlayer, newPlayer));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> respawnEvent(newPlayer, alive));
        UseBlockCallback.EVENT.register(this::rightClickEvent);
    }

    private void onPlayerLoginEvent(Player player) {
        if (!player.level.isClientSide) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            Mekanism.packetHandler().sendTo(new PacketSecurityUpdate(), serverPlayer);
            //player.sendMessage(ALPHA_WARNING, Util.NIL_UUID);
            MekanismCriteriaTriggers.LOGGED_IN.trigger(serverPlayer);
        }
    }

    private void onPlayerLogoutEvent(Player player) {
        Mekanism.playerState.clearPlayer(player.getUUID(), false);
        Mekanism.playerState.clearPlayerServerSideOnly(player.getUUID());
    }

    private void onPlayerDimChangedEvent(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        Mekanism.playerState.clearPlayer(player.getUUID(), false);
        Mekanism.playerState.reapplyServerSideOnly(player);
        player.getCapability(Capabilities.RADIATION_ENTITY).ifPresent(c -> Mekanism.packetHandler().sendTo(PacketRadiationData.createPlayer(c.getRadiation()), player));
        RadiationManager.INSTANCE.updateClientRadiation(player);
    }

    private void onPlayerStartTrackingEvent(Entity target, ServerPlayer serverPlayer) {
        if (target instanceof Player player) {
            Mekanism.packetHandler().sendTo(new PacketPlayerData(player.getUUID()), serverPlayer);
        }
    }

    @SubscribeEvent
    public void attachCaps(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof LivingEntity) {
            DefaultRadiationEntity.Provider radiationProvider = new DefaultRadiationEntity.Provider();
            event.addCapability(DefaultRadiationEntity.Provider.NAME, radiationProvider);
            event.addListener(radiationProvider::invalidate);
        }
    }

    private void cloneEvent(ServerPlayer original, ServerPlayer player) {
        original.reviveCaps();
        original.getCapability(Capabilities.RADIATION_ENTITY).ifPresent(cap ->
              player.getCapability(Capabilities.RADIATION_ENTITY).ifPresent(c -> c.mekanism$deserializeNBT(cap.mekanism$serializeNBT())));
        original.mekanism$invalidateCaps();
    }

    private void respawnEvent(ServerPlayer player, boolean endConquered) {
        player.getCapability(Capabilities.RADIATION_ENTITY).ifPresent(c -> {
            if (!endConquered) {
                //If the player is returning from the end don't reset radiation
                c.set(RadiationManager.BASELINE);
            }
            Mekanism.packetHandler().sendTo(PacketRadiationData.createPlayer(c.getRadiation()), player);
        });
        RadiationManager.INSTANCE.updateClientRadiation(player);
        Mekanism.packetHandler().sendToAll(new PacketResetPlayerClient(player.getUUID()));
    }

    /**
     * If the player is sneaking and the dest block is a cardboard box, ensure onBlockActivated is called, and that the item use is not.
     *
     * <p>
     * Forge let the event allow the block and deny the item. Fabric's callback runs before vanilla's sneak check, so the block is used
     * here, and the item is only skipped when the box consumed the click.
     */
    private InteractionResult rightClickEvent(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() && level.getBlockState(hit.getBlockPos()).getBlock() instanceof BlockCardboardBox) {
            InteractionResult result = level.getBlockState(hit.getBlockPos()).use(level, player, hand, hit);
            return result.consumesAction() ? result : InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }
}