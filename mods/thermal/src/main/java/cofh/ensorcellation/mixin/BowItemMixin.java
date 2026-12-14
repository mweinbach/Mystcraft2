package cofh.ensorcellation.mixin;

import cofh.core.util.helpers.ArcheryHelper;
import cofh.ensorcellation.event.CommonEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Volley and Trueshot. Upstream CoFH Core's ArrowLooseEvent handler fired every shot of a valid bow through
 * {@link ArcheryHelper#fireArrow}, which applies them; the port's {@code cofh.core.mixin.BowItemMixin} only does so for
 * CoFH ammo, so bows with either enchantment are fired here for any arrow.
 */
@Mixin (BowItem.class)
public abstract class BowItemMixin {

    @Inject (method = "releaseUsing", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$arrowLoose(ItemStack bow, Level level, LivingEntity entity, int timeLeft, CallbackInfo ci) {

        if (!(entity instanceof Player shooter) || !CommonEvents.firesThroughArcheryHelper(bow)) {
            return;
        }
        int charge = ((BowItem) (Object) this).getUseDuration(bow) - timeLeft;
        if (ArcheryHelper.fireArrow(bow, ArcheryHelper.findAmmo(shooter, bow), shooter, charge, level)) {
            ci.cancel();
        }
    }

}
