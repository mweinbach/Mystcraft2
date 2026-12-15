package cofh.gametest;

import cofh.core.compat.rightclickharvest.RightClickHarvestCompat;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.tags.BlockTags;
import cofh.thermal.core.block.ChargedSoilBlock;
import cofh.core.item.IMultiModeItem;
import cofh.lib.api.item.IAreaEffectItem;
import cofh.core.item.IAugmentableItem;
import cofh.lib.api.item.IEnergyContainerItem;
import cofh.thermal.innovation.item.AreaToolModes;
import cofh.thermal.innovation.item.ExcavationBeamItem;
import cofh.thermal.innovation.item.RFPumpItem;
import cofh.core.reach.ReachHelper;
import cofh.lib.util.raytracer.RayTracer;
import net.minecraft.world.entity.EquipmentSlot;
import cofh.thermal.cultivation.item.HarvestScytheItem;
import cofh.thermal.cultivation.item.SeedBagItem;
import cofh.thermal.core.item.SatchelItem;
import cofh.lib.inventory.SimpleItemInv;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import cofh.thermal.innovation.item.ToolAugments;
import cofh.core.util.helpers.AugmentDataHelper;
import cofh.ensorcellation.event.CommonEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import java.util.ArrayList;
import java.util.List;
import cofh.lib.block.CropBlockPerennial;
import cofh.lib.block.CropBlockTall;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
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
import java.util.function.ObjIntConsumer;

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
    /**
     * Puts {@code stack} in the main hand and swaps the attribute modifiers, as {@code LivingEntity#collectEquipmentChanges}
     * does on the holder's next server tick. Test players are never ticked, so without this an item's modifiers (the
     * Excavation Beam's Reach Entity Attributes reach) would never apply.
     */
    static void holdInMainHand(Player player, ItemStack stack) {

        ItemStack old = player.getMainHandItem();
        if (!old.isEmpty()) {
            player.getAttributes().removeAttributeModifiers(old.getAttributeModifiers(EquipmentSlot.MAINHAND));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        if (!stack.isEmpty()) {
            player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(EquipmentSlot.MAINHAND));
        }
    }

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

    // region CAPABLE CAULDRONS / COMPOSTERS
    private static final BlockPos DISPENSER = new BlockPos(1, 2, 1);
    private static final BlockPos TARGET = new BlockPos(2, 2, 1);

    /**
     * A dispenser at {@link #DISPENSER} facing east (towards {@link #TARGET}) holding {@code contents}, fired by a
     * redstone block placed behind it.
     */
    private static DispenserBlockEntity fireDispenser(GameTestHelper helper, ItemStack... contents) {

        helper.setBlock(DISPENSER, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(DISPENSER);
        for (int i = 0; i < contents.length; ++i) {
            dispenser.setItem(i, contents[i]);
        }
        helper.setBlock(DISPENSER.west(), Blocks.REDSTONE_BLOCK);
        return dispenser;
    }

    private static int count(DispenserBlockEntity dispenser, Item item) {

        int count = 0;
        for (int i = 0; i < dispenser.getContainerSize(); ++i) {
            if (dispenser.getItem(i).is(item)) {
                count += dispenser.getItem(i).getCount();
            }
        }
        return count;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserFillsBucketFromFullCauldron(GameTestHelper helper) {

        helper.setBlock(TARGET, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        DispenserBlockEntity dispenser = fireDispenser(helper, new ItemStack(Items.BUCKET, 2));
        helper.runAfterDelay(8, () -> {
            assertTrue(helper.getBlockState(TARGET).is(Blocks.CAULDRON), "The full water cauldron was not emptied: " + helper.getBlockState(TARGET));
            assertTrue(count(dispenser, Items.WATER_BUCKET) == 1 && count(dispenser, Items.BUCKET) == 1, "The dispenser should hold 1 water bucket and 1 bucket");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserEmptiesBucketIntoCauldron(GameTestHelper helper) {

        helper.setBlock(TARGET, Blocks.CAULDRON);
        DispenserBlockEntity dispenser = fireDispenser(helper, new ItemStack(Items.LAVA_BUCKET));
        helper.runAfterDelay(8, () -> {
            assertTrue(helper.getBlockState(TARGET).is(Blocks.LAVA_CAULDRON), "The lava bucket was not emptied into the cauldron: " + helper.getBlockState(TARGET));
            assertTrue(count(dispenser, Items.BUCKET) == 1 && count(dispenser, Items.LAVA_BUCKET) == 0, "The dispenser should hold the empty bucket");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserLeavesPartialCauldron(GameTestHelper helper) {

        BlockState partial = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1);
        helper.setBlock(TARGET, partial);
        fireDispenser(helper, new ItemStack(Items.WATER_BUCKET));
        helper.runAfterDelay(8, () -> {
            assertTrue(helper.getBlockState(TARGET).equals(partial), "Only whole buckets move: the 1/3 cauldron changed to " + helper.getBlockState(TARGET));
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserKeepsVanillaBucketPlacement(GameTestHelper helper) {

        DispenserBlockEntity dispenser = fireDispenser(helper, new ItemStack(Items.WATER_BUCKET));
        helper.runAfterDelay(8, () -> {
            assertTrue(helper.getBlockState(TARGET).getFluidState().isSource(), "Without a cauldron the dispenser no longer places water: " + helper.getBlockState(TARGET));
            assertTrue(count(dispenser, Items.BUCKET) == 1, "Vanilla's placement should leave an empty bucket");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserComposts(GameTestHelper helper) {

        helper.setBlock(TARGET, Blocks.COMPOSTER);
        DispenserBlockEntity dispenser = fireDispenser(helper, new ItemStack(Items.PUMPKIN_PIE, 2));
        helper.runAfterDelay(8, () -> {
            assertTrue(helper.getBlockState(TARGET).getValue(ComposterBlock.LEVEL) == 1, "A pumpkin pie (100 %) did not raise the composter to level 1: " + helper.getBlockState(TARGET));
            assertTrue(count(dispenser, Items.PUMPKIN_PIE) == 1, "The dispenser should have used one pie");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableDispenserKeepsItemForFullComposter(GameTestHelper helper) {

        BlockState full = Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 7);
        helper.setBlock(TARGET, full);
        DispenserBlockEntity dispenser = fireDispenser(helper, new ItemStack(Items.PUMPKIN_PIE));
        helper.runAfterDelay(8, () -> {
            assertTrue(count(dispenser, Items.PUMPKIN_PIE) == 1, "A full composter should leave the pie in the dispenser");
            assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(DISPENSER)).inflate(3)).isEmpty(), "The pie was thrown out");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void capableComposterSidesGiveBoneMeal(GameTestHelper helper) {

        BlockPos pos = helper.absolutePos(TARGET);
        helper.setBlock(TARGET, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, ComposterBlock.READY));
        Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.NORTH);
        Storage<ItemVariant> bottom = ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.DOWN);
        Storage<ItemVariant> top = ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.UP);
        assertTrue(side != null && side == bottom, "A composter side should expose Fabric's bottom (bone meal) storage");
        try (Transaction transaction = Transaction.openOuter()) {
            assertTrue(top.extract(ItemVariant.of(Items.BONE_MEAL), 1, transaction) == 0, "Fabric's top storage changed: bone meal came out of the top");
        }
        try (Transaction transaction = Transaction.openOuter()) {
            assertTrue(side.extract(ItemVariant.of(Items.BONE_MEAL), 1, transaction) == 1, "No bone meal from the composter's side");
            transaction.commit();
        }
        assertTrue(helper.getBlockState(TARGET).getValue(ComposterBlock.LEVEL) == 0, "Taking the bone meal did not empty the composter");
        helper.succeed();
    }
    // endregion

    // region FLUXBORE / FLUXSAW 1.12 MODES
    private static Item item(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.ITEM.containsKey(key), "Missing item " + id);
        return Registry.ITEM.get(key);
    }

    /**
     * A charged tool, with {@code radiusAugments} Area (Radius) augments installed.
     */
    private static ItemStack chargedTool(String id, int radiusAugments) {

        ItemStack stack = new ItemStack(item(id));
        List<ItemStack> augments = new ArrayList<>();
        for (int i = 0; i < radiusAugments; ++i) {
            augments.add(new ItemStack(item("thermal:area_radius_augment")));
        }
        ((IAugmentableItem) stack.getItem()).updateAugmentState(stack, augments);
        IEnergyContainerItem energy = (IEnergyContainerItem) stack.getItem();
        // Item transfer is rate limited: charge until full.
        while (energy.receiveEnergy(stack, energy.getMaxEnergyStored(stack), false) > 0) {
            // charging
        }
        return stack;
    }

    /**
     * Fills a 3x3x3 cube at x 0..2, y 1..3, z 2..4 with {@code block}, and returns a survival player at (1, 1, 0)
     * looking south, straight at the middle of its near face, (1, 2, 2).
     */
    private static Player facingCube(GameTestHelper helper, Block block, ItemStack held) {

        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 2, 2, 3, 4)) {
            helper.setBlock(pos, block);
        }
        Player player = player(helper, new BlockPos(1, 1, 0));
        BlockPos feet = helper.absolutePos(new BlockPos(1, 1, 0));
        player.moveTo(feet.getX() + 0.5, feet.getY() + 0.5 - player.getEyeHeight() + 1.0, feet.getZ() + 0.5, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    private static void assertArea(GameTestHelper helper, List<BlockPos> area, List<BlockPos> expectedRelative, String what) {

        List<BlockPos> expected = expectedRelative.stream().map(helper::absolutePos).toList();
        assertTrue(area.size() == expected.size() && area.containsAll(expected), what + ": expected " + expected + ", got " + area);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxboreModeCycleKeepsModernModesAndAddsLegacy(GameTestHelper helper) {

        ItemStack drill = chargedTool("thermal:flux_drill", 0);
        IMultiModeItem modes = (IMultiModeItem) drill.getItem();
        assertTrue(modes.getNumModes(drill) == 2, "Without augments the Fluxbore should have Single + Tunnel 1x2, not " + modes.getNumModes(drill) + " modes");
        drill = chargedTool("thermal:flux_drill", 1);
        assertTrue(modes.getNumModes(drill) == 4, "With one Area augment: Single, 3x3, Tunnel, 3x3x3, not " + modes.getNumModes(drill) + " modes");
        assertTrue(AreaToolModes.getKind(0, 1) == AreaToolModes.Kind.AREA && AreaToolModes.getKind(1, 1) == AreaToolModes.Kind.AREA, "The modern modes moved");
        assertTrue(AreaToolModes.getKind(2, 1) == AreaToolModes.Kind.TUNNEL && AreaToolModes.getKind(3, 1) == AreaToolModes.Kind.CUBE, "The 1.12 modes are not after the modern ones");
        assertTrue(AreaToolModes.describe(2, 1, false).getString().endsWith("1x2") && AreaToolModes.describe(2, 1, true).getString().endsWith("1x3"), "Tunnel descriptions");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxboreTunnelAndCubeAreas(GameTestHelper helper) {

        ItemStack drill = chargedTool("thermal:flux_drill", 1);
        Player player = facingCube(helper, Blocks.STONE, drill);
        BlockPos hit = helper.absolutePos(new BlockPos(1, 2, 2));
        IAreaEffectItem area = (IAreaEffectItem) drill.getItem();
        IMultiModeItem modes = (IMultiModeItem) drill.getItem();

        modes.setMode(drill, 2);
        assertArea(helper, area.getAreaEffectBlocks(drill, hit, player), List.of(new BlockPos(1, 1, 2)), "Fluxbore tunnel 1x2");
        modes.setMode(drill, 3);
        List<BlockPos> cube = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 2, 2, 3, 4)) {
            if (!pos.equals(new BlockPos(1, 2, 2))) {
                cube.add(pos.immutable());
            }
        }
        assertArea(helper, area.getAreaEffectBlocks(drill, hit, player), cube, "Fluxbore cube 3x3x3");
        modes.setMode(drill, 1);
        assertTrue(area.getAreaEffectBlocks(drill, hit, player).size() == 8, "The modern 3x3 mode changed");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxsawTunnelArea(GameTestHelper helper) {

        ItemStack saw = chargedTool("thermal:flux_saw", 0);
        Player player = facingCube(helper, Blocks.OAK_PLANKS, saw);
        BlockPos hit = helper.absolutePos(new BlockPos(1, 2, 2));
        ((IMultiModeItem) saw.getItem()).setMode(saw, 1);
        assertArea(helper, ((IAreaEffectItem) saw.getItem()).getAreaEffectBlocks(saw, hit, player), List.of(new BlockPos(1, 1, 2), new BlockPos(1, 3, 2)), "Fluxsaw tunnel 1x3");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxsawShearsSheep(GameTestHelper helper) {

        ItemStack saw = chargedTool("thermal:flux_saw", 0);
        IEnergyContainerItem energy = (IEnergyContainerItem) saw.getItem();
        int before = energy.getEnergyStored(saw);
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(1, 2, 1));
        Player player = player(helper, new BlockPos(1, 2, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, saw);

        InteractionResult result = saw.interactLivingEntity(player, sheep, InteractionHand.MAIN_HAND);
        assertTrue(result.consumesAction(), "The Fluxsaw did not shear the sheep: " + result);
        assertTrue(sheep.isSheared(), "The sheep was not sheared");
        assertTrue(energy.getEnergyStored(saw) < before, "Shearing used no energy");
        assertTrue(saw.interactLivingEntity(player, sheep, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "A sheared sheep was sheared again");

        ItemStack empty = new ItemStack(item("thermal:flux_saw"));
        Sheep other = helper.spawn(EntityType.SHEEP, new BlockPos(3, 2, 1));
        assertTrue(empty.interactLivingEntity(player, other, InteractionHand.MAIN_HAND) == InteractionResult.PASS && !other.isSheared(), "An uncharged Fluxsaw sheared");
        helper.succeed();
    }
    // endregion

    // region SMELTING / INSIGHT AUGMENTS
    private static ItemStack drillWith(String augment, int count) {

        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        List<ItemStack> augments = new ArrayList<>();
        for (int i = 0; i < count; ++i) {
            augments.add(new ItemStack(item(augment)));
        }
        ((IAugmentableItem) drill.getItem()).setAugments(drill, augments);
        return drill;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void toolAugmentsRegisterAndFitTheFluxbore(GameTestHelper helper) {

        ItemStack smelting = new ItemStack(item("thermal:" + ToolAugments.ID_TOOL_SMELTING_AUGMENT));
        ItemStack insight = new ItemStack(item("thermal:" + ToolAugments.ID_TOOL_INSIGHT_AUGMENT));
        for (ItemStack augment : List.of(smelting, insight)) {
            assertTrue(ToolAugments.TAG_AUGMENT_TYPE_TOOL.equals(AugmentDataHelper.getAugmentType(augment)), augment + " is not a Tool augment");
            ResourceLocation recipe = new ResourceLocation("thermal", "augments/" + Registry.ITEM.getKey(augment.getItem()).getPath());
            assertTrue(helper.getLevel().getRecipeManager().byKey(recipe).isPresent(), "Missing recipe " + recipe);
        }
        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        IAugmentableItem augmentable = (IAugmentableItem) drill.getItem();
        assertTrue(augmentable.validAugment(drill, smelting, List.of()), "The Fluxbore refuses the Smelting Augment");
        assertTrue(!augmentable.validAugment(drill, smelting, List.of(smelting.copy())), "Two Smelting Augments fit (it should be unique)");
        assertTrue(augmentable.validAugment(drill, insight, List.of(insight.copy())), "Insight Augments should stack");
        ItemStack saw = new ItemStack(item("thermal:flux_saw"));
        assertTrue(!((IAugmentableItem) saw.getItem()).validAugment(saw, smelting, List.of()), "The Fluxsaw accepts the Fluxbore's Smelting Augment");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void smeltingAugmentSmeltsHarvestedDrops(GameTestHelper helper) {

        BlockPos with = new BlockPos(1, 2, 1);
        BlockPos without = new BlockPos(5, 2, 1);
        Player player = player(helper, new BlockPos(3, 2, 3));
        Block.dropResources(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(with), null, player, drillWith("thermal:" + ToolAugments.ID_TOOL_SMELTING_AUGMENT, 1));
        Block.dropResources(Blocks.IRON_ORE.defaultBlockState(), helper.getLevel(), helper.absolutePos(without), null, player, new ItemStack(item("thermal:flux_drill")));
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> smelted = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(with)).inflate(1.5));
            List<ItemEntity> raw = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(without)).inflate(1.5));
            assertTrue(!smelted.isEmpty() && smelted.stream().allMatch(e -> e.getItem().is(Items.IRON_INGOT)), "With the Smelting Augment iron ore should drop iron ingots: " + smelted);
            assertTrue(!raw.isEmpty() && raw.stream().allMatch(e -> e.getItem().is(Items.RAW_IRON)), "Without it iron ore should drop raw iron: " + raw);
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void insightAugmentAddsBlockExperience(GameTestHelper helper) {

        BlockPos ore = new BlockPos(1, 2, 1);
        Player player = player(helper, new BlockPos(1, 2, 3));
        ItemStack drill = drillWith("thermal:" + ToolAugments.ID_TOOL_INSIGHT_AUGMENT, ToolAugments.MAX_INSIGHT);
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        assertTrue(ToolAugments.getInsight(drill) == ToolAugments.MAX_INSIGHT, "Six Insight Augments should give Insight " + ToolAugments.MAX_INSIGHT);
        BlockPos orePos = helper.absolutePos(ore);
        int[] seen = {-1};
        ObjIntConsumer<Object> observer = (context, experience) -> {
            if (orePos.equals(context)) {
                seen[0] = experience;
            }
        };
        Player previous = CommonEvents.BLOCK_BREAKER.get();
        CommonEvents.BLOCK_BREAKER.set(player);
        ToolAugments.EXPERIENCE_OBSERVERS.add(observer);
        try {
            // Lapis ore drops 2-5 experience; Insight 6 adds 6-24.
            Block.dropResources(Blocks.LAPIS_ORE.defaultBlockState(), helper.getLevel(), orePos, null, player, drill);
        } finally {
            CommonEvents.BLOCK_BREAKER.set(previous);
            ToolAugments.EXPERIENCE_OBSERVERS.remove(observer);
        }
        assertTrue(seen[0] >= 2 + 6 && seen[0] <= 5 + 6 + 18, "Lapis ore with Insight 6 dropped " + seen[0] + " experience, not 8-29");
        for (int i = 0; i < 200; ++i) {
            int boosted = ToolAugments.blockExperience(player, 3, helper.getLevel().random);
            assertTrue(boosted >= 3 + 6 && boosted <= 3 + 6 + 18, "Insight 6 turned 3 experience into " + boosted + ", not 9-27");
        }
        assertTrue(ToolAugments.blockExperience(player, 0, helper.getLevel().random) == 0, "Insight added experience to a block that drops none (1.12 did not)");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void insightAugmentAddsKillExperience(GameTestHelper helper) {

        Player player = player(helper, new BlockPos(1, 2, 4));
        player.setItemInHand(InteractionHand.MAIN_HAND, drillWith("thermal:" + ToolAugments.ID_TOOL_INSIGHT_AUGMENT, ToolAugments.MAX_INSIGHT));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        int[] seen = {-1};
        ObjIntConsumer<Object> observer = (context, experience) -> {
            if (context == zombie) {
                seen[0] = experience;
            }
        };
        ToolAugments.EXPERIENCE_OBSERVERS.add(observer);
        zombie.hurt(DamageSource.playerAttack(player), 1000.0F);
        helper.runAfterDelay(30, () -> {
            ToolAugments.EXPERIENCE_OBSERVERS.remove(observer);
            // The amount dropExperience awards: a zombie gives 5, Insight 6 adds 6-24.
            assertTrue(seen[0] >= 11 && seen[0] <= 29, "A zombie killed with an Insight 6 Fluxbore dropped " + seen[0] + " experience, not 11-29");
            helper.succeed();
        });
    }
    // endregion

    // region HARVEST SCYTHE / SEED BAG
    private static ServerPlayer serverPlayer(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "legacy_gaps_server"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 90.0F);
        return player;
    }

    private static void farm(GameTestHelper helper, int radius, BlockState crop) {

        for (BlockPos pos : BlockPos.betweenClosed(2 - radius, 1, 2 - radius, 2 + radius, 1, 2 + radius)) {
            helper.setBlock(pos, Blocks.FARMLAND);
            if (crop != null) {
                helper.setBlock(pos.above(), crop);
            }
        }
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void harvestScytheHarvestsGrownCropsAround(GameTestHelper helper) {

        farm(helper, 1, mature(Blocks.WHEAT));
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.WHEAT.defaultBlockState());
        ItemStack scythe = chargedTool("thermal:harvest_scythe", 0);
        IEnergyContainerItem energy = (IEnergyContainerItem) scythe.getItem();
        int before = energy.getEnergyStored(scythe);
        ServerPlayer player = serverPlayer(helper, new BlockPos(2, 3, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, scythe);

        assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 2, 2))), "The scythe could not harvest wheat");
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 3, 2, 3)) {
            if (pos.getX() == 1 && pos.getZ() == 1) {
                helper.assertBlockPresent(Blocks.WHEAT, pos);
            } else {
                helper.assertBlockPresent(Blocks.AIR, pos);
            }
        }
        int used = before - energy.getEnergyStored(player.getMainHandItem());
        assertTrue(used == 8 * HarvestScytheItem.ENERGY_PER_USE, "Eight crops should cost " + 8 * HarvestScytheItem.ENERGY_PER_USE + " RF, not " + used);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void harvestScytheAreaFollowsAugmentsAndEnergy(GameTestHelper helper) {

        farm(helper, 2, mature(Blocks.WHEAT));
        Player player = player(helper, new BlockPos(2, 3, 2));
        BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
        ItemStack scythe = chargedTool("thermal:harvest_scythe", 1);
        HarvestScytheItem item = (HarvestScytheItem) scythe.getItem();
        assertTrue(item.getNumModes(scythe) == 2, "One Area augment should give two modes, not " + item.getNumModes(scythe));
        item.setMode(scythe, 0);
        assertTrue(item.getAreaEffectBlocks(scythe, center, player).size() == 8, "Mode 0 should harvest 3x3");
        item.setMode(scythe, 1);
        assertTrue(item.getAreaEffectBlocks(scythe, center, player).size() == 24, "Mode 1 should harvest 5x5");
        ItemStack low = new ItemStack(item);
        item.receiveEnergy(low, HarvestScytheItem.ENERGY_PER_USE * 3, false);
        assertTrue(item.getAreaEffectBlocks(low, center, player).size() == 2, "With energy for three crops the scythe should take two more");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void seedBagHoldsOneSeedAndPlantsAnArea(GameTestHelper helper) {

        farm(helper, 1, null);
        ItemStack bag = new ItemStack(item("thermal:seed_bag"));
        SeedBagItem seedBag = (SeedBagItem) bag.getItem();
        assertTrue(SeedBagItem.isSeed(new ItemStack(Items.WHEAT_SEEDS)) && SeedBagItem.isSeed(new ItemStack(Items.CARROT)) && !SeedBagItem.isSeed(new ItemStack(Items.DIRT)), "Seed detection");
        SimpleItemInv inventory = seedBag.getContainerInventory(bag);
        assertTrue(inventory.insertItem(0, new ItemStack(Items.WHEAT_SEEDS, 16), false).isEmpty(), "The bag refused wheat seeds");
        assertTrue(inventory.insertItem(1, new ItemStack(Items.CARROT, 4), false).getCount() == 4, "The bag took a second kind of seed");
        assertTrue(inventory.insertItem(1, new ItemStack(Items.DIRT), false).getCount() == 1, "The bag took dirt");
        inventory.write(seedBag.getOrCreateInvTag(bag));

        Player player = player(helper, new BlockPos(2, 3, 2));
        int planted = seedBag.plant(helper.getLevel(), player, bag, helper.absolutePos(new BlockPos(2, 1, 2)));
        assertTrue(planted == 9, "The bag planted " + planted + " seeds on 3x3 farmland, not 9");
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 3, 2, 3)) {
            helper.assertBlockPresent(Blocks.WHEAT, pos);
        }
        assertTrue(seedBag.getContainerInventory(bag).getStackInSlot(0).getCount() == 7, "Planting nine should leave seven seeds");

        ItemEntity seeds = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.WHEAT_SEEDS, 3));
        ItemEntity carrots = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.CARROT, 3));
        assertTrue(SatchelItem.onItemPickup(player, seeds, bag) && seeds.getItem().isEmpty(), "The bag did not collect its seed");
        assertTrue(!SatchelItem.onItemPickup(player, carrots, bag) && carrots.getItem().getCount() == 3, "The bag collected another seed");
        assertTrue(seedBag.getContainerInventory(bag).getStackInSlot(0).getCount() == 10, "Collected seeds did not land in the bag");
        helper.succeed();
    }
    // endregion

    // region EXCAVATION BEAM
    @GameTest (template = EMPTY_STRUCTURE)
    public void excavationBeamReachesSixteenBlocks(GameTestHelper helper) {

        Player player = player(helper, new BlockPos(1, 1, 0));
        holdInMainHand(player, new ItemStack(item("thermal:excavation_beam")));
        assertTrue(RayTracer.getBlockReachDistance(player) == 4.5D, "An uncharged Excavation Beam extended reach to " + RayTracer.getBlockReachDistance(player));
        ItemStack beam = chargedTool("thermal:excavation_beam", 0);
        holdInMainHand(player, beam);
        if (ReachHelper.usesAttributes()) {
            assertTrue(beam.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(ReachHelper.blockReachAttribute()), "No Reach Entity Attributes reach modifier on the charged beam");
        } else {
            assertTrue(ExcavationBeamItem.getReachBonus(player) == ExcavationBeamItem.BEAM_REACH - ExcavationBeamItem.BASE_REACH, "Beam reach bonus " + ExcavationBeamItem.getReachBonus(player));
        }
        assertTrue(RayTracer.getBlockReachDistance(player) == ExcavationBeamItem.BEAM_REACH, "Charged beam reach is " + RayTracer.getBlockReachDistance(player) + ", not 16");
        // Back to an empty hand: the modifier goes with the beam.
        holdInMainHand(player, ItemStack.EMPTY);
        assertTrue(RayTracer.getBlockReachDistance(player) == 4.5D, "Reach stayed at " + RayTracer.getBlockReachDistance(player) + " after putting the beam away");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void excavationBeamCrossModeFromAfar(GameTestHelper helper) {

        ItemStack beam = chargedTool("thermal:excavation_beam", 0);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 10, 2, 3, 10)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Player player = player(helper, new BlockPos(1, 1, 0));
        BlockPos feet = helper.absolutePos(new BlockPos(1, 1, 0));
        player.moveTo(feet.getX() + 0.5, feet.getY() + 1.5 - player.getEyeHeight(), feet.getZ() + 0.5, 0.0F, 0.0F);
        holdInMainHand(player, beam);
        ExcavationBeamItem item = (ExcavationBeamItem) beam.getItem();
        BlockPos hit = helper.absolutePos(new BlockPos(1, 2, 10));
        assertTrue(item.getNumModes(beam) == 2, "The beam should have Single and Cross");
        assertTrue(item.getAreaEffectBlocks(beam, hit, player).isEmpty(), "Single mode mined an area");
        float single = beam.getDestroySpeed(Blocks.STONE.defaultBlockState());
        item.setMode(beam, 1);
        assertArea(helper, item.getAreaEffectBlocks(beam, hit, player), List.of(new BlockPos(0, 2, 10), new BlockPos(2, 2, 10), new BlockPos(1, 1, 10), new BlockPos(1, 3, 10)), "Cross mode ten blocks away");
        assertTrue(beam.getDestroySpeed(Blocks.STONE.defaultBlockState()) < single, "Cross mode should mine slower (1.12 MODE_EFF)");
        assertTrue(item.validAugment(beam, new ItemStack(item("thermal:" + ToolAugments.ID_TOOL_SMELTING_AUGMENT)), List.of()), "The beam refuses the Smelting Augment (1.12 took Smelting)");
        assertTrue(ExcavationBeamItem.getZoom(player) == 0.0F, "Zoom without use");
        helper.succeed();
    }
    // endregion

    // region FLUX PUMP
    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxPumpPumpsSourcesIntoContainers(GameTestHelper helper) {

        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 2, 1, 2)) {
            helper.setBlock(pos, Blocks.WATER);
        }
        ItemStack pump = chargedTool("thermal:flux_pump", 1);
        RFPumpItem item = (RFPumpItem) pump.getItem();
        IEnergyContainerItem energy = (IEnergyContainerItem) pump.getItem();
        int before = energy.getEnergyStored(pump);
        Player player = player(helper, new BlockPos(1, 3, 1));
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1));

        // No container: nothing is pumped (the pump never voids fluid).
        player.setItemInHand(InteractionHand.MAIN_HAND, pump);
        item.setMode(pump, 1);
        assertTrue(item.pump(helper.getLevel(), player, pump, center, Direction.UP) == 0, "The pump took fluid with nowhere to put it");
        helper.assertBlockPresent(Blocks.WATER, new BlockPos(1, 1, 1));

        // Twelve empty buckets in the off hand take the 3x3 pool.
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BUCKET, 12));
        int pumped = item.pump(helper.getLevel(), player, pump, center, Direction.UP);
        assertTrue(pumped == 9, "Mode 1 (3x3) pumped " + pumped + " sources, not 9");
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 2, 1, 2)) {
            helper.assertBlockNotPresent(Blocks.WATER, pos);
        }
        int water = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.WATER_BUCKET)) {
                water += stack.getCount();
            }
        }
        water += player.getOffhandItem().is(Items.WATER_BUCKET) ? player.getOffhandItem().getCount() : 0;
        assertTrue(water == 9 && player.getOffhandItem().is(Items.BUCKET) && player.getOffhandItem().getCount() == 3, "Expected 9 water buckets and 3 empty buckets left, got " + water + " / " + player.getOffhandItem());
        assertTrue(before - energy.getEnergyStored(pump) == 9 * RFPumpItem.ENERGY_PER_USE, "Pumping 9 sources should cost " + 9 * RFPumpItem.ENERGY_PER_USE + " RF");
        assertTrue(item.getNumModes(pump) == 2 && RFPumpItem.getPumpArea(center, Direction.NORTH, 1).stream().allMatch(p -> p.getZ() == center.getZ()), "Side hits should pump on the vertical plane");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermal", "flux_pump")).isPresent(), "Missing Flux Pump recipe");
        helper.succeed();
    }
    // endregion

    // region RICH PHYTO-SOIL
    @GameTest (template = EMPTY_STRUCTURE)
    public void richPhytosoilIsPhytosoilsNextTier(GameTestHelper helper) {

        ChargedSoilBlock phyto = (ChargedSoilBlock) block("thermal:phytosoil");
        ChargedSoilBlock rich = (ChargedSoilBlock) block("thermal:rich_phytosoil");
        ChargedSoilBlock richTilled = (ChargedSoilBlock) block("thermal:rich_phytosoil_tilled");
        assertTrue(phyto.getBaseBoost() == 1 && rich.getBaseBoost() == 2 && richTilled.getBaseBoost() == 2, "Rich Phyto-Soil should give one growth tick more than Phyto-Soil at every charge");
        assertTrue(rich.defaultBlockState().is(BlockTags.DIRT), "Rich Phyto-Soil is not dirt");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermal", "rich_phytosoil")).isPresent(), "Missing Rich Phyto-Soil recipe");

        // Tilling, planting, charging and drops.
        BlockPos soil = new BlockPos(1, 1, 1);
        helper.setBlock(soil, rich);
        ServerPlayer player = serverPlayer(helper, new BlockPos(1, 2, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        BlockPos abs = helper.absolutePos(soil);
        Items.IRON_HOE.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        helper.assertBlockPresent(richTilled, soil);
        assertTrue(Blocks.WHEAT.defaultBlockState().canSurvive(helper.getLevel(), abs.above()), "Wheat cannot grow on Tilled Rich Phyto-Soil");
        ChargedSoilBlock.charge(helper.getBlockState(soil), helper.getLevel(), abs);
        assertTrue(helper.getBlockState(soil).getValue(ChargedSoilBlock.CHARGED) == 1, "Rich Phyto-Soil does not take charge");
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(soil), helper.getLevel(), abs, null);
        assertTrue(drops.size() == 1 && drops.get(0).is(rich.asItem()), "Tilled Rich Phyto-Soil should drop Rich Phyto-Soil: " + drops);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void richPhytosoilGrowsFasterThanPhytosoil(GameTestHelper helper) {

        // Count the random ticks each soil gives the plant above: a sapling counts its own random ticks in its stage.
        int[] ticks = new int[2];
        String[] soils = {"thermal:phytosoil", "thermal:rich_phytosoil"};
        for (int i = 0; i < 2; ++i) {
            BlockPos soil = new BlockPos(1 + 2 * i, 1, 1);
            helper.setBlock(soil, block(soils[i]));
            helper.setBlock(soil.above(), Blocks.BAMBOO_SAPLING);
            CountingRandom random = new CountingRandom();
            helper.getBlockState(soil).tick(helper.getLevel(), helper.absolutePos(soil), random);
            ticks[i] = random.calls;
        }
        assertTrue(ticks[1] > ticks[0], "Rich Phyto-Soil gave the plant " + ticks[1] + " random draws, Phyto-Soil " + ticks[0]);
        helper.succeed();
    }

    /**
     * A random source that counts how often a plant's random tick draws from it.
     */
    private static final class CountingRandom extends net.minecraft.world.level.levelgen.LegacyRandomSource {

        int calls;

        CountingRandom() {

            super(42L);
        }

        @Override
        public int nextInt(int bound) {

            ++calls;
            return super.nextInt(bound);
        }
    }
    // endregion

}
