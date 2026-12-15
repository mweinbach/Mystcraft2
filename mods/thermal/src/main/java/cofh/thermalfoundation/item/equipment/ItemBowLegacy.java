package cofh.thermalfoundation.item.equipment;

import cofh.core.item.BowItemCoFH;
import cofh.core.util.ProxyUtils;
import cofh.lib.api.item.IFOVUpdateItem;
import cofh.lib.util.helpers.MathHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

/**
 * CoFH Core 1.12's {@code ItemBowCore}: a reinforced bow of a tool material (durability {@code maxUses + 325}, the
 * material's enchantability, repaired with the material's ingot). Arrows fly {@code 1 + arrowSpeed} times as fast and
 * hit {@code 1 + arrowDamage} times as hard; drawing it zooms in by {@code zoom} (1.12's IFOVUpdateItem).
 * <p>
 * Port: the shot goes through CoFH Core's archery ({@code ArcheryHelper#fireArrow}, which 1.12's bow duplicated), so the
 * bows also draw CoFH ammo such as Archer's Paradox quivers and take Ensorcellation's bow enchantments.
 */
public class ItemBowLegacy extends BowItemCoFH implements IFOVUpdateItem {

    protected final String descriptionId;
    protected final TagKey<Item> repair;
    protected final float zoom;

    public ItemBowLegacy(Tier tier, Properties builder, float arrowDamage, float arrowSpeed, float zoom, String descriptionId, TagKey<Item> repair) {

        super(builder.durability(tier.getUses() + 325));
        setParams(tier.getEnchantmentValue(), 1.0F, 1.0F + arrowDamage, 1.0F + arrowSpeed);
        this.descriptionId = descriptionId;
        this.repair = repair;
        this.zoom = zoom;
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("pull"), (stack, world, entity, seed) -> entity == null || entity.getUseItem() != stack ? 0.0F : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
        ProxyUtils.registerItemModelProperty(this, new ResourceLocation("pulling"), (stack, world, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
    }

    @Override
    public String getDescriptionId() {

        return descriptionId;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {

        return repairCandidate.is(repair);
    }

    public float getZoom() {

        return zoom;
    }

    // region IFOVUpdateItem
    @Override
    public float getFOVMod(ItemStack stack, Player player) {

        float progress = MathHelper.clamp((stack.getUseDuration() - player.getUseItemRemainingTicks()) / 20.0F, 0.0F, 1.0F);
        return progress * progress * zoom;
    }
    // endregion
}
