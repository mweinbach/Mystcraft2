package moze_intel.projecte.impl.capability;

import moze_intel.projecte.api.capabilities.IAlchBagProvider;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.handlers.CommonInternalAbilities;
import moze_intel.projecte.handlers.InternalAbilities;
import moze_intel.projecte.handlers.InternalTimers;
import moze_intel.projecte.impl.share.KnowledgeSharing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What ProjectE keeps on each player: what upstream attaches as player capabilities. A mixin gives every player one
 * instance, created on first use, and saves the knowledge and bags with the player under {@link #TAG_KEY}. The
 * timers and server abilities exist only for server players.
 */
public final class PlayerData {

	/**
	 * The compound in the player's saved data that holds ProjectE's data, keyed like upstream's capabilities.
	 */
	public static final String TAG_KEY = "ProjectE";
	/**
	 * Where earlier versions of this port, which emulated Forge's capabilities, saved the same keys.
	 */
	private static final String LEGACY_TAG_KEY = "ForgeCaps";

	private final IAlchBagProvider alchBags = AlchBagImpl.getDefault();
	private final IKnowledgeProvider knowledge;
	private final CommonInternalAbilities commonAbilities;
	@Nullable
	private final InternalTimers timers;
	@Nullable
	private final InternalAbilities abilities;

	public PlayerData(Player player) {
		knowledge = KnowledgeImpl.create(player);
		commonAbilities = new CommonInternalAbilities(player);
		if (player instanceof ServerPlayer serverPlayer) {
			timers = new InternalTimers();
			abilities = new InternalAbilities(serverPlayer);
		} else {
			timers = null;
			abilities = null;
		}
	}

	public static PlayerData of(Player player) {
		return ((Holder) player).projecte$playerData();
	}

	/**
	 * The player's own knowledge and EMC, saved with the player. While the player is in a share group the knowledge
	 * lookup answers the group's pool instead ({@link KnowledgeSharing}); this stays the player's own and keeps their
	 * transmutation input and lock slots.
	 */
	public static IKnowledgeProvider personalKnowledge(Player player) {
		return of(player).knowledge;
	}

	/**
	 * Answers ProjectE's player lookups from each player's data.
	 */
	public static void registerLookups() {
		PECapabilities.ALCH_BAG_CAPABILITY.registerForType((player, context) -> of(player).alchBags, EntityType.PLAYER);
		PECapabilities.KNOWLEDGE_CAPABILITY.registerForType((player, context) -> KnowledgeSharing.providerFor(player, of(player).knowledge), EntityType.PLAYER);
		CommonInternalAbilities.CAPABILITY.registerForType((player, context) -> of(player).commonAbilities, EntityType.PLAYER);
		InternalTimers.CAPABILITY.registerForType((player, context) -> of(player).timers, EntityType.PLAYER);
		InternalAbilities.CAPABILITY.registerForType((player, context) -> of(player).abilities, EntityType.PLAYER);
	}

	public void save(CompoundTag playerTag) {
		CompoundTag data = new CompoundTag();
		data.put(AlchBagImpl.NAME.toString(), alchBags.serializeNBT());
		data.put(KnowledgeImpl.NAME.toString(), knowledge.serializeNBT());
		playerTag.put(TAG_KEY, data);
	}

	public void load(CompoundTag playerTag) {
		alchBags.deserializeNBT(savedData(playerTag, AlchBagImpl.NAME));
		knowledge.deserializeNBT(savedData(playerTag, KnowledgeImpl.NAME));
	}

	/**
	 * The data saved under {@code key} in a player's saved data, such as a {@code playerdata} file, read from where
	 * this port saves it or, for players last saved by an earlier version, from where that version saved it.
	 */
	@NotNull
	public static CompoundTag savedData(CompoundTag playerTag, ResourceLocation key) {
		String name = key.toString();
		if (playerTag.contains(TAG_KEY, Tag.TAG_COMPOUND)) {
			return playerTag.getCompound(TAG_KEY).getCompound(name);
		}
		return playerTag.getCompound(LEGACY_TAG_KEY).getCompound(name);
	}

	/**
	 * Implemented on {@link Player} by ProjectE's mixin.
	 */
	public interface Holder {

		PlayerData projecte$playerData();
	}
}
