/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import moze_intel.projecte.events.PEClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ports.projecte.fabric.PEHooks;
import ports.projecte.fabric.client.FabricClientMod;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    protected int missTime;

    @Shadow
    @Nullable
    public HitResult hitResult;

    @Shadow
    @Nullable
    public LocalPlayer player;

    /** Fires {@link PEClientEvents#LEFT_CLICK_EMPTY} where Forge posted {@code LeftClickEmpty}: an attack that swings at nothing. */
    @Inject(method = "startAttack", at = @At("HEAD"))
    private void projecte$leftClickEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (missTime <= 0 && hitResult != null && hitResult.getType() == HitResult.Type.MISS && player != null && !player.isHandsBusy()) {
            PEClientEvents.LEFT_CLICK_EMPTY.invoker().onLeftClickEmpty(player);
        }
    }

    /**
     * Fires {@link PEClientEvents#SCREEN_OPENING} at the start of {@code setScreen}, where Forge posted {@code ScreenEvent.Opening}.
     * JEI's recipe screen is how a ProjectE GUI knows to keep its container open.
     */
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void projecte$screenOpening(@Nullable Screen next, CallbackInfo ci) {
        PEClientEvents.SCREEN_OPENING.invoker().onOpening(((Minecraft) (Object) this).screen, next);
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", ordinal = 0,
          target = "Lnet/minecraft/server/packs/resources/ReloadableResourceManager;createReload(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Ljava/util/List;)Lnet/minecraft/server/packs/resources/ReloadInstance;"))
    private void projecte$beforeInitialReload(GameConfig gameConfig, CallbackInfo ci) {
        FabricClientMod.beforeInitialResourceReload();
    }

    /** Forge asks an entity for its pick result with the hit; ProjectE's primed Nova entities answer with their block. */
    @WrapOperation(method = "pickBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPickResult()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack projecte$pickEntity(Entity entity, Operation<ItemStack> original) {
        Minecraft minecraft = (Minecraft) (Object) this;
        return PEHooks.ours(entity) ? entity.projecte$getPickedResult(minecraft.hitResult) : original.call(entity);
    }
}
