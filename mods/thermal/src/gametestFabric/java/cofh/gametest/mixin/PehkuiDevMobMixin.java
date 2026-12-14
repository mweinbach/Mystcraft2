package cofh.gametest.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Development runs only (this GameTest mod never ships): Pehkui 3.8.3's {@code ReflectionUtils} looks up
 * {@code Mob#getLeashHolder} through {@code MappingResolver#mapFieldName}, which maps nothing for a method, so in a
 * Mojang-mapped development run it asks for the intermediary name {@code method_5933}, fails, and skips the rest of its
 * reflection (Pehkui then crashes on start). In production the intermediary name exists. This adds that name, so
 * {@code -PwithPehkui} runs start.
 */
@Mixin (Mob.class)
public abstract class PehkuiDevMobMixin {

    public Entity method_5933() {

        return ((Mob) (Object) this).getLeashHolder();
    }

}
