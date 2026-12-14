/*
 * ProjectE 1.19.2 port - Fabric mixin.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin;

import moze_intel.projecte.impl.capability.PlayerData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives every player its {@link PlayerData}, and saves and loads it with the player.
 */
@Mixin(Player.class)
public abstract class PlayerDataMixin implements PlayerData.Holder {

    @Unique
    @Nullable
    private PlayerData projecte$playerData;

    @Override
    public PlayerData projecte$playerData() {
        if (projecte$playerData == null) {
            projecte$playerData = new PlayerData((Player) (Object) this);
        }
        return projecte$playerData;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void projecte$savePlayerData(CompoundTag tag, CallbackInfo ci) {
        projecte$playerData().save(tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void projecte$loadPlayerData(CompoundTag tag, CallbackInfo ci) {
        projecte$playerData().load(tag);
    }
}
