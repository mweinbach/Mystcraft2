package cofh.core.effect;

import cofh.lib.api.effect.IMilkImmuneEffect;
import cofh.lib.effect.MobEffectCoFH;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * An effect without ticking behaviour that milk does not cure.
 * <p>
 * Port: restored from CoFH Core (Archer's Paradox uses it). Upstream's empty {@code getCurativeItems} became
 * {@link IMilkImmuneEffect}.
 */
public class NeutralMobEffect extends MobEffectCoFH implements IMilkImmuneEffect {

    public NeutralMobEffect(MobEffectCategory typeIn, int liquidColorIn) {

        super(typeIn, liquidColorIn);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {

        return false;
    }

}
