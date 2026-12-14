/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import mekanism.common.event.MekanismCommonEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fires {@link MekanismCommonEvents#ENTITY_JOIN} where Forge posted {@code EntityJoinLevelEvent}: before an entity is added, from
 * disk or fresh, skipping the add when a listener refuses it. Forge posted players from {@code ServerLevel.addPlayer}; here they
 * pass through this add like other entities, which no Mekanism listener tells apart.
 */
@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerMixin {

    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
    private void mekanism$join(EntityAccess entity, boolean loadedFromDisk, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Entity real && !MekanismCommonEvents.ENTITY_JOIN.invoker().allowJoin(real, real.level, loadedFromDisk)) {
            cir.setReturnValue(false);
        }
    }
}
