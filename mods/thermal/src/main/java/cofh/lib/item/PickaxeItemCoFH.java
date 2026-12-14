package cofh.lib.item;

import cofh.lib.api.item.ICoFHItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;

import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;

public class PickaxeItemCoFH extends PickaxeItem implements ICoFHItem {

    public PickaxeItemCoFH(Tier tier, int attackDamageIn, float attackSpeedIn, Properties builder) {

        super(tier, attackDamageIn, attackSpeedIn, builder);
    }

    // region DISPLAY
    protected Supplier<CreativeModeTab> displayGroup;
    protected Supplier<Boolean> showInGroups = TRUE;
    protected String modId = "";

    @Override
    public PickaxeItemCoFH setDisplayGroup(Supplier<CreativeModeTab> displayGroup) {

        this.displayGroup = displayGroup;
        return this;
    }

    @Override
    public PickaxeItemCoFH setModId(String modId) {

        this.modId = modId;
        return this;
    }

    @Override
    public PickaxeItemCoFH setShowInGroups(Supplier<Boolean> showInGroups) {

        this.showInGroups = showInGroups;
        return this;
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (!showInGroups.get() || displayGroup != null && displayGroup.get() != null && displayGroup.get() != group) {
            return;
        }
        super.fillItemCategory(group, items);
    }

    // endregion

    // region FABRIC
    // IItemHooks' FabricItem overrides, declared on the class. Mekanism's ItemMixin merges concrete FabricItem methods
    // into vanilla Item; a class's own method wins over the superclass's, so Thermal items keep CoFH's remainder,
    // re-equip and attribute hooks instead of Mekanism's. See UPSTREAM.md.
    @Override
    public boolean allowNbtUpdateAnimation(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, ItemStack oldStack, ItemStack newStack) {

        return ICoFHItem.super.allowNbtUpdateAnimation(player, hand, oldStack, newStack);
    }

    @Override
    public boolean allowContinuingBlockBreaking(net.minecraft.world.entity.player.Player player, ItemStack oldStack, ItemStack newStack) {

        return ICoFHItem.super.allowContinuingBlockBreaking(player, oldStack, newStack);
    }

    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot) {

        return ICoFHItem.super.getAttributeModifiers(stack, slot);
    }

    @Override
    public ItemStack getRecipeRemainder(ItemStack stack) {

        return ICoFHItem.super.getRecipeRemainder(stack);
    }
    // endregion
}
