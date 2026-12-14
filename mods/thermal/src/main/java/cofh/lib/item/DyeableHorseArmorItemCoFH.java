package cofh.lib.item;

import cofh.lib.api.item.ICoFHItem;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.LevelReader;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeableHorseArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;

public class DyeableHorseArmorItemCoFH extends DyeableHorseArmorItem implements ICoFHItem {

    protected ResourceLocation textureLocation;

    @Override
    public ResourceLocation getTexture() {

        return textureLocation;
    }

    protected int enchantability = 1;

    public DyeableHorseArmorItemCoFH(int protection, String texture, Properties builder) {

        super(protection, "cofh", builder);
        this.textureLocation = new ResourceLocation(texture);
    }

    public DyeableHorseArmorItemCoFH(int protection, ResourceLocation texture, Properties builder) {

        super(protection, "cofh", builder);
        this.textureLocation = texture;
    }

    public DyeableHorseArmorItemCoFH setEnchantability(int enchantability) {

        this.enchantability = enchantability;
        return this;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {

        return enchantability > 0;
    }

    @Override
    public int getEnchantmentValue() {

        return enchantability;
    }

    // region DISPLAY
    protected Supplier<CreativeModeTab> displayGroup;
    protected Supplier<Boolean> showInGroups = TRUE;
    protected String modId = "";

    @Override
    public DyeableHorseArmorItemCoFH setDisplayGroup(Supplier<CreativeModeTab> displayGroup) {

        this.displayGroup = displayGroup;
        return this;
    }

    @Override
    public DyeableHorseArmorItemCoFH setModId(String modId) {

        this.modId = modId;
        return this;
    }

    @Override
    public DyeableHorseArmorItemCoFH setShowInGroups(Supplier<Boolean> showInGroups) {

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
    // IItemHooks' defaults, declared on the class. A method a class declares wins over every interface default, so other
    // mods that add Forge's item methods to Item (the Mekanism port's IMekItem and ItemMixin) neither make these calls
    // fail ("Conflicting default methods") nor replace them, and their callers reach CoFH's answers. See UPSTREAM.md.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {

        return ICoFHItem.super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {

        return ICoFHItem.super.shouldCauseBlockBreakReset(oldStack, newStack);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {

        return ICoFHItem.super.hasCraftingRemainingItem(stack);
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {

        return ICoFHItem.super.getCraftingRemainingItem(stack);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        return ICoFHItem.super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {

        return ICoFHItem.super.doesSneakBypassUse(stack, level, pos, player);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {

        return ICoFHItem.super.onItemUseFirst(stack, context);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {

        return ICoFHItem.super.getAttributeModifiers(slot, stack);
    }

    @Override
    public boolean allowNbtUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {

        return ICoFHItem.super.allowNbtUpdateAnimation(player, hand, oldStack, newStack);
    }

    @Override
    public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {

        return ICoFHItem.super.allowContinuingBlockBreaking(player, oldStack, newStack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(ItemStack stack, EquipmentSlot slot) {

        return ICoFHItem.super.getAttributeModifiers(stack, slot);
    }

    @Override
    public ItemStack getRecipeRemainder(ItemStack stack) {

        return ICoFHItem.super.getRecipeRemainder(stack);
    }
    // endregion

}
