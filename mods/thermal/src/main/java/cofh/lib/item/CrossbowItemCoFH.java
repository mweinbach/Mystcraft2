package cofh.lib.item;

import cofh.core.util.ProxyUtils;
import cofh.core.util.helpers.ArcheryHelper;
import cofh.lib.api.item.IArcheryAmmoItem;
import cofh.lib.api.item.ICoFHItem;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.MathHelper;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

import static cofh.lib.util.Constants.TRUE;
import static cofh.lib.util.constants.NBTTags.TAG_AMMO;

public class CrossbowItemCoFH extends CrossbowItem implements ICoFHItem {

    protected int enchantability = 1;
    protected float accuracyModifier = 1.0F;
    protected float damageModifier = 1.0F;
    protected float velocityModifier = 1.0F;

    public CrossbowItemCoFH(Properties builder) {

        super(builder);
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("pull"), this::getPullModelProperty);
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("ammo"), this::getAmmoModelProperty);
    }

    public CrossbowItemCoFH(Tier tier, Properties builder) {

        this(builder);
        setParams(tier);
    }

    public CrossbowItemCoFH(int enchantability, float accuracyModifier, float damageModifier, float velocityModifier, Properties builder) {

        this(builder);
        setParams(enchantability, accuracyModifier, damageModifier, velocityModifier);
    }

    public CrossbowItemCoFH setParams(Tier tier) {

        this.enchantability = tier.getEnchantmentValue();
        this.damageModifier = tier.getAttackDamageBonus() / 4;
        this.velocityModifier = tier.getSpeed() / 20;
        return this;
    }

    public CrossbowItemCoFH setParams(int enchantability, float accuracyModifier, float damageModifier, float velocityModifier) {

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

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level levelIn, List<Component> tooltip, TooltipFlag flagIn) {

        if (isLoaded(stack)) {
            tooltip.add((Component.translatable("info.cofh.crossbow_loaded")).append(" ").append(getLoadedAmmo(stack).getDisplayName()));
        }
    }

    public float getPullModelProperty(ItemStack stack, Level level, LivingEntity entity, int seed) {

        if (entity == null || !entity.getUseItem().equals(stack)) {
            return 0.0F;
        }
        int baseDuration = getUseDuration(stack);
        int duration = baseDuration - entity.getUseItemRemainingTicks();

        return MathHelper.clamp((float) (duration) / baseDuration, 0.0F, 1.0F);
    }

    public float getAmmoModelProperty(ItemStack stack, Level level, LivingEntity entity, int seed) {

        if (getLoadedAmmo(stack).isEmpty()) {
            return 0F;
        }
        if (getLoadedAmmo(stack).getItem() instanceof FireworkRocketItem) {
            return 0.5F;
        }
        return 1.0F;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        if (isLoaded(stack)) {
            setLoaded(stack, !shootLoadedAmmo(level, player, hand, stack));
            return InteractionResultHolder.consume(stack);
        } else if (!ArcheryHelper.findAmmo(player, stack).isEmpty() || player.getAbilities().instabuild) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {

        return getChargeDuration(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int durationRemaining) {

        if (!level.isClientSide()) {
            int totalDuration = getUseDuration(stack);
            int duration = totalDuration - durationRemaining;

            if (duration == totalDuration / 4) {
                level.playSound(null, living.getX(), living.getY(), living.getZ(), getStartSound(Utils.getItemEnchantmentLevel(Enchantments.QUICK_CHARGE, stack)), SoundSource.PLAYERS, 0.5F, 1.0F);
            }
            if (duration == totalDuration / 2) {
                level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 0.5F, 1.0F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int durationRemaining) {

        if (durationRemaining < 0 && !isCharged(stack) && loadAmmo(living, stack)) {
            setCharged(stack, true);
            level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.CROSSBOW_LOADING_END, living instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, 1.0F, 1.0F / (level.random.nextFloat() * 0.5F + 1.0F) + 0.2F);
        }
    }

    @Override
    public boolean useOnRelease(ItemStack stack) {

        return true;
    }

    // region HELPER
    public boolean loadAmmo(LivingEntity living, ItemStack crossbow) {

        if (living instanceof Player player) {
            ItemStack ammo = ArcheryHelper.findAmmo(player, crossbow);
            if (!ammo.isEmpty() && ammo.getItem() instanceof FireworkRocketItem) {
                boolean success = loadAmmo(player, crossbow, ammo);
                if (success && !player.getAbilities().instabuild) {
                    ammo.shrink(1);
                }
                return success;
            }
            // Port: upstream's ammo capability (ArcheryAmmoItemWrapper for plain arrows); Forge's ArrowItem#isInfinite is
            // vanilla's rule: Infinity only covers plain arrows.
            IArcheryAmmoItem ammoItem = ammo.getItem() instanceof IArcheryAmmoItem item ? item : null;
            boolean infinite = player.getAbilities().instabuild
                    || ammoItem != null && ammoItem.isInfinite(ammo, crossbow, player)
                    || (ammo.is(Items.ARROW) && Utils.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, crossbow) > 0);
            if (!ammo.isEmpty() || infinite) {
                if (ammo.isEmpty()) {
                    ammo = new ItemStack(Items.ARROW);
                }
                boolean success = loadAmmo(player, crossbow, ammo);
                if (success && !infinite) {
                    if (ammoItem != null) {
                        ammoItem.onArrowLoosed(ammo, player);
                    } else {
                        ammo.shrink(1);
                    }
                    if (ammo.isEmpty()) {
                        player.getInventory().removeItem(ammo);
                    }
                }
                return success;
            }
        }
        return false;
    }

    public boolean loadAmmo(Player player, ItemStack crossbow, ItemStack ammo) {

        crossbow.getOrCreateTag().put(TAG_AMMO, ammo.save(new CompoundTag()));
        setCharged(crossbow, true);
        return true;
    }

    public ItemStack getLoadedAmmo(ItemStack crossbow) {

        CompoundTag nbt = crossbow.getTag();
        if (nbt != null && nbt.contains(TAG_AMMO)) {
            return ItemStack.of(nbt.getCompound(TAG_AMMO));
        }
        return ItemStack.EMPTY;
    }

    public void removeLoadedAmmo(ItemStack crossbow) {

        crossbow.removeTagKey(TAG_AMMO);
    }

    // Overrideable forms of isCharged() and setCharged() in CrossbowItem.
    public void setLoaded(ItemStack crossbow, boolean loaded) {

        CrossbowItem.setCharged(crossbow, loaded);
    }

    public boolean isLoaded(ItemStack crossbow) {

        return CrossbowItem.isCharged(crossbow);
    }

    // Returns true if the shot succeeded (i.e. if the crossbow should be unloaded after this method is called).
    public boolean shootLoadedAmmo(Level level, LivingEntity living, InteractionHand hand, ItemStack crossbow) {

        // TODO: dmg/acc/vel modifiers
        if (living instanceof Player shooter) {
            ItemStack ammo = getLoadedAmmo(crossbow);
            if (!ammo.isEmpty()) {
                int multishot = Utils.getItemEnchantmentLevel(Enchantments.MULTISHOT, crossbow);
                int damage = 0;
                for (int i = -multishot; i <= multishot; ++i) {
                    if (!ammo.isEmpty()) {
                        Projectile projectile;
                        if (ammo.getItem() instanceof IArcheryAmmoItem || ammo.getItem() instanceof ArrowItem) {
                            AbstractArrow arrow = ArcheryHelper.createArrow(level, ammo, shooter);
                            projectile = adjustArrow(crossbow, arrow, shooter.getAbilities().instabuild || i != 0);
                            ++damage;
                        } else if (ammo.getItem() instanceof FireworkRocketItem) {
                            projectile = new FireworkRocketEntity(level, ammo, shooter, shooter.getX(), shooter.getEyeY() - (double) 0.15F, shooter.getZ(), true);
                            damage += 3;
                        } else {
                            return false;
                        }
                        level.addFreshEntity(shootProjectile(shooter, projectile, getBaseSpeed(ammo), 1.0F, i * 10.F));
                        float pitch = level.random.nextFloat() * 0.32F + 0.865F;
                        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, pitch);
                    }
                }

                onCrossbowShot(shooter, hand, crossbow, damage);
            }
        }
        removeLoadedAmmo(crossbow);
        return true;
    }

    public float getBaseSpeed(ItemStack ammo) {

        return ammo.getItem() instanceof FireworkRocketItem ? 1.6F : 3.15F;
    }

    public AbstractArrow adjustArrow(ItemStack crossbow, AbstractArrow arrow, boolean creativePickup) {

        arrow.setCritArrow(true);
        arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
        arrow.setShotFromCrossbow(true);
        int pierce = Utils.getItemEnchantmentLevel(Enchantments.PIERCING, crossbow);
        if (pierce > 0) {
            arrow.setPierceLevel((byte) pierce);
        }
        if (creativePickup) {
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        }
        return arrow;
    }

    public Projectile shootProjectile(Player shooter, Projectile projectile, float speed, float inaccuracy, float angle) {

        Vector3f vector3f = new Vector3f(shooter.getViewVector(1.0F));
        vector3f.transform(new Quaternion(new Vector3f(shooter.getUpVector(1.0F)), angle, true));
        projectile.shoot(vector3f.x(), vector3f.y(), vector3f.z(), speed, inaccuracy);
        return projectile;
    }

    // Override to change behavior to e.g. extract energy instead of using durability.
    public void onCrossbowShot(Player shooter, InteractionHand hand, ItemStack crossbow, int damage) {

        crossbow.hurtAndBreak(damage, shooter, (entity) -> entity.broadcastBreakEvent(hand));

        if (shooter instanceof ServerPlayer) {
            if (!shooter.level.isClientSide()) {
                CriteriaTriggers.SHOT_CROSSBOW.trigger((ServerPlayer) shooter, crossbow);
            }
            shooter.awardStat(Stats.ITEM_USED.get(crossbow.getItem()));
        }
    }
    // endregion

    // region DISPLAY
    protected Supplier<CreativeModeTab> displayGroup;
    protected Supplier<Boolean> showInGroups = TRUE;
    protected String modId = "";

    @Override
    public CrossbowItemCoFH setDisplayGroup(Supplier<CreativeModeTab> displayGroup) {

        this.displayGroup = displayGroup;
        return this;
    }

    @Override
    public CrossbowItemCoFH setModId(String modId) {

        this.modId = modId;
        return this;
    }

    @Override
    public CrossbowItemCoFH setShowInGroups(Supplier<Boolean> showInGroups) {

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
