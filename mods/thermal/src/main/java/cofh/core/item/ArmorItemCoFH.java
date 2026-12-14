package cofh.core.item;

import cofh.core.util.ProxyUtils;
import cofh.lib.api.item.ICoFHItem;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.LevelReader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Registry;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.UUID;
import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;

public class ArmorItemCoFH extends ArmorItem implements ICoFHItem {

    protected static final double[] RESISTANCE_RATIO = new double[]{0.10D, 0.25D, 0.40D, 0.25D};

    protected static final UUID UUID_FALL_DISTANCE = UUID.fromString("3262A4A1-72DB-4A4E-8F67-8691f6E49C8B");

    protected static final UUID[] UUID_HAZARD_RESISTANCE = new UUID[]{
            UUID.fromString("301B15CD-450C-4D08-AD16-9B1F1F3322CC"),
            UUID.fromString("6060D3DF-0B01-40DB-9056-BA87E1779344"),
            UUID.fromString("DE8D2ABD-A382-43BF-8BAA-06965C3B7C19"),
            UUID.fromString("45ED4DDF-2AFD-40D3-8DD4-E82AD97DEBD6")
    };

    protected static final UUID[] UUID_STING_RESISTANCE = new UUID[]{
            UUID.fromString("8CEB464F-F750-4A90-850E-E0D77A6C812E"),
            UUID.fromString("7356C745-0EB7-4266-B0E5-899967D45025"),
            UUID.fromString("EED777DD-5E25-4648-BE4b-12AF4430AA7D"),
            UUID.fromString("66785022-03BE-4987-BF53-BD392DB96DB0")
    };

    protected static final UUID[] UUID_SWIM_SPEED = new UUID[]{
            UUID.fromString("367C0155-9577-4914-9E51-6D9A151ED489"),
            UUID.fromString("5B7192D4-103B-4480-B75E-1EAB8AD104E5"),
            UUID.fromString("3BA931C6-7F68-41F5-99DA-BC636B5E0C8C"),
            UUID.fromString("A8BD3E20-FA60-47AF-8A09-B1A57D26F3CC")
    };

    public ArmorItemCoFH(ArmorMaterial materialIn, EquipmentSlot slot, Properties builder) {

        super(materialIn, slot, builder);
    }

    // region DISPLAY
    protected Supplier<CreativeModeTab> displayGroup;
    protected Supplier<Boolean> showInGroups = TRUE;
    protected String modId = "";

    @Override
    public ArmorItemCoFH setDisplayGroup(Supplier<CreativeModeTab> displayGroup) {

        this.displayGroup = displayGroup;
        return this;
    }

    @Override
    public ArmorItemCoFH setModId(String modId) {

        this.modId = modId;
        return this;
    }

    @Override
    public ArmorItemCoFH setShowInGroups(Supplier<Boolean> showInGroups) {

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

    @Nullable
    public <A extends HumanoidModel<?>> A getArmorModel(LivingEntity entityLiving, ItemStack itemStack, EquipmentSlot armorSlot, A _default) {

        return (A) ProxyUtils.getModel(Registry.ITEM.getKey(this));
    }

    /**
     * The model drawn for this armor piece; drawn by {@code cofh.core.client.renderer.ArmorRenderers}
     * (Forge: IClientItemExtensions#getHumanoidArmorModel).
     */
    @Environment (EnvType.CLIENT)
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entityLiving, ItemStack itemStack, EquipmentSlot armorSlot, HumanoidModel<?> _default) {

        return _default;
    }

    /**
     * Called every tick while worn (Forge: onArmorTick).
     */
    public void onArmorTick(ItemStack stack, Level world, Player player) {

    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {

        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (entity instanceof Player player && slotId >= 0 && slotId < player.getInventory().armor.size() && player.getInventory().armor.get(slotId) == stack) {
            onArmorTick(stack, level, player);
        }
    }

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
