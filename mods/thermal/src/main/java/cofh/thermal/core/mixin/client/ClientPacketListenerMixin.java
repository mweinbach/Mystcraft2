package cofh.thermal.core.mixin.client;

import cofh.thermal.core.event.TCoreCommonSetupEvents;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rebuilds Thermal's client recipe caches when the server sends recipes (Forge: RecipesUpdatedEvent).
 */
@Mixin (ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Shadow
    @Final
    private RecipeManager recipeManager;

    @Inject (method = "handleUpdateRecipes", at = @At ("TAIL"))
    private void thermal$recipesUpdated(ClientboundUpdateRecipesPacket packet, CallbackInfo ci) {

        TCoreCommonSetupEvents.recipesUpdated(recipeManager);
    }

}
