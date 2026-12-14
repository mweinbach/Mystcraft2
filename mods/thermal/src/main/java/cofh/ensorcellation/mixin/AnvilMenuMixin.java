package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.PreservationEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BiConsumer;

/**
 * Preservation (Ensorcellation's alternate Mending), where Forge fired AnvilUpdateEvent (in {@code createResult},
 * once a second item is present) and AnvilRepairEvent (the anvil break chance in {@code onTake}).
 */
@Mixin (AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {

    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private int repairItemCountCost;

    @Unique
    private float ensorcellation$breakChance = -1.0F;

    protected AnvilMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access) {

        super(type, containerId, inventory, access);
    }

    @Inject (method = "createResult", at = @At (value = "FIELD", target = "Lnet/minecraft/world/inventory/AnvilMenu;repairItemCountCost:I", opcode = 181, ordinal = 0, shift = At.Shift.AFTER), cancellable = true)
    private void ensorcellation$anvilUpdate(CallbackInfo ci) {

        ItemStack left = inputSlots.getItem(0);
        ItemStack right = inputSlots.getItem(1);
        if (right.isEmpty()) {
            return;
        }
        int baseCost = left.getBaseRepairCost() + right.getBaseRepairCost();
        PreservationEvents.AnvilResult result = PreservationEvents.handleAnvilUpdateEvent(left, right, baseCost);
        if (result == null || result.output().isEmpty()) {
            return;
        }
        resultSlots.setItem(0, result.output());
        cost.set(result.cost());
        repairItemCountCost = result.materialCost();
        ci.cancel();
    }

    @Inject (method = "onTake", at = @At ("HEAD"))
    private void ensorcellation$anvilRepair(Player player, ItemStack stack, CallbackInfo ci) {

        ensorcellation$breakChance = PreservationEvents.handleAnvilRepairEvent(inputSlots.getItem(0), stack);
    }

    @WrapOperation (method = "onTake", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
    private void ensorcellation$anvilBreakChance(ContainerLevelAccess access, BiConsumer<Level, BlockPos> consumer, Operation<Void> original, Player player, ItemStack stack) {

        float breakChance = ensorcellation$breakChance;
        ensorcellation$breakChance = -1.0F;
        if (breakChance < 0.0F) {
            original.call(access, consumer);
            return;
        }
        // Vanilla's anvil damage with Forge's AnvilRepairEvent break chance instead of 12%.
        original.call(access, (BiConsumer<Level, BlockPos>) (level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!player.getAbilities().instabuild && state.is(BlockTags.ANVIL) && player.getRandom().nextFloat() < breakChance) {
                BlockState damaged = AnvilBlock.damage(state);
                if (damaged == null) {
                    level.removeBlock(pos, false);
                    level.levelEvent(1029, pos, 0);
                } else {
                    level.setBlock(pos, damaged, 2);
                    level.levelEvent(1030, pos, 0);
                }
            } else {
                level.levelEvent(1030, pos, 0);
            }
        });
    }

}
