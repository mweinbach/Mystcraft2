package cofh.core.mixin;

import cofh.lib.api.item.IItemHooks;
import cofh.lib.api.item.IShieldItem;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Port: Forge's {@code Mob#maybeDisableShield}, which asked the attacking mob's item ({@code IForgeItem#canDisableShield})
 * and accepted any shield ({@code ToolActions.SHIELD_BLOCK}), and put that shield on cooldown. Vanilla only lets axes
 * disable the vanilla shield; this handles the other cases: CoFH items that disable shields (Tools Complement and
 * Redstone Arsenal hammers, {@link IItemHooks#canDisableShield}) and CoFH or modded shields ({@link ShieldItem}s and
 * items with the {@code BLOCK} use animation, which vanilla's {@code isBlocking} accepts).
 */
@Mixin (Mob.class)
public abstract class MobMixin {

    @Inject (method = "maybeDisableShield", at = @At ("HEAD"))
    private void cofh$maybeDisableShield(Player player, ItemStack weapon, ItemStack shield, CallbackInfo ci) {

        if (weapon.isEmpty() || shield.isEmpty() || weapon.getItem() instanceof AxeItem && shield.is(Items.SHIELD)) {
            return; // nothing to disable, or vanilla's case
        }
        Mob mob = (Mob) (Object) this;
        boolean disables = weapon.getItem() instanceof AxeItem || weapon.getItem() instanceof IItemHooks hooks && hooks.canDisableShield(weapon, shield, player, mob);
        boolean isShield = shield.getItem() instanceof ShieldItem || shield.getItem() instanceof IShieldItem || shield.getUseAnimation() == UseAnim.BLOCK;
        if (disables && isShield) {
            float chance = 0.25F + (float) EnchantmentHelper.getBlockEfficiency(mob) * 0.05F;
            if (mob.getRandom().nextFloat() < chance) {
                player.getCooldowns().addCooldown(shield.getItem(), 100);
                mob.level.broadcastEntityEvent(player, (byte) 30);
            }
        }
    }

}
