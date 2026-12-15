package cofh.gametest.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import javax.annotation.Nullable;

/**
 * Lets the GameTests hook an entity on a fishing hook (Ensorcellation's Mob Capture).
 */
@Mixin (FishingHook.class)
public interface FishingHookAccessor {

    @Invoker ("setHookedEntity")
    void thermalgametest$setHookedEntity(@Nullable Entity entity);

}
