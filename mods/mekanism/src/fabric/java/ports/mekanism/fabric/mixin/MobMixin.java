/*
 * Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin;

import mekanism.common.event.MekanismCommonEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge posts {@code LivingSpawnEvent.SpecialSpawn} just before {@code finalizeSpawn}. Firing
 * {@link MekanismCommonEvents#MOB_SPAWN} at the head of that method puts Mekanism armor on the mob before vanilla fills the empty
 * slots. Forge's event could also skip the method; no Mekanism listener does, so this one cannot.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void mekanism$specialSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData spawnData,
          CompoundTag dataTag, CallbackInfoReturnable<SpawnGroupData> cir) {
        MekanismCommonEvents.MOB_SPAWN.invoker().onMobSpawn((Mob) (Object) this, level, reason);
    }
}
