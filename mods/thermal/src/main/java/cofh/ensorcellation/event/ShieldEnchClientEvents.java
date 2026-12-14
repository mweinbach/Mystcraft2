package cofh.ensorcellation.event;

import cofh.ensorcellation.enchantment.PhalanxEnchantment;
import cofh.ensorcellation.util.ShieldHelper;
import cofh.lib.util.helpers.MathHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import static cofh.ensorcellation.init.EnsorcEnchantments.PHALANX;
import static cofh.lib.util.Utils.getItemEnchantmentLevel;

/**
 * Port: upstream's Forge client event subscriber; {@link #handleFOVUpdateEvent} is called from
 * {@code cofh.ensorcellation.mixin.client.AbstractClientPlayerMixin} where Forge fired ComputeFovModifierEvent.
 */
@Environment (EnvType.CLIENT)
public class ShieldEnchClientEvents {

    private ShieldEnchClientEvents() {

    }

    private static boolean hadPhalanx;
    private static double modPhalanx;
    private static long timePhalanx;

    /**
     * Forge: ComputeFovModifierEvent.
     *
     * @return the new FOV modifier.
     */
    public static float handleFOVUpdateEvent(Player entity, float fovModifier) {

        ItemStack stack = entity.getUseItem();

        if (ShieldHelper.canShieldBlock(stack)) {
            int encPhalanx = getItemEnchantmentLevel(PHALANX.get(), stack);
            if (encPhalanx > 0) {
                modPhalanx = encPhalanx * PhalanxEnchantment.SPEED / 2D;
                hadPhalanx = true;
                timePhalanx = entity.level.getGameTime();
            }
            return (float) MathHelper.clamp(fovModifier - modPhalanx, 1.0D, 2.5D);
        } else if (hadPhalanx) {
            if (entity.level.getGameTime() - 20 > timePhalanx) {
                hadPhalanx = false;
                modPhalanx = 0;
            }
            return (float) MathHelper.clamp(fovModifier - modPhalanx, 1.0D, 2.5D);
        }
        return fovModifier;
    }

}
