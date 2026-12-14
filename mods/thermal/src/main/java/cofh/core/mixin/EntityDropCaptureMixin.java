package cofh.core.mixin;

import cofh.core.event.LivingDropsEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's {@code Entity#captureDrops} in {@code spawnAtLocation}, while a death's drops are captured
 * ({@link LivingDropsEvents}). A {@code @WrapWithCondition}, like Porting Lib's on the same call.
 */
@Mixin (Entity.class)
public abstract class EntityDropCaptureMixin {

    @WrapWithCondition (method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean cofh$captureDrop(Level level, Entity drop) {

        return !(drop instanceof ItemEntity item && LivingDropsEvents.capture((Entity) (Object) this, item));
    }

}
