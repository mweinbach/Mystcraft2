package cofh.lib.api.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.google.common.collect.Multimap;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.LevelReader;

/**
 * Item hooks CoFH items rely on, carried onto Fabric: re-equip animation and block-break reset map onto
 * {@link FabricItem}; crafting remainders onto {@link FabricItem#getRecipeRemainder}; enchanting-table and
 * sneak-bypass checks are read by CoFH mixins ({@code EnchantmentHelperMixin}, {@code ServerPlayerGameModeMixin},
 * {@code MultiPlayerGameModeMixin}).
 */
public interface IItemHooks extends FabricItem {

    default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {

        return !oldStack.equals(newStack);
    }

    default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {

        return !(newStack.is(oldStack.getItem()) && ItemStack.isSameItemSameTags(newStack, oldStack));
    }

    default boolean hasCraftingRemainingItem(ItemStack stack) {

        return ((Item) this).hasCraftingRemainingItem();
    }

    default ItemStack getCraftingRemainingItem(ItemStack stack) {

        Item remainder = ((Item) this).getCraftingRemainingItem();
        return remainder == null ? ItemStack.EMPTY : new ItemStack(remainder);
    }

    default boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        return IEnchantmentHooks.categoryCanEnchant(enchantment, stack.getItem());
    }

    default boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {

        return false;
    }

    /**
     * Called before the targeted block is used; anything but PASS stops the block use
     * (Forge: onItemUseFirst; fired from {@code UseBlockCallback} in CoFHCore).
     */
    default InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {

        return InteractionResult.PASS;
    }

    /**
     * Stack-aware harvest check (Forge: IForgeItem#isCorrectToolForDrops), read by {@code cofh.core.mixin.ItemStackMixin}.
     */
    default boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {

        return ((Item) this).isCorrectToolForDrops(state);
    }

    /**
     * Called when an entity swings this item; returning true cancels the swing (Forge: IForgeItem#onEntitySwing, fired
     * from {@code cofh.core.mixin.LivingEntityMixin}).
     */
    default boolean onEntitySwing(ItemStack stack, LivingEntity entity) {

        return false;
    }

    /**
     * Whether this item, held by {@code attacker}, disables {@code entity}'s raised shield (Forge:
     * IForgeItem#canDisableShield), read by {@code cofh.core.mixin.PlayerMixin}. Vanilla axes always do.
     */
    default boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {

        return this instanceof net.minecraft.world.item.AxeItem;
    }

    /**
     * Forge's {@code IForgeItem#damageItem}: how much durability a damageable item really loses when
     * {@code ItemStack#hurtAndBreak} damages it by {@code amount} (read by {@code cofh.core.mixin.ItemStackMixin}).
     * Named {@code damageItemCoFH} because Porting Lib adds a {@code damageItem} to {@code Item}.
     */
    default <T extends LivingEntity> int damageItemCoFH(ItemStack stack, int amount, T entity, java.util.function.Consumer<T> onBroken) {

        return amount;
    }

    default int getEnchantmentValue(ItemStack stack) {

        return ((Item) this).getEnchantmentValue();
    }

    default Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {

        return ((Item) this).getDefaultAttributeModifiers(slot);
    }

    // region FABRIC
    @Override
    default boolean allowNbtUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {

        return shouldCauseReequipAnimation(oldStack, newStack, false);
    }

    @Override
    default boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {

        return !shouldCauseBlockBreakReset(oldStack, newStack);
    }

    @Override
    default Multimap<Attribute, AttributeModifier> getAttributeModifiers(ItemStack stack, EquipmentSlot slot) {

        return getAttributeModifiers(slot, stack);
    }

    @Override
    default ItemStack getRecipeRemainder(ItemStack stack) {

        return hasCraftingRemainingItem(stack) ? getCraftingRemainingItem(stack) : FabricItem.super.getRecipeRemainder(stack);
    }
    // endregion

    // region STATIC HELPERS
    static boolean stackHasCraftingRemainingItem(ItemStack stack) {

        return stack.getItem() instanceof IItemHooks hooks ? hooks.hasCraftingRemainingItem(stack) : stack.getItem().hasCraftingRemainingItem();
    }

    static ItemStack stackCraftingRemainingItem(ItemStack stack) {

        if (stack.getItem() instanceof IItemHooks hooks) {
            return hooks.getCraftingRemainingItem(stack);
        }
        Item remainder = stack.getItem().getCraftingRemainingItem();
        return remainder == null ? ItemStack.EMPTY : new ItemStack(remainder);
    }

    static int stackEnchantmentValue(ItemStack stack) {

        return stack.getItem() instanceof IItemHooks hooks ? hooks.getEnchantmentValue(stack) : stack.getItem().getEnchantmentValue();
    }

    static boolean stackDoesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {

        return stack.isEmpty() || stack.getItem() instanceof IItemHooks hooks && hooks.doesSneakBypassUse(stack, level, pos, player);
    }

    static boolean stackCanApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        IEnchantmentHooks hooks = IEnchantmentHooks.of(enchantment);
        if (hooks != null) {
            return hooks.canApplyAtEnchantingTable(stack);
        }
        return itemCanApplyAtEnchantingTable(stack, enchantment);
    }

    static boolean itemCanApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        if (stack.getItem() instanceof IItemHooks hooks) {
            return hooks.canApplyAtEnchantingTable(stack, enchantment);
        }
        return IEnchantmentHooks.categoryCanEnchant(enchantment, stack.getItem());
    }
    // endregion
}
