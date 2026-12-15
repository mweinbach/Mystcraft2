package cofh.core.compat.capable;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.CauldronFluidContent;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The parts of Team CoFH's <i>Capable Cauldrons</i> and <i>Capable Composters</i> (1.19.x) that Fabric API does not
 * already provide.
 * <p>
 * Upstream gave cauldrons and composters block entities with Forge fluid/item handlers. Fabric API 0.77
 * ({@code fabric-transfer-api-v1}) already exposes cauldrons ({@code CauldronFluidContent}/{@code CauldronStorage}, every
 * side) and composters ({@code ComposterWrapper}: insertion from above, bone meal from below) as transfer storages,
 * without block entities, so pistons push them as in vanilla. What is left, and done here through those same Fabric
 * storages (they stay authoritative, so cauldrons other mods register with {@code CauldronFluidContent} work too):
 * <ul>
 *     <li>A dispenser facing a cauldron fills an empty bucket from a full cauldron, or empties a full bucket into an
 *     empty one (vanilla dispensers only pick up and place fluids in the world). Whole buckets only, like upstream.
 *     Fish buckets are left alone (upstream would have emptied the water and lost the fish).</li>
 *     <li>A dispenser facing a composter composts a compostable item into it, as if inserted from above (vanilla
 *     dispensers throw the item; droppers and hoppers already feed composters). A full composter keeps the item in the
 *     dispenser, like upstream.</li>
 *     <li>Bone meal can be taken out of a composter's four side faces as well as the bottom: the side faces expose
 *     Fabric's bottom storage (upstream's handler ignored the side). Fabric's own composter provider returns nothing for
 *     the sides, so this is a fallback provider and never replaces Fabric's top or bottom storages.</li>
 * </ul>
 * Dispensers ask {@link #wrap} from {@code cofh.core.mixin.DispenserBlockMixin}; droppers keep vanilla's behaviour.
 */
public final class CapableContainers {

    private static final DispenseItemBehavior DEFAULT = new DefaultDispenseItemBehavior();

    private static boolean registered;

    private CapableContainers() {

    }

    /**
     * Called once from {@code CoFHCore#commonSetup}.
     */
    public static void register() {

        if (registered) {
            return;
        }
        registered = true;
        ItemStorage.SIDED.registerFallback((level, pos, state, blockEntity, side) -> {
            if (side == null || !side.getAxis().isHorizontal() || !state.is(Blocks.COMPOSTER)) {
                return null;
            }
            return ItemStorage.SIDED.find(level, pos, state, blockEntity, Direction.DOWN);
        });
    }

    /**
     * The behaviour a dispenser uses for {@code stack}: {@code original} wrapped with the cauldron or composter
     * handling when it applies to the item.
     */
    public static DispenseItemBehavior wrap(ItemStack stack, DispenseItemBehavior original) {

        if (stack.getItem() instanceof BucketItem && !(stack.getItem() instanceof MobBucketItem)) {
            return (source, dispensed) -> dispenseBucket(source, dispensed, original);
        }
        if (ComposterBlock.COMPOSTABLES.getFloat(stack.getItem()) > 0.0F) {
            return (source, dispensed) -> dispenseCompostable(source, dispensed, original);
        }
        return original;
    }

    // region CAULDRONS
    private static ItemStack dispenseBucket(BlockSource source, ItemStack stack, DispenseItemBehavior original) {

        ServerLevel level = source.getLevel();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        BlockPos pos = source.getPos().relative(facing);
        BlockState state = level.getBlockState(pos);
        if (CauldronFluidContent.getForBlock(state.getBlock()) != null) {
            ItemStack result = exchangeWithCauldron(level, pos, facing.getOpposite(), stack);
            if (result != null) {
                level.levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, source.getPos(), 0);
                return replaceOne(source, stack, result);
            }
        }
        return original.dispense(source, stack);
    }

    /**
     * Moves one bucket's worth of fluid between one item of {@code stack} and the cauldron, either way; the item it
     * turns into, or {@code null} if nothing moved.
     */
    @Nullable
    public static ItemStack exchangeWithCauldron(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {

        Storage<FluidVariant> cauldron = FluidStorage.SIDED.find(level, pos, side);
        if (cauldron == null) {
            return null;
        }
        SingleVariantStorage<ItemVariant> slot = new SingleVariantStorage<>() {

            @Override
            protected ItemVariant getBlankVariant() {

                return ItemVariant.blank();
            }

            @Override
            protected long getCapacity(ItemVariant variant) {

                return 1;
            }
        };
        slot.variant = ItemVariant.of(stack);
        slot.amount = 1;
        Storage<FluidVariant> item = ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
        if (item == null) {
            return null;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = StorageUtil.move(item, cauldron, fluid -> true, Long.MAX_VALUE, transaction);
            if (moved <= 0) {
                moved = StorageUtil.move(cauldron, item, fluid -> true, Long.MAX_VALUE, transaction);
            }
            if (moved <= 0 || slot.amount != 1 || slot.variant.isBlank()) {
                return null;
            }
            transaction.commit();
            return slot.variant.toStack();
        }
    }

    /**
     * Upstream's (and vanilla's bucket behaviour's) handling of a stack that turned one item into another.
     */
    private static ItemStack replaceOne(BlockSource source, ItemStack stack, ItemStack result) {

        stack.shrink(1);
        if (stack.isEmpty()) {
            return result;
        }
        if (source.<DispenserBlockEntity>getEntity().addItem(result) < 0) {
            DEFAULT.dispense(source, result);
        }
        return stack;
    }
    // endregion

    // region COMPOSTERS
    private static ItemStack dispenseCompostable(BlockSource source, ItemStack stack, DispenseItemBehavior original) {

        ServerLevel level = source.getLevel();
        BlockPos pos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
        if (level.getBlockState(pos).getBlock() instanceof ComposterBlock) {
            Storage<ItemVariant> top = ItemStorage.SIDED.find(level, pos, Direction.UP);
            if (top != null) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (top.insert(ItemVariant.of(stack), 1, transaction) == 1) {
                        transaction.commit();
                        stack.shrink(1);
                    }
                }
                return stack;
            }
        }
        return original.dispense(source, stack);
    }
    // endregion

}
