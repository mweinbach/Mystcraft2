package cofh.thermalfoundation.item.tome;

import cofh.core.item.IMultiModeItem;
import cofh.core.item.ItemCoFH;
import cofh.lib.api.IPersistentDataHolder;
import cofh.thermalfoundation.gui.container.ContainerLexiconStudy;
import cofh.thermalfoundation.gui.container.ContainerLexiconTransmute;
import cofh.thermalfoundation.util.LexiconManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.List;

import static net.minecraft.ChatFormatting.DARK_AQUA;
import static net.minecraft.ChatFormatting.GRAY;
import static net.minecraft.ChatFormatting.ITALIC;

/**
 * Thermal Foundation 1.12's {@code ItemTomeLexicon} (Forge Lexicon): right click opens "Knowledge", where the player
 * picks the preferred item of each item group; the mode key empowers it, and the empowered Lexicon opens
 * "Transmutation" and turns items the player picks up into their preferred forms. 1.12 converted them in
 * {@code EntityItemPickupEvent}; here, while an empowered Lexicon is in the inventory, items within the player's pickup
 * reach are converted on the tick before the player picks them up.
 */
public class ItemTomeLexicon extends ItemCoFH implements IMultiModeItem {

    public ItemTomeLexicon(Properties builder) {

        super(builder);
    }

    public boolean isEmpowered(ItemStack stack) {

        return getMode(stack) == 1;
    }

    @Override
    public String getDescriptionId() {

        return "item.thermalfoundation.tome.lexicon.name";
    }

    @Override
    public Rarity getRarity(ItemStack stack) {

        return isEmpowered(stack) ? Rarity.RARE : Rarity.UNCOMMON;
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        int e = isEmpowered(stack) ? 1 : 0;
        tooltip.add(Component.translatable("info.thermalfoundation.tome.lexicon.0").withStyle(GRAY));
        tooltip.add(Component.translatable("info.thermalfoundation.tome.lexicon.a." + e).withStyle(GRAY));
        tooltip.add(Component.translatable("info.thermalfoundation.tome.lexicon.b." + e, Component.keybind("key.cofh.mode_change_increment")));
        tooltip.add(Component.translatable("info.thermalfoundation.tome.lexicon.1").withStyle(DARK_AQUA, ITALIC));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean isSelected) {

        if (!isEmpowered(stack) || level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        IPersistentDataHolder.of(entity).putLong(LexiconManager.LEXICON_TIMER, level.getGameTime());
        convertNearbyItems(player);
    }

    /** 1.12 {@code handleEntityItemPickupEvent}: items the player can pick up become their preferred forms. */
    public static void convertNearbyItems(Player player) {

        if (player.isSpectator() || player.getHealth() <= 0.0F) {
            return;
        }
        AABB area = player.isPassenger() && !player.getVehicle().isRemoved() ? player.getBoundingBox().minmax(player.getVehicle().getBoundingBox()).inflate(1.0D, 0.0D, 1.0D) : player.getBoundingBox().inflate(1.0D, 0.5D, 1.0D);
        for (ItemEntity item : player.level.getEntitiesOfClass(ItemEntity.class, area)) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty() || !LexiconManager.validOre(stack)) {
                continue;
            }
            ItemStack lexiconStack = LexiconManager.getPreferredStack(player, stack);
            if (!ItemStack.isSameItemSameTags(stack, lexiconStack)) {
                item.setItem(lexiconStack.copy());
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (cofh.lib.util.Utils.isFakePlayer(player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (!world.isClientSide && !LexiconManager.getSortedOreNames().isEmpty()) {
            if (isEmpowered(stack)) {
                cofh.lib.util.helpers.MenuHelper.openScreen((net.minecraft.server.level.ServerPlayer) player, new SimpleMenuProvider((id, inv, p) -> new ContainerLexiconTransmute(id, inv), Component.translatable("gui.thermalfoundation.lexicon.transmute")));
            } else {
                cofh.lib.util.helpers.MenuHelper.openScreen((net.minecraft.server.level.ServerPlayer) player, new SimpleMenuProvider((id, inv, p) -> new ContainerLexiconStudy(id, inv), Component.translatable("gui.thermalfoundation.lexicon.study")));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    // region IMultiModeItem
    @Override
    public void onModeChange(Player player, ItemStack stack) {

        if (isEmpowered(stack)) {
            player.level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.4F, 1.0F);
        } else {
            player.level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.2F, 0.6F);
        }
    }
    // endregion

}
