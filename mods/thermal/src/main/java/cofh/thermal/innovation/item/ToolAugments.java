package cofh.thermal.innovation.item;

import cofh.core.item.IAugmentableItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ObjIntConsumer;

import static cofh.core.util.helpers.AugmentableHelper.getPropertyWithDefault;

/**
 * Thermal Innovation 1.12's Smelting and Insight enchantments for the Fluxbore (CoFH Core 1.12's
 * {@code EnchantmentSmelting} / {@code EnchantmentInsight}, which the 1.12 Fluxbore accepted), as Fluxbore augments of
 * a "Tool" augment type (1.19 has neither enchantment):
 * <ul>
 *     <li>Smelting Augment ({@code thermal:tool_smelting_augment}, one per tool): blocks the Fluxbore harvests drop
 *     their furnace results instead (CoFH Core 1.12 {@code handleHarvestDropsEvent}; not with Silk Touch).</li>
 *     <li>Insight Augment ({@code thermal:tool_insight_augment}, stacks; each is one Insight level, at most
 *     {@link #MAX_INSIGHT}): blocks that drop experience drop {@code level + rand(0..3 * level)} more
 *     ({@code handleBreakEvent}), and a mob killed with the Fluxbore drops as much more ({@code handleLivingDeathEvent}).</li>
 * </ul>
 * Applied from {@code cofh.thermal.core.mixin.ToolAugmentBlockMixin} and {@code ToolAugmentLivingEntityMixin}.
 */
public final class ToolAugments {

    public static final String TAG_AUGMENT_TYPE_TOOL = "Tool";
    public static final String TAG_AUGMENT_TOOL_SMELTING = "ToolSmelting";
    public static final String TAG_AUGMENT_TOOL_INSIGHT = "ToolInsight";

    public static final String ID_TOOL_SMELTING_AUGMENT = "tool_smelting_augment";
    public static final String ID_TOOL_INSIGHT_AUGMENT = "tool_insight_augment";

    /**
     * CoFH Core 1.12 clamped Insight at twice its maximum enchantment level (3).
     */
    public static final int MAX_INSIGHT = 6;

    /**
     * Test seam: observers told the final experience of every block ({@link net.minecraft.core.BlockPos}) and kill
     * ({@link net.minecraft.world.entity.LivingEntity}) the augment hooks see. Empty in normal play.
     */
    public static final List<ObjIntConsumer<Object>> EXPERIENCE_OBSERVERS = new CopyOnWriteArrayList<>();

    public static int observe(Object context, int experience) {

        for (ObjIntConsumer<Object> observer : EXPERIENCE_OBSERVERS) {
            observer.accept(context, experience);
        }
        return experience;
    }

    private ToolAugments() {

    }

    private static float property(ItemStack tool, String key) {

        if (tool.isEmpty() || !(tool.getItem() instanceof IAugmentableItem) || !(tool.getItem() instanceof RFDrillItem)) {
            return 0.0F;
        }
        return getPropertyWithDefault(tool, key, 0.0F);
    }

    public static boolean hasSmelting(ItemStack tool) {

        return property(tool, TAG_AUGMENT_TOOL_SMELTING) > 0.0F;
    }

    public static int getInsight(ItemStack tool) {

        return Math.min(MAX_INSIGHT, (int) property(tool, TAG_AUGMENT_TOOL_INSIGHT));
    }

    /**
     * The drops of a block harvested with {@code tool}, smelted if it carries the Smelting Augment.
     */
    public static List<ItemStack> smeltDrops(List<ItemStack> drops, ServerLevel level, ItemStack tool) {

        if (drops.isEmpty() || !hasSmelting(tool) || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) {
            return drops;
        }
        List<ItemStack> smelted = new ArrayList<>(drops.size());
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                smelted.add(drop);
                continue;
            }
            ItemStack result = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(drop), level)
                    .map(recipe -> recipe.getResultItem().copy())
                    .filter(stack -> !stack.isEmpty())
                    .orElse(ItemStack.EMPTY);
            if (result.isEmpty()) {
                smelted.add(drop);
            } else {
                result.setCount(Math.min(result.getMaxStackSize(), result.getCount() * drop.getCount()));
                smelted.add(result);
            }
        }
        return smelted;
    }

    /**
     * The experience a block broken by {@code player} drops, with the held Fluxbore's Insight bonus.
     */
    public static int blockExperience(@Nullable Player player, int experience, RandomSource random) {

        if (player == null || experience <= 0) {
            return experience;
        }
        return experience + insightBonus(player.getMainHandItem(), random);
    }

    /**
     * The extra experience 1.12 Insight gave for a block or a kill.
     */
    public static int insightBonus(ItemStack tool, RandomSource random) {

        int insight = getInsight(tool);
        return insight > 0 ? insight + random.nextInt(1 + insight * 3) : 0;
    }

}
