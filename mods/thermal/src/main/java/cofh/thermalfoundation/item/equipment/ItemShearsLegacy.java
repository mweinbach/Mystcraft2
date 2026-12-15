package cofh.thermalfoundation.item.equipment;

import cofh.lib.item.ShearsItemCoFH;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * CoFH Core 1.12's {@code ItemShearsCore}: shears of a tool material (durability {@code maxUses - 12}, the material's
 * enchantability, enchantable at the table like vanilla shears, repaired with the material's ingot).
 * <p>
 * Port: 1.12 Forge sheared any {@code IShearable} entity with any {@code ItemShears}; vanilla 1.19.2 shears sheep,
 * Mooshrooms and Snow Golems only with {@code minecraft:shears}. These shears shear every {@link Shearable} entity from
 * {@link #interactLivingEntity}, which vanilla calls when the entity itself did not act on the item. Block drops that
 * need shears (leaves, grass, vines, cobwebs...) come from {@code cofh.core.mixin.BlockGetDropsMixin}.
 */
public class ItemShearsLegacy extends ShearsItemCoFH {

    protected final String descriptionId;
    protected final TagKey<Item> repair;

    public ItemShearsLegacy(Tier tier, Properties builder, String descriptionId, TagKey<Item> repair) {

        super(tier, builder.durability(tier.getUses() - 12));
        this.descriptionId = descriptionId;
        this.repair = repair;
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
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        return enchantment.category.canEnchant(this) || enchantment.canEnchant(new ItemStack(Items.SHEARS));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {

        if (entity instanceof Shearable shearable) {
            if (!shearable.readyForShearing()) {
                return InteractionResult.PASS;
            }
            if (!entity.level.isClientSide) {
                shearable.shear(SoundSource.PLAYERS);
                entity.gameEvent(GameEvent.SHEAR, player);
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            return InteractionResult.sidedSuccess(entity.level.isClientSide);
        }
        return InteractionResult.PASS;
    }

}
