package cofh.gametest;

import cofh.core.compat.rightclickharvest.RightClickHarvestCompat;
import cofh.lib.block.CropBlockPerennial;
import cofh.lib.block.CropBlockTall;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.TOP;

/**
 * Closes gaps left by Team CoFH mods that are not ported as such (see PARITY.md, "Team CoFH mods not ported").
 * <p>
 * Right Click Get Crops: next to Right Click Harvest ({@code -PwithRightClickHarvest}), CoFH crops are harvested
 * through {@code IHarvestable} like Right Click Get Crops did ({@link RightClickHarvestCompat}). Without the mod the
 * handler is called directly.
 */
public class LegacyGapsGameTests implements FabricGameTest {

    private static final RightClickHarvestCompat.Settings NO_HOE = new RightClickHarvestCompat.Settings(false, 0.0F, ConventionalItemTags.HOES);
    private static final RightClickHarvestCompat.Settings HOE = new RightClickHarvestCompat.Settings(true, 1.0F, ConventionalItemTags.HOES);

    // region HELPERS
    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Block block(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.BLOCK.containsKey(key), "Missing block " + id);
        return Registry.BLOCK.get(key);
    }

    /**
     * A survival player in the test area (a mock player is creative).
     */
    static Player player(GameTestHelper helper, BlockPos relative) {

        BlockPos pos = helper.absolutePos(relative);
        Player player = new Player(helper.getLevel(), pos, 0.0F, new GameProfile(UUID.randomUUID(), "legacy_gaps_test"), null) {

            @Override
            public boolean isSpectator() {

                return false;
            }

            @Override
            public boolean isCreative() {

                return false;
            }
        };
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        return player;
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos relative) {

        BlockPos pos = helper.absolutePos(relative);
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private static BlockState mature(Block block) {

        CropBlock crop = (CropBlock) block;
        return crop.getStateForAge(crop.getMaxAge());
    }

    private static void plantTall(GameTestHelper helper, BlockPos bottom, Block block) {

        helper.setBlock(bottom.below(), Blocks.FARMLAND);
        BlockState state = mature(block);
        helper.setBlock(bottom, state.setValue(TOP, false));
        helper.setBlock(bottom.above(), state.setValue(TOP, true));
    }
    // endregion

    // region RIGHT CLICK HARVEST
    @GameTest (template = EMPTY_STRUCTURE)
    public void rightClickHarvestTagsCoversMishandledCoFHCrops(GameTestHelper helper) {

        TagKey<Block> blacklist = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation(RightClickHarvestCompat.ID_RIGHT_CLICK_HARVEST, "radius_harvest_blacklist"));
        for (Block block : Registry.BLOCK) {
            if (block instanceof CropBlockPerennial || block instanceof CropBlockTall) {
                assertTrue(block.builtInRegistryHolder().is(blacklist), Registry.BLOCK.getKey(block) + " (perennial or tall CoFH crop) is missing from " + blacklist.location());
            }
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void rightClickHarvestPerennialKeepsPostHarvestAge(GameTestHelper helper) {

        CropBlockPerennial tomato = (CropBlockPerennial) block("thermal:tomato");
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.FARMLAND);
        helper.setBlock(pos, mature(tomato));
        Player player = player(helper, new BlockPos(1, 2, 2));
        ItemStack hoe = new ItemStack(Items.IRON_HOE);
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);

        InteractionResult result = RightClickHarvestCompat.onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, pos), HOE);
        assertTrue(result == InteractionResult.SUCCESS, "A mature tomato with a hoe in hand was not harvested: " + result);
        BlockState after = helper.getBlockState(pos);
        assertTrue(after.is(tomato), "The tomato plant was removed: " + after);
        assertTrue(after.getValue(tomato.getAgeProperty()) == tomato.postHarvestAge, "The tomato went to age " + after.getValue(tomato.getAgeProperty()) + ", not its post-harvest age " + tomato.postHarvestAge);
        assertTrue(hoe.getDamageValue() == 1, "The required hoe lost " + hoe.getDamageValue() + " durability, not 1");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void rightClickHarvestRespectsRequireHoe(GameTestHelper helper) {

        Block tomato = block("thermal:tomato");
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.FARMLAND);
        helper.setBlock(pos, mature(tomato));
        Player player = player(helper, new BlockPos(1, 2, 2));

        InteractionResult result = RightClickHarvestCompat.onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, pos), HOE);
        assertTrue(result == InteractionResult.PASS, "requireHoe: an empty hand harvested: " + result);
        assertTrue(helper.getBlockState(pos).equals(mature(tomato)), "requireHoe: the tomato changed without a hoe");
        result = RightClickHarvestCompat.onUseBlock(player, helper.getLevel(), InteractionHand.OFF_HAND, hit(helper, pos), NO_HOE);
        assertTrue(result == InteractionResult.PASS, "The off hand harvested: " + result);
        result = RightClickHarvestCompat.onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, pos), NO_HOE);
        assertTrue(result == InteractionResult.SUCCESS, "Without requireHoe an empty hand did not harvest: " + result);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void rightClickHarvestCornHarvestsBothHalves(GameTestHelper helper) {

        Block corn = block("thermal:corn");
        BlockPos bottom = new BlockPos(1, 2, 1);
        plantTall(helper, bottom, corn);
        Player player = player(helper, new BlockPos(1, 2, 2));

        InteractionResult result = RightClickHarvestCompat.onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, bottom.above()), NO_HOE);
        assertTrue(result == InteractionResult.SUCCESS, "Clicking the top of mature corn did not harvest: " + result);
        assertTrue(helper.getBlockState(bottom.above()).isAir(), "The top half of the corn was left: " + helper.getBlockState(bottom.above()));
        BlockState lower = helper.getBlockState(bottom);
        assertTrue(lower.isAir() || lower.is(corn) && !lower.getValue(TOP) && lower.getValue(((CropBlock) corn).getAgeProperty()) == 0,
                "The corn's bottom half was not replanted as one young plant: " + lower);
        helper.succeed();
    }

    /**
     * With Right Click Harvest installed: the real {@link UseBlockCallback} chain (Thermal's phase, then Right Click
     * Harvest) harvests a tomato to its post-harvest age, and Right Click Harvest's radius harvest around a vanilla
     * crop skips the blacklisted CoFH crop. Without it, checks that nothing was registered.
     */
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void rightClickHarvestInstalledUsesHarvestable(GameTestHelper helper) {

        if (!FabricLoader.getInstance().isModLoaded(RightClickHarvestCompat.ID_RIGHT_CLICK_HARVEST)) {
            assertTrue(!RightClickHarvestCompat.isRegistered(), "The Right Click Harvest handler registered without the mod");
            helper.succeed();
            return;
        }
        assertTrue(RightClickHarvestCompat.isRegistered(), "The Right Click Harvest handler is not registered");
        RightClickHarvestCompat.Settings settings = RightClickHarvestCompat.Settings.read();
        assertTrue(settings.requireHoe(), "Right Click Harvest's requireHoe (default true) was not read: " + settings);
        assertTrue(settings.hungerModifier() == 1.0F, "Right Click Harvest's hunger level (default NORMAL) was not read: " + settings);

        CropBlockPerennial tomato = (CropBlockPerennial) block("thermal:tomato");
        BlockPos tomatoPos = new BlockPos(1, 2, 1);
        helper.setBlock(tomatoPos.below(), Blocks.FARMLAND);
        helper.setBlock(tomatoPos, mature(tomato));
        Player player = player(helper, new BlockPos(1, 2, 4));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, tomatoPos));
        assertTrue(result.consumesAction(), "Using a hoe on a mature tomato did nothing: " + result);
        BlockState after = helper.getBlockState(tomatoPos);
        assertTrue(after.is(tomato) && after.getValue(tomato.getAgeProperty()) == tomato.postHarvestAge, "Right Click Harvest reset the tomato instead of Thermal's harvest: " + after);

        // Radius harvest (golden hoe: 3x3) around a vanilla wheat crop next to a mature tomato.
        BlockPos wheatPos = new BlockPos(2, 2, 1);
        BlockPos otherWheat = new BlockPos(3, 2, 1);
        helper.setBlock(tomatoPos, mature(tomato));
        for (BlockPos pos : new BlockPos[]{wheatPos, otherWheat}) {
            helper.setBlock(pos.below(), Blocks.FARMLAND);
            helper.setBlock(pos, mature(Blocks.WHEAT));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_HOE));
        result = UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit(helper, wheatPos));
        assertTrue(result.consumesAction(), "Right Click Harvest did not harvest mature wheat: " + result);
        assertTrue(helper.getBlockState(wheatPos).equals(Blocks.WHEAT.defaultBlockState()), "The clicked wheat was not replanted: " + helper.getBlockState(wheatPos));
        assertTrue(helper.getBlockState(otherWheat).equals(Blocks.WHEAT.defaultBlockState()), "Right Click Harvest's radius harvest did not run: " + helper.getBlockState(otherWheat));
        assertTrue(helper.getBlockState(tomatoPos).equals(mature(tomato)), "Right Click Harvest's radius harvest touched the blacklisted tomato: " + helper.getBlockState(tomatoPos));
        helper.succeed();
    }
    // endregion

}
