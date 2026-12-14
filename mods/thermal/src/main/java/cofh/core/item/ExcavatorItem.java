package cofh.core.item;

import cofh.core.util.helpers.AreaEffectHelper;
import cofh.lib.api.item.IAreaEffectItem;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import cofh.lib.item.ShovelItemCoFH;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

import static cofh.core.util.references.EnsorcIDs.ID_EXCAVATING;
import static cofh.lib.util.Utils.getEnchantment;
import static cofh.lib.util.Utils.getItemEnchantmentLevel;
import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;


public class ExcavatorItem extends ShovelItemCoFH implements IAreaEffectItem {

    private static final float DEFAULT_ATTACK_DAMAGE = 2.0F;
    private static final float DEFAULT_ATTACK_SPEED = -3.2F;
    private static final int DEFAULT_BASE_AREA = 1;

    private final int radius;

    public ExcavatorItem(Tier tier, float attackDamageIn, float attackSpeedIn, int radius, Properties builder) {

        super(tier, attackDamageIn, attackSpeedIn, builder.durability(tier.getUses() * 4));
        this.radius = radius;
    }

    public ExcavatorItem(Tier tier, float attackDamageIn, float attackSpeedIn, Properties builder) {

        this(tier, attackDamageIn, attackSpeedIn, DEFAULT_BASE_AREA, builder);
    }

    public ExcavatorItem(Tier tier, float attackDamageIn, Properties builder) {

        this(tier, attackDamageIn, DEFAULT_ATTACK_SPEED, DEFAULT_BASE_AREA, builder);
    }

    public ExcavatorItem(Tier tier, Properties builder) {

        this(tier, DEFAULT_ATTACK_DAMAGE, DEFAULT_ATTACK_SPEED, DEFAULT_BASE_AREA, builder);
    }

    // Port: upstream attached an AreaEffectMiningItemWrapper capability; the item implements IAreaEffectItem.
    @Override
    public ImmutableList<BlockPos> getAreaEffectBlocks(ItemStack stack, BlockPos pos, Player player) {

        return AreaEffectHelper.getBreakableBlocksRadius(stack, pos, player, radius + getItemEnchantmentLevel(getEnchantment(ID_ENSORCELLATION, ID_EXCAVATING), stack));
    }

}
