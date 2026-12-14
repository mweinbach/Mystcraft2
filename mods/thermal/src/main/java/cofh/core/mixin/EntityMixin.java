package cofh.core.mixin;

import cofh.lib.api.IPersistentDataHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives every entity CoFH's persistent data tag (Forge: getPersistentData).
 */
@Mixin (Entity.class)
public abstract class EntityMixin implements IPersistentDataHolder {

    @Unique
    private static final String cofh$DATA_KEY = "CoFHData";

    @Unique
    private CompoundTag cofh$persistentData;

    @Override
    public CompoundTag cofh$getPersistentData() {

        if (cofh$persistentData == null) {
            cofh$persistentData = new CompoundTag();
        }
        return cofh$persistentData;
    }

    @Inject (method = "saveWithoutId", at = @At ("HEAD"))
    private void cofh$savePersistentData(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {

        if (cofh$persistentData != null && !cofh$persistentData.isEmpty()) {
            tag.put(cofh$DATA_KEY, cofh$persistentData.copy());
        }
    }

    @Inject (method = "load", at = @At ("HEAD"))
    private void cofh$loadPersistentData(CompoundTag tag, CallbackInfo ci) {

        if (tag.contains(cofh$DATA_KEY, Tag.TAG_COMPOUND)) {
            cofh$persistentData = tag.getCompound(cofh$DATA_KEY);
        }
    }

}
