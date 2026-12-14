package cofh.core.mixin;

import cofh.lib.api.item.IItemHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Port: Forge's stack-aware {@code isCorrectToolForDrops} for CoFH items ({@link IItemHooks}), so powered tools only
 * harvest at their charged tier, and Forge's {@code damageItem}.
 */
@Mixin (ItemStack.class)
public abstract class ItemStackMixin {

    /**
     * Port: Forge's {@code IForgeItem#damageItem} ({@link IItemHooks#damageItemCoFH}), asked before a damageable CoFH
     * item takes damage in {@code hurtAndBreak}.
     */
    @ModifyArg (method = "hurtAndBreak", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z"), index = 0)
    private int cofh$damageItem(int amount, @Local (argsOnly = true) LivingEntity entity, @Local (argsOnly = true) Consumer<LivingEntity> onBroken) {

        ItemStack stack = (ItemStack) (Object) this;
        return stack.getItem() instanceof IItemHooks hooks ? hooks.damageItemCoFH(stack, amount, entity, onBroken) : amount;
    }

    @Inject (method = "isCorrectToolForDrops", at = @At ("HEAD"), cancellable = true)
    private void cofh$isCorrectToolForDrops(BlockState state, CallbackInfoReturnable<Boolean> cir) {

        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof IItemHooks hooks) {
            cir.setReturnValue(hooks.isCorrectToolForDrops(stack, state));
        }
    }

}
