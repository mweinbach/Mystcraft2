package cofh.archersparadox.item;

import cofh.archersparadox.inventory.container.QuiverContainer;
import cofh.core.item.IMultiModeItem;
import cofh.core.item.InventoryContainerItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.item.IArcheryAmmoItem;
import cofh.lib.inventory.ItemStorageCoFH;
import cofh.lib.inventory.SimpleItemInv;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MenuHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.lib.util.Utils.getItemEnchantmentLevel;
import static cofh.lib.util.helpers.StringHelper.getTextComponent;

/**
 * Archer's Paradox's Quiver: a few slots of arrows, one of them selected, that CoFH's archery fires from.
 * <p>
 * Port (finished by the port): upstream's {@code QuiverItem}, {@code QuiverContainer} and {@code QuiverScreen} are
 * commented out (they do not compile on 1.19) and never registered; there is a texture and a name, but no model,
 * recipe or GUI text. The port finishes upstream's design: 5 slots that take {@code #minecraft:arrows}; the item's mode
 * (CoFH's mode key) selects the slot to shoot from; it is an {@link IArcheryAmmoItem}, so a bow finds it in a hand, a
 * Trinkets back/belt slot or the inventory (like the Potion Quiver and Flux Quiver) and fires the selected arrow; using
 * the quiver opens its slots. Port choices: if the selected slot is empty the next slot holding arrows is fired (so an
 * emptied stack does not leave the quiver dead); Infinity covers plain arrows only, as everywhere in the port; no dye
 * or security (upstream's texture has no tint layer).
 * <p>
 * Distinct from Thermal's Potion Quiver (one count of plain arrows tipped from a potion tank) and Redstone Arsenal's
 * Flux Quiver (RF-made flux arrows): this one carries the player's own arrow stacks, including every Archer's Paradox
 * arrow, and switches between them.
 */
public class QuiverItem extends InventoryContainerItem implements IMultiModeItem, IArcheryAmmoItem, MenuProvider {

    public QuiverItem(Properties builder, int slots) {

        super(builder, slots);

        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("arrows"), (stack, world, entity, seed) -> hasArrows(stack) ? 1.0F : 0.0F);
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(getTextComponent("info.archers_paradox.quiver.use").withStyle(ChatFormatting.GRAY));
        SimpleItemInv inv = getContainerInventory(stack);
        int selected = getMode(stack);
        for (int i = 0; i < inv.getSlots(); ++i) {
            ItemStack arrows = inv.get(i);
            Component line = arrows.isEmpty()
                    ? Component.translatable("info.archers_paradox.quiver.empty_slot")
                    : Component.literal(arrows.getCount() + " x ").append(arrows.getHoverName());
            tooltip.add(Component.literal(i == selected ? "> " : "  ").append(line).withStyle(i == selected ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
        }
        addModeChangeTooltip(this, stack, worldIn, tooltip, flagIn);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {

        ItemStack stack = playerIn.getItemInHand(handIn);
        if (Utils.isFakePlayer(playerIn) || handIn == InteractionHand.OFF_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (playerIn instanceof ServerPlayer serverPlayer) {
            MenuHelper.openScreen(serverPlayer, this);
        }
        return InteractionResultHolder.success(stack);
    }

    // region HELPERS
    public static boolean isQuiverAmmo(ItemStack stack) {

        return stack.is(ItemTags.ARROWS) && stack.getItem() instanceof ArrowItem;
    }

    @Override
    protected SimpleItemInv readInventoryFromNBT(ItemStack container) {

        CompoundTag containerTag = getOrCreateInvTag(container);
        int numSlots = getContainerSlots(container);
        ArrayList<ItemStorageCoFH> invSlots = new ArrayList<>(numSlots);
        for (int i = 0; i < numSlots; ++i) {
            invSlots.add(new ItemStorageCoFH(QuiverItem::isQuiverAmmo));
        }
        SimpleItemInv inventory = new SimpleItemInv(invSlots) {

            @Override
            public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

                if (slot < 0 || slot >= getSlots()) {
                    return false;
                }
                return isQuiverAmmo(stack);
            }
        };
        inventory.read(containerTag);
        return inventory;
    }

    public boolean hasArrows(ItemStack container) {

        return getAmmoSlot(container) >= 0;
    }

    /**
     * The slot the quiver fires from: the selected one, or the next one holding arrows; -1 if it is empty.
     */
    public int getAmmoSlot(ItemStack container) {

        SimpleItemInv inv = getContainerInventory(container);
        int slots = inv.getSlots();
        if (slots <= 0) {
            return -1;
        }
        int selected = Math.floorMod(getMode(container), slots);
        for (int i = 0; i < slots; ++i) {
            int slot = (selected + i) % slots;
            if (isQuiverAmmo(inv.get(slot))) {
                return slot;
            }
        }
        return -1;
    }

    public ItemStack getAmmo(ItemStack container) {

        int slot = getAmmoSlot(container);
        return slot < 0 ? ItemStack.EMPTY : getContainerInventory(container).get(slot);
    }

    protected void saveInventory(ItemStack container, SimpleItemInv inv) {

        inv.write(getOrCreateInvTag(container));
        onContainerInventoryChanged(container);
    }
    // endregion

    // region IArcheryAmmoItem
    @Override
    public AbstractArrow createArrowEntity(ItemStack ammo, Level world, Player shooter) {

        ItemStack arrow = getAmmo(ammo);
        ItemStack shot = arrow.isEmpty() ? new ItemStack(Items.ARROW) : arrow;
        return ((ArrowItem) shot.getItem()).createArrow(world, shot, shooter);
    }

    @Override
    public boolean isEmpty(ItemStack ammo, Player shooter) {

        return !hasArrows(ammo);
    }

    @Override
    public boolean isInfinite(ItemStack ammo, ItemStack bow, Player shooter) {

        // Port: vanilla's rule, as everywhere in the port: Infinity only covers plain arrows.
        return getAmmo(ammo).is(Items.ARROW) && getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bow) > 0;
    }

    @Override
    public void onArrowLoosed(ItemStack ammo, Player shooter) {

        int slot = getAmmoSlot(ammo);
        if (slot < 0) {
            return;
        }
        SimpleItemInv inv = getContainerInventory(ammo);
        ItemStack arrow = inv.get(slot).copy();
        arrow.shrink(1);
        inv.set(slot, arrow.isEmpty() ? ItemStack.EMPTY : arrow);
        saveInventory(ammo, inv);
    }
    // endregion

    // region MenuProvider
    @Override
    public Component getDisplayName() {

        return Component.translatable("item.archers_paradox.quiver");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new QuiverContainer(i, inventory, player);
    }
    // endregion

    // region IMultiModeItem
    @Override
    public int getNumModes(ItemStack stack) {

        return getContainerSlots(stack);
    }

    @Override
    public void onModeChange(Player player, ItemStack stack) {

        player.level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.4F, 0.8F + 0.1F * getMode(stack));
        ItemStack selected = getContainerInventory(stack).get(getMode(stack));
        ProxyUtils.setOverlayMessage(player, Component.translatable("info.archers_paradox.quiver.mode", getMode(stack) + 1,
                selected.isEmpty() ? Component.translatable("info.archers_paradox.quiver.empty_slot") : selected.getHoverName()));
    }
    // endregion
}
