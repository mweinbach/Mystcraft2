package cofh.core.mixin;

import cofh.core.util.helpers.ArcheryHelper;
import cofh.lib.api.item.IArcheryAmmoItem;
import cofh.lib.api.item.IArcheryBowItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static cofh.core.util.helpers.ArcheryHelper.findAmmo;
import static cofh.core.util.helpers.ArcheryHelper.validBow;

/**
 * Port: CoFH's {@code ArcheryEvents}. Where Forge fired {@code ArrowNockEvent} and {@code ArrowLooseEvent}, bows CoFH
 * handles ({@link ArcheryHelper#validBow}) draw from and fire CoFH ammo such as the Potion Quiver. Upstream took over
 * every shot of those bows; here vanilla still fires ordinary arrows, so other mods' bow hooks keep working. Bows that
 * implement {@link IArcheryBowItem} (CoFH bows, such as Redstone Arsenal's) keep upstream's behaviour: they draw and
 * fire every shot themselves.
 */
@Mixin (BowItem.class)
public abstract class BowItemMixin {

    @Inject (method = "use", at = @At ("HEAD"), cancellable = true)
    private void cofh$arrowNock(Level level, Player shooter, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {

        ItemStack bow = shooter.getItemInHand(hand);
        if (!validBow(bow)) {
            return;
        }
        ItemStack ammo = findAmmo(shooter, bow);
        if (bow.getItem() instanceof IArcheryBowItem) {
            // Upstream ArcheryEvents#handleArrowNockEvent: CoFH bows draw any ammo found (or Infinity's arrow).
            if (!ammo.isEmpty() || cofh.lib.util.Utils.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.INFINITY_ARROWS, bow) > 0) {
                shooter.startUsingItem(hand);
                cir.setReturnValue(InteractionResultHolder.consume(bow));
            } else if (!shooter.getAbilities().instabuild) {
                cir.setReturnValue(InteractionResultHolder.fail(bow));
            }
            return;
        }
        if (ammo.getItem() instanceof IArcheryAmmoItem) {
            shooter.startUsingItem(hand);
            cir.setReturnValue(InteractionResultHolder.consume(bow));
        }
    }

    @Inject (method = "releaseUsing", at = @At ("HEAD"), cancellable = true)
    private void cofh$arrowLoose(ItemStack bow, Level level, LivingEntity entity, int timeLeft, CallbackInfo ci) {

        if (!(entity instanceof Player shooter) || !validBow(bow)) {
            return;
        }
        ItemStack ammo = findAmmo(shooter, bow);
        int charge = ((BowItem) (Object) this).getUseDuration(bow) - timeLeft;
        if (bow.getItem() instanceof IArcheryBowItem bowItem) {
            // Upstream ArcheryEvents#handleArrowLooseEvent: the bow fires every shot itself.
            if (bowItem.fireArrow(bow, ammo, shooter, charge, level)) {
                ci.cancel();
            }
            return;
        }
        if (!(ammo.getItem() instanceof IArcheryAmmoItem)) {
            return;
        }
        if (ArcheryHelper.fireArrow(bow, ammo, shooter, charge, level)) {
            ci.cancel();
        }
    }

}
