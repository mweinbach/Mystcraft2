package cofh.core.item;

import cofh.core.util.helpers.ArcheryHelper;
import cofh.lib.api.item.IArcheryBowItem;
import cofh.lib.api.item.ICoFHItem;
import cofh.lib.util.helpers.MathHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;

/**
 * Port: upstream attached an {@code ArcheryBowItemWrapper} capability; the item itself is the {@link IArcheryBowItem}.
 */
public class BowItemCoFH extends BowItem implements ICoFHItem, IArcheryBowItem {

    protected int enchantability = 1;
    protected float accuracyModifier = 1.0F;
    protected float damageModifier = 1.0F;
    protected float velocityModifier = 1.0F;

    public BowItemCoFH(Properties builder) {

        super(builder);
    }

    public BowItemCoFH(Tier tier, Properties builder) {

        super(builder);
        setParams(tier);
    }

    public BowItemCoFH setParams(Tier tier) {

        this.enchantability = tier.getEnchantmentValue();
        this.damageModifier = tier.getAttackDamageBonus() / 4;
        this.velocityModifier = tier.getSpeed() / 20;
        return this;
    }

    public BowItemCoFH setParams(int enchantability, float accuracyModifier, float damageModifier, float velocityModifier) {

        this.enchantability = enchantability;
        this.accuracyModifier = accuracyModifier;
        this.damageModifier = damageModifier;
        this.velocityModifier = velocityModifier;
        return this;
    }

    @Override
    public int getEnchantmentValue() {

        return enchantability;
    }

    // region IArcheryBowItem
    @Override
    public float getAccuracyModifier(ItemStack bow, Player shooter) {

        return MathHelper.clamp(accuracyModifier, 0.1F, 10.0F);
    }

    @Override
    public float getDamageModifier(ItemStack bow, Player shooter) {

        return MathHelper.clamp(damageModifier, 0.1F, 10.0F);
    }

    @Override
    public float getVelocityModifier(ItemStack bow, Player shooter) {

        return MathHelper.clamp(velocityModifier, 0.1F, 10.0F);
    }

    @Override
    public boolean fireArrow(ItemStack bow, ItemStack arrow, Player shooter, int charge, Level world) {

        return ArcheryHelper.fireArrow(bow, arrow, shooter, charge, world);
    }
    // endregion

    // region DISPLAY
    protected Supplier<CreativeModeTab> displayGroup;
    protected Supplier<Boolean> showInGroups = TRUE;
    protected String modId = "";

    @Override
    public BowItemCoFH setDisplayGroup(Supplier<CreativeModeTab> displayGroup) {

        this.displayGroup = displayGroup;
        return this;
    }

    @Override
    public BowItemCoFH setModId(String modId) {

        this.modId = modId;
        return this;
    }

    @Override
    public BowItemCoFH setShowInGroups(Supplier<Boolean> showInGroups) {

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
