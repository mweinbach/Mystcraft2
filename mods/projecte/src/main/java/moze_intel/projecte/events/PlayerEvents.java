package moze_intel.projecte.events;

import java.util.Optional;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.capabilities.IAlchBagProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.gameObjs.items.AlchemicalBag;
import moze_intel.projecte.gameObjs.items.armor.PEArmor;
import moze_intel.projecte.handlers.InternalAbilities;
import moze_intel.projecte.impl.TransmutationOffline;
import moze_intel.projecte.impl.capability.PlayerData;
import moze_intel.projecte.impl.share.KnowledgeSharing;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.utils.LogicalSides;
import moze_intel.projecte.utils.PlayerHelper;
import moze_intel.projecte.utils.text.PELang;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import ports.projecte.fakeplayer.FakePlayer;
import ports.projecte.inventory.IItemHandler;
import ports.projecte.inventory.ItemHandlerHelper;

public class PlayerEvents {

	public static void register() {
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> cloneEvent(oldPlayer, newPlayer));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> respawnEvent(newPlayer));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> playerChangeDimension(player));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			playerConnect(handler.getPlayer());
			onHighAlchemistJoin(handler.getPlayer());
		});
		PEEvents.PLAYER_CONSTRUCTED.register(PlayerEvents::onConstruct);
		PEEvents.ITEM_PICKUP.register(PlayerEvents::pickupItem);
		PEEvents.LIVING_ATTACK.register(PlayerEvents::onAttacked);
		PEEvents.LIVING_HURT.register(PlayerEvents::onLivingHurt);
	}

	// On death or return from end, copy the player data
	public static void cloneEvent(Player original, Player player) {
		PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, original).ifPresent(old -> {
			CompoundTag bags = old.serializeNBT();
			PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player).ifPresent(c -> c.deserializeNBT(bags));
		});
		//Port: copy the player's own knowledge; the lookup answers a share group's pool, which stays where it is
		PlayerData.personalKnowledge(player).deserializeNBT(PlayerData.personalKnowledge(original).serializeNBT());
	}

	// On death or return from end, sync to the client
	public static void respawnEvent(ServerPlayer player) {
		PECapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY, player).ifPresent(c -> c.sync(player));
		PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player).ifPresent(c -> c.sync(null, player));
	}

	public static void playerChangeDimension(ServerPlayer player) {
		// Sync to the client for "normal" interdimensional teleports (nether portal, etc.)
		PECapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY, player).ifPresent(c -> c.sync(player));
		PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player).ifPresent(c -> c.sync(null, player));
		PECapabilities.find(InternalAbilities.CAPABILITY, player).ifPresent(InternalAbilities::onDimensionChange);
	}

	public static void playerConnect(ServerPlayer player) {
		PacketHandler.sendFragmentedEmcPacket(player);
		//Port: give what share groups the player left while offline owe them, before their knowledge is sent
		KnowledgeSharing.onPlayerJoin(player);

		PECapabilities.find(PECapabilities.KNOWLEDGE_CAPABILITY, player).ifPresent(knowledge -> {
			knowledge.sync(player);
			PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, knowledge.getEmc());
		});

		PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player).ifPresent(c -> c.sync(null, player));

		PECore.debugLog("Sent knowledge and bag data to {}", player.getName());
	}

	public static void onConstruct(Player player) {
		if (LogicalSides.isServerThread() // No world to check yet
			&& !(player instanceof FakePlayer)) {
			TransmutationOffline.clear(player.getUUID());
			PECore.debugLog("Clearing offline data cache in preparation to load online data");
		}
	}

	public static void onHighAlchemistJoin(ServerPlayer player) {
		if (PECore.uuids.contains(player.getUUID().toString())) {
			Component joinMessage = PELang.HIGH_ALCHEMIST.translateColored(ChatFormatting.BLUE, ChatFormatting.GOLD, player.getDisplayName());
			LogicalSides.currentServer().getPlayerList().broadcastSystemMessage(joinMessage, false);
		}
	}

	public static boolean pickupItem(Player player, ItemEntity item) {
		Level level = player.getCommandSenderWorld();
		if (level.isClientSide) {
			return false;
		}
		ItemStack bag = AlchemicalBag.getFirstBagWithSuctionItem(player, player.getInventory().items);
		if (bag.isEmpty()) {
			return false;
		}
		Optional<IAlchBagProvider> cap = PECapabilities.find(PECapabilities.ALCH_BAG_CAPABILITY, player);
		if (cap.isEmpty()) {
			return false;
		}
		IItemHandler handler = cap.get().getBag(((AlchemicalBag) bag.getItem()).color);
		ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, item.getItem(), false);
		if (remainder.isEmpty()) {
			item.discard();
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
			((ServerPlayer) player).connection.send(new ClientboundTakeItemEntityPacket(item.getId(), player.getId(), 1));
		} else {
			item.setItem(remainder);
		}
		return true;
	}

	//This event is called when the entity first is about to take damage, if it gets cancelled it is as if they never got hit/damaged
	public static boolean onAttacked(LivingEntity entity, DamageSource source, float amount) {
		return !(entity instanceof ServerPlayer player && source.isFire() && TickEvents.shouldPlayerResistFire(player));
	}

	//This event gets called when calculating how much damage to do to the entity, even if it is canceled the entity will still get "hit"
	public static float onLivingHurt(LivingEntity entityLiving, DamageSource source, float damage) {
		if (damage > 0) {
			float totalPercentReduced = getReductionForSlot(entityLiving, source, EquipmentSlot.HEAD, damage) +
										getReductionForSlot(entityLiving, source, EquipmentSlot.CHEST, damage) +
										getReductionForSlot(entityLiving, source, EquipmentSlot.LEGS, damage) +
										getReductionForSlot(entityLiving, source, EquipmentSlot.FEET, damage);
			return totalPercentReduced >= 1 ? 0 : damage - damage * totalPercentReduced;
		}
		return damage;
	}

	private static float getReductionForSlot(LivingEntity entityLiving, DamageSource source, EquipmentSlot slot, float damage) {
		ItemStack armorStack = entityLiving.getItemBySlot(slot);
		if (armorStack.getItem() instanceof PEArmor armorItem) {
			EquipmentSlot type = armorItem.getSlot();
			if (type != slot) {
				//If the armor slot does not match the slot this piece of armor is for then it shouldn't be providing any reduction
				return 0;
			}
			//We return the max of this piece's base reduction (in relation to the full set), and the
			// max damage an item can absorb for a given source
			return Math.max(armorItem.getFullSetBaseReduction(), armorItem.getMaxDamageAbsorb(type, source) / damage) * armorItem.getPieceEffectiveness(type);
		}
		return 0;
	}
}