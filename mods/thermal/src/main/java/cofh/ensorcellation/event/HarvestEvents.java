package cofh.ensorcellation.event;

import cofh.ensorcellation.enchantment.ProspectingEnchantment;
import cofh.thermal.core.init.TCoreRecipeTypes;
import cofh.thermal.innovation.item.ToolAugments;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.core.util.references.EnsorcIDs.*;
import static cofh.lib.util.Utils.getEnchantment;
import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;

/**
 * Port (finished by the port): the drops of a block harvested with a tool, where CoFH Core 1.12 ran its
 * {@code handleHarvestDropsEvent} (Forge's {@code HarvestDropsEvent}). Called once per harvest from
 * {@code cofh.thermal.core.mixin.ToolAugmentBlockMixin}, on the list {@code Block#dropResources} gets from the loot
 * table, in 1.12's order:
 * <ol>
 *     <li>Smashing replaces an ore's drops with its Pulverizer primary output.</li>
 *     <li>Smelting smelts every drop once, if the tool has the Smelting enchantment <em>or</em> the Fluxbore's Smelting
 *     Augment ({@link ToolAugments}); both together still smelt once (cobblestone becomes stone, not smooth stone).</li>
 *     <li>Prospecting may add one find from its loot table when natural stone is mined.</li>
 * </ol>
 * Nothing happens with Silk Touch, as in 1.12.
 */
public final class HarvestEvents {

    public static final TagKey<Block> FORGE_ORES = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation("forge", "ores"));
    public static final TagKey<Block> C_ORES = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation("c", "ores"));

    private HarvestEvents() {

    }

    private static int level(String id, ItemStack tool) {

        Enchantment enchantment = getEnchantment(ID_ENSORCELLATION, id);
        return enchantment == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(enchantment, tool);
    }

    public static boolean smelts(ItemStack tool) {

        return level(ID_SMELTING, tool) > 0 || ToolAugments.hasSmelting(tool);
    }

    public static List<ItemStack> handleHarvestDrops(List<ItemStack> drops, BlockState state, ServerLevel level, BlockPos pos, @Nullable Entity breaker, ItemStack tool) {

        if (tool == null || tool.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) {
            return drops;
        }
        List<ItemStack> result = drops;
        if (level(ID_SMASHING, tool) > 0) {
            result = smash(result, state, level);
        }
        if (smelts(tool)) {
            result = smelt(result, level);
        }
        int prospecting = level(ID_PROSPECTING, tool);
        if (prospecting > 0) {
            result = prospect(result, state, level, pos, breaker, tool, prospecting);
        }
        return result;
    }

    // region SMASHING
    public static boolean isOre(BlockState state) {

        return state.is(C_ORES) || state.is(FORGE_ORES);
    }

    /**
     * The drops of a smashed ore: its Pulverizer recipe's primary output, at that output's chance; unchanged if the
     * block is not an ore or the Pulverizer cannot process it.
     */
    public static List<ItemStack> smash(List<ItemStack> drops, BlockState state, ServerLevel level) {

        if (!isOre(state) || state.getBlock().asItem() == net.minecraft.world.item.Items.AIR) {
            return drops;
        }
        ItemStack ore = new ItemStack(state.getBlock());
        for (ThermalRecipe recipe : level.getRecipeManager().getAllRecipesFor(TCoreRecipeTypes.PULVERIZER_RECIPE.get())) {
            if (recipe.getInputItems().size() != 1 || recipe.getOutputItems().isEmpty() || !recipe.getInputItems().get(0).test(ore)) {
                continue;
            }
            ItemStack output = recipe.getOutputItems().get(0);
            float chance = recipe.getOutputItemChances().isEmpty() ? 1.0F : recipe.getOutputItemChances().get(0);
            int count = rollCount(output.getCount(), chance, level.random);
            if (count <= 0) {
                return new ArrayList<>();
            }
            List<ItemStack> smashed = new ArrayList<>();
            int max = output.getMaxStackSize();
            while (count > 0) {
                ItemStack stack = output.copy();
                stack.setCount(Math.min(max, count));
                count -= stack.getCount();
                smashed.add(stack);
            }
            return smashed;
        }
        return drops;
    }

    /**
     * Thermal's machine chance rule: a chance above 1 gives its whole part, plus one more with the fractional part's
     * probability.
     */
    public static int rollCount(int count, float chance, RandomSource random) {

        if (chance <= 0.0F) {
            return count;
        }
        int whole = (int) chance;
        float fraction = chance - whole;
        int multiplier = whole + (random.nextFloat() < fraction ? 1 : 0);
        return count * multiplier;
    }
    // endregion

    // region SMELTING
    /**
     * Each drop replaced by its furnace result (count times the drop's count), once.
     */
    public static List<ItemStack> smelt(List<ItemStack> drops, ServerLevel level) {

        if (drops.isEmpty()) {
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
    // endregion

    // region PROSPECTING
    public static boolean isProspectable(BlockState state) {

        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER);
    }

    public static List<ItemStack> prospect(List<ItemStack> drops, BlockState state, ServerLevel level, BlockPos pos, @Nullable Entity breaker, ItemStack tool, int encLevel) {

        if (!isProspectable(state) || level.random.nextInt(100) >= ProspectingEnchantment.chance * encLevel) {
            return drops;
        }
        List<ItemStack> result = new ArrayList<>(drops);
        result.addAll(rollProspecting(state, level, pos, breaker, tool));
        return result;
    }

    /**
     * One roll of Prospecting's loot table for the mined stone (the nether table for nether stone).
     */
    public static List<ItemStack> rollProspecting(BlockState state, ServerLevel level, BlockPos pos, @Nullable Entity breaker, ItemStack tool) {

        ResourceLocation id = state.is(BlockTags.BASE_STONE_NETHER) ? ProspectingEnchantment.LOOT_NETHER : ProspectingEnchantment.LOOT_OVERWORLD;
        LootTable table = level.getServer().getLootTables().get(id);
        LootContext.Builder builder = new LootContext.Builder(level)
                .withRandom(level.random)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.TOOL, tool)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, breaker);
        return table.getRandomItems(builder.create(LootContextParamSets.BLOCK));
    }
    // endregion

}
