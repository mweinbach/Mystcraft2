package cofh.core.mixin;

import cofh.lib.api.item.IItemHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Port: Forge's stack-aware {@code isCorrectToolForDrops} for CoFH items ({@link IItemHooks}), so powered tools only
 * harvest at their charged tier.
 */
@Mixin (ItemStack.class)
public abstract class ItemStackMixin {

    @Inject (method = "isCorrectToolForDrops", at = @At ("HEAD"), cancellable = true)
    private void cofh$isCorrectToolForDrops(BlockState state, CallbackInfoReturnable<Boolean> cir) {

        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof IItemHooks hooks) {
            cir.setReturnValue(hooks.isCorrectToolForDrops(stack, state));
        }
    }

}
