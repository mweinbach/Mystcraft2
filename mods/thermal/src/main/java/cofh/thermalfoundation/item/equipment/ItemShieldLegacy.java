package cofh.thermalfoundation.item.equipment;

import cofh.core.util.ProxyUtils;
import cofh.lib.api.item.IShieldItem;
import cofh.lib.item.ShieldItemCoFH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

/**
 * CoFH Core 1.12's {@code ItemShieldCore}: a shield of a tool material (durability {@code maxUses + 275}, the
 * material's enchantability, repaired with the material's ingot, 1.12's 3D shield model with a {@code blocking}
 * override).
 * <p>
 * Port: 1.12 Forge damaged any {@code isShield} item that blocked a hit of 3 or more; vanilla 1.19.2 damages only
 * {@code minecraft:shield}. As a CoFH {@link IShieldItem} this shield takes that damage itself when it blocks for a player
 * ({@link #onBlock}, from CoFH's {@code ShieldBlockCallback}), with vanilla's amount, stat and break sound.
 */
public class ItemShieldLegacy extends ShieldItemCoFH implements IShieldItem {

    protected final String descriptionId;
    protected final TagKey<Item> repair;

    public ItemShieldLegacy(Tier tier, Properties builder, String descriptionId, TagKey<Item> repair) {

        super(builder.durability(tier.getUses() + 275));
        this.descriptionId = descriptionId;
        this.repair = repair;
        setEnchantability(tier.getEnchantmentValue());
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("blocking"), (stack, world, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
    }

    @Override
    public String getDescriptionId() {

        return descriptionId;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {

        return repairCandidate.is(repair);
    }

    @Override
    public float onBlock(ItemStack stack, LivingEntity entity, DamageSource source, float amount) {

        if (entity instanceof Player player && !player.level.isClientSide) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (amount >= 3.0F) {
                InteractionHand hand = player.getUsedItemHand();
                stack.hurtAndBreak(1 + Mth.floor(amount), player, p -> p.broadcastBreakEvent(hand));
                if (stack.isEmpty()) {
                    player.setItemSlot(hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    player.stopUsingItem();
                    player.playSound(SoundEvents.SHIELD_BREAK, 0.8F, 0.8F + player.level.random.nextFloat() * 0.4F);
                }
            }
        }
        return amount;
    }

}
