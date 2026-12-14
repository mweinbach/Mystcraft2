package moze_intel.projecte.utils;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.function.Predicate;
import moze_intel.projecte.PECore;
import moze_intel.projecte.integration.IntegrationHelper;
import moze_intel.projecte.integration.curios.CuriosIntegration;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_client.CooldownResetPKT;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import ports.projecte.inventory.IItemHandler;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

/**
 * Helper class for player-related methods. Notice: Please try to keep methods tidy and alphabetically ordered. Thanks!
 */
public final class PlayerHelper {

	public final static ObjectiveCriteria SCOREBOARD_EMC = new ReadOnlyScoreCriteria(PECore.MODID + ":emc_score");

	/**
	 * Tries placing a block where the player may edit. Fabric has no block place event for protection mods to cancel; they
	 * are consulted through {@link #hasBreakPermission} when a block is replaced.
	 *
	 * @return Whether the block was successfully placed
	 */
	public static boolean checkedPlaceBlock(ServerPlayer player, BlockPos pos, BlockState state) {
		if (!hasEditPermission(player, pos)) {
			return false;
		}
		return player.getCommandSenderWorld().setBlockAndUpdate(pos, state);
	}

	public static boolean checkedReplaceBlock(ServerPlayer player, BlockPos pos, BlockState state) {
		return hasBreakPermission(player, pos) && checkedPlaceBlock(player, pos, state);
	}

	public static ItemStack findFirstItem(Player player, Item consumeFrom) {
		return player.getInventory().items.stream().filter(s -> !s.isEmpty() && s.getItem() == consumeFrom).findFirst().orElse(ItemStack.EMPTY);
	}

	public static boolean checkArmorHotbarCurios(Player player, Predicate<ItemStack> checker) {
		return player.getInventory().armor.stream().anyMatch(checker) || checkHotbarCurios(player, checker);
	}

	public static boolean checkHotbarCurios(Player player, Predicate<ItemStack> checker) {
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			if (checker.test(player.getInventory().getItem(i))) {
				return true;
			}
		}
		if (checker.test(player.getOffhandItem())) {
			return true;
		}
		IItemHandler curios = getCurios(player);
		if (curios != null) {
			for (int i = 0; i < curios.getSlots(); i++) {
				if (checker.test(curios.getStackInSlot(i))) {
					return true;
				}
			}
		}
		return false;
	}

	@Nullable
	public static IItemHandler getCurios(Player player) {
		if (FabricLoader.getInstance().isModLoaded(IntegrationHelper.CURIO_MODID)) {
			return CuriosIntegration.getAll(player);
		}
		return null;
	}

	public static BlockHitResult getBlockLookingAt(Player player, double maxDistance) {
		Pair<Vec3, Vec3> vecs = getLookVec(player, maxDistance);
		ClipContext ctx = new ClipContext(vecs.getLeft(), vecs.getRight(), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
		return player.getCommandSenderWorld().clip(ctx);
	}

	/**
	 * Returns a vec representing where the player is looking, capped at maxDistance away.
	 */
	public static Pair<Vec3, Vec3> getLookVec(Player player, double maxDistance) {
		// Thank you ForgeEssentials
		Vec3 look = player.getViewVector(1.0F);
		Vec3 playerPos = new Vec3(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
		Vec3 src = playerPos.add(0, player.getEyeHeight(), 0);
		Vec3 dest = src.add(look.x * maxDistance, look.y * maxDistance, look.z * maxDistance);
		return ImmutablePair.of(src, dest);
	}

	public static boolean hasBreakPermission(ServerPlayer player, BlockPos pos) {
		if (!hasEditPermission(player, pos)) {
			return false;
		}
		Level level = player.getCommandSenderWorld();
		ItemStack held = player.getMainHandItem();
		BlockState state = level.getBlockState(pos);
		//The checks ServerPlayerGameMode makes before a player breaks a block, then the break event protection mods listen to
		if (!held.isEmpty() && !held.getItem().canAttackBlock(state, level, pos, player) || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
			|| state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()
			|| !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos))) {
			player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
			return false;
		}
		return true;
	}

	public static boolean hasEditPermission(ServerPlayer player, BlockPos pos) {
		if (LogicalSides.currentServer().isUnderSpawnProtection((ServerLevel) player.getCommandSenderWorld(), pos, player)) {
			return false;
		}
		return Arrays.stream(Direction.values()).allMatch(e -> player.mayUseItemAt(pos, e, ItemStack.EMPTY));
	}

	public static void resetCooldown(Player player) {
		player.resetAttackStrengthTicker();
		PacketHandler.sendTo(new CooldownResetPKT(), (ServerPlayer) player);
	}

	public static void swingItem(Player player, InteractionHand hand) {
		if (player.getCommandSenderWorld() instanceof ServerLevel level) {
			level.getChunkSource().broadcastAndSend(player, new ClientboundAnimatePacket(player, hand == InteractionHand.MAIN_HAND ? 0 : 3));
		}
	}

	public static void updateClientServerFlight(ServerPlayer player, boolean allowFlying) {
		updateClientServerFlight(player, allowFlying, allowFlying && player.getAbilities().flying);
	}

	public static void updateClientServerFlight(ServerPlayer player, boolean allowFlying, boolean isFlying) {
		player.getAbilities().mayfly = allowFlying;
		player.getAbilities().flying = isFlying;
		player.onUpdateAbilities();
	}

	public static void updateScore(ServerPlayer player, ObjectiveCriteria objective, BigInteger value) {
		updateScore(player, objective, value.compareTo(Constants.MAX_INTEGER) > 0 ? Integer.MAX_VALUE : value.intValueExact());
	}

	public static void updateScore(ServerPlayer player, ObjectiveCriteria objective, int value) {
		player.getScoreboard().forAllObjectives(objective, player.getScoreboardName(), score -> score.setScore(value));
	}
}