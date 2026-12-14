package cofh.core.compat.emi;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.network.packet.server.GhostItemPacket;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

import static cofh.core.init.CoreFluids.POTION_FLUID;

/**
 * EMI counterpart of upstream's {@code CoreJeiPlugin}: side panels of CoFH screens are exclusion areas, items (or a
 * fluid's bucket) dragged from EMI set CoFH ghost slots, and potion fluids are told apart by their NBT.
 */
public class CoreEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        // Upstream: registerFluidSubtypes(POTION_FLUID, FluidPotionSubtypeInterpreter).
        registry.setDefaultComparison(EmiStack.of(POTION_FLUID.get()), Comparison.compareNbt());

        // Upstream: PanelBounds (generic, so every ContainerScreenCoFH subclass is covered).
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof ContainerScreenCoFH<?> cofhScreen) {
                for (Rect2i rect : cofhScreen.getPanelBounds()) {
                    consumer.accept(new Bounds(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight()));
                }
            }
        });

        // Upstream: FalseCopySlotGhostHandler.
        registry.addGenericDragDropHandler(new GhostSlotHandler());
    }

    private static ItemStack ghostStack(EmiIngredient ingredient) {

        if (ingredient.getEmiStacks().isEmpty()) {
            return ItemStack.EMPTY;
        }
        EmiStack stack = ingredient.getEmiStacks().get(0);
        if (stack.getKey() instanceof Fluid fluid) {
            return fluid.getBucket() == Items.AIR ? ItemStack.EMPTY : new ItemStack(fluid.getBucket());
        }
        ItemStack item = stack.getItemStack().copy();
        if (!item.isEmpty()) {
            item.setCount(1);
        }
        return item;
    }

    private static final class GhostSlotHandler implements EmiDragDropHandler<Screen> {

        private final EmiDragDropHandler.SlotBased<ContainerScreenCoFH<?>> slots = new EmiDragDropHandler.SlotBased<>(
                (screen, slot) -> slot instanceof SlotFalseCopy,
                GhostSlotHandler::accept);

        private static void accept(ContainerScreenCoFH<?> screen, Slot slot, EmiIngredient ingredient) {

            ItemStack stack = ghostStack(ingredient);
            if (!stack.isEmpty() && slot.mayPlace(stack)) {
                slot.set(stack);
                GhostItemPacket.sendToServer(slot.index, stack);
            }
        }

        @Override
        public boolean dropStack(Screen screen, EmiIngredient stack, int x, int y) {

            if (screen instanceof ContainerScreenCoFH<?> cofhScreen) {
                return slots.dropStack(cofhScreen, stack, x, y);
            }
            return false;
        }

        @Override
        public void render(Screen screen, EmiIngredient dragged, com.mojang.blaze3d.vertex.PoseStack matrices, int mouseX, int mouseY, float delta) {

            if (screen instanceof ContainerScreenCoFH<?> cofhScreen && !ghostStack(dragged).isEmpty()) {
                slots.render(cofhScreen, dragged, matrices, mouseX, mouseY, delta);
            }
        }

    }

}
