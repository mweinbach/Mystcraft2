/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.projecte.lib.common.extensions.IForgeBlockEntity;

/**
 * Gives block entities the methods Forge adds to them. The block entity's model data is its render attachment, which
 * is how Fabric's renderer hands it to the port's models.
 */
@Mixin(value = BlockEntity.class, priority = 1100)
public abstract class BlockEntityMixin implements IForgeBlockEntity {

    @Inject(method = "setRemoved", at = @At("TAIL"))
    private void projecte$removed(CallbackInfo ci) {
        projecte$requestModelDataUpdate();
    }
}
