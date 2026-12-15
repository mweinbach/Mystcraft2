package cofh.thermalfoundation.item.equipment;

import cofh.core.util.ProxyUtils;
import cofh.lib.item.FishingRodItemCoFH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

/**
 * CoFH Core 1.12's {@code ItemFishingRodCore}: a fishing rod of a tool material (durability {@code maxUses + 5}, the
 * material's enchantability, Luck of the Sea {@code + harvestLevel / 2}, Lure {@code + efficiency / 3}, repaired with
 * the material's ingot, a {@code cast} model while the hook is out).
 */
public class ItemFishingRodLegacy extends FishingRodItemCoFH {

    protected final String descriptionId;
    protected final TagKey<Item> repair;

    public ItemFishingRodLegacy(Tier tier, Properties builder, String descriptionId, TagKey<Item> repair) {

        super(tier, builder.durability(tier.getUses() + 5));
        this.descriptionId = descriptionId;
        this.repair = repair;
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("cast"), (stack, world, entity, seed) -> entity instanceof Player player && player.fishing != null && (player.getMainHandItem() == stack || player.getOffhandItem() == stack) ? 1.0F : 0.0F);
    }

    public int getLuckModifier() {

        return luckModifier;
    }

    public int getSpeedModifier() {

        return speedModifier;
    }

    @Override
    public String getDescriptionId() {

        return descriptionId;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {

        return repairCandidate.is(repair);
    }

}
