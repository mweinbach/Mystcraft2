package cofh.thermalexpansion.block.storage;

import cofh.core.block.TileBlock4Way;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's {@code BlockCache}. Using it inserts the held stack (a second use within 15 ticks inserts
 * every matching stack in the inventory); sneak-using it with an empty hand toggles the lock; using a side other than
 * the front with an empty hand opens its screen (finished by the port); hitting it takes one item
 * (a stack while sneaking or in creative mode). It cannot be broken by hand (only with a pickaxe, so punches extract),
 * and creative players break it only while sneaking, as in 1.12.
 */
public class BlockCache extends TileBlock4Way {

    /** 1.12 kept the last use time in the player's NBT ({@code thermalexpansion:CacheClick}). */
    private static final Map<UUID, Long> LAST_CLICK = new WeakHashMap<>();

    public BlockCache(Properties builder, Supplier<BlockEntityType<?>> type) {

        super(builder, TileCache.class, type);
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.storage.cache.name";
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {

        return true;
    }

    /** 1.12 {@code getPlayerRelativeBlockHardness}: only an effective tool breaks a cache. */
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter worldIn, BlockPos pos) {

        if (!player.hasCorrectToolForDrops(state)) {
            return 0.0F;
        }
        return super.getDestroyProgress(state, player, worldIn, pos);
    }

    @Override
    protected boolean onBlockActivatedDelegate(Level world, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult result) {

        if (!(world.getBlockEntity(pos) instanceof TileCache tile) || !tile.canPlayerChange(player) || hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() && player.isSecondaryUseActive()) {
            tile.setLocked(!tile.isLocked());
            world.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, tile.isLocked() ? 0.2F : 0.3F, tile.isLocked() ? 0.8F : 0.5F);
            return true;
        }
        if (held.isEmpty() && result.getDirection() != tile.getFacing()) {
            // Finished by the port: 1.12's cache screen had no way to open (its Multimeter path was disabled).
            cofh.lib.util.helpers.MenuHelper.openScreen((net.minecraft.server.level.ServerPlayer) player, tile, pos);
            return true;
        }
        boolean playSound = false;
        ItemStack ret = tile.insertItem(held, false);
        long currentTime = world.getGameTime();
        Long time = LAST_CLICK.put(player.getUUID(), currentTime);
        if (!player.getAbilities().instabuild) {
            if (ret != held) {
                player.setItemInHand(hand, ret);
                playSound = true;
            }
            if (!tile.getStoredInstance().isEmpty() && time != null && currentTime - time < 15) {
                playSound &= !insertAllItemsFromPlayer(tile, player);
            }
        }
        if (playSound) {
            world.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.1F, 0.7F);
        }
        return true;
    }

    private static boolean insertAllItemsFromPlayer(TileCache tile, Player player) {

        boolean playSound = false;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rem = tile.insertItem(stack, true);
            if (rem.getCount() != stack.getCount()) {
                inv.setItem(i, tile.insertItem(stack, false));
                playSound = true;
            }
        }
        if (playSound) {
            tile.getLevel().playSound(null, tile.getBlockPos(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.1F, 0.7F);
        }
        return playSound;
    }

    /** 1.12 {@code onBlockClicked}: take an item (a stack while sneaking or in creative mode). */
    public static void extract(Level world, BlockPos pos, Player player) {

        if (world.isClientSide || !(world.getBlockEntity(pos) instanceof TileCache tile) || !tile.canPlayerChange(player) || tile.getStoredInstance().isEmpty()) {
            return;
        }
        int extractAmount = !player.isShiftKeyDown() && !player.getAbilities().instabuild ? 1 : tile.getStoredInstance().getMaxStackSize();
        ItemStack extract = tile.extractItem(extractAmount, true);
        if (extract.isEmpty()) {
            return;
        }
        ItemStack copy = extract.copy();
        player.getInventory().add(copy);
        int moved = extract.getCount() - copy.getCount();
        if (player.getAbilities().instabuild) {
            moved = extract.getCount();
        }
        if (moved <= 0) {
            return;
        }
        tile.extractItem(moved, false);
        world.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.8F);
    }

    /** Hitting a cache extracts; a creative player who is not sneaking does not break it (1.12 {@code removedByPlayer}). */
    public static void registerAttack() {

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!(world.getBlockState(pos).getBlock() instanceof BlockCache) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            extract(world, pos, player);
            return player.getAbilities().instabuild && !player.isShiftKeyDown() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
    }

}
