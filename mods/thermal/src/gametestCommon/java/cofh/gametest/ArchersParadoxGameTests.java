package cofh.gametest;

import cofh.archersparadox.entity.projectile.ExplosiveArrow;
import cofh.archersparadox.entity.projectile.FrostArrow;
import cofh.lib.item.ArrowItemCoFH;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Server checks for Archer's Paradox: every arrow item, entity and effect registers, the recipes load, arrows fire
 * from vanilla bows, crossbows and dispensers as their own entities, arrow effects happen in the world, and milk leaves the
 * training and challenge effects alone like Forge's curative items did.
 */
public class ArchersParadoxGameTests implements FabricGameTest {

    private static final List<String> ARROWS = List.of("explosive_arrow", "quartz_arrow", "diamond_arrow",
            "prismarine_arrow", "slime_arrow", "ender_arrow", "training_arrow", "challenge_arrow", "phantasmal_arrow",
            "shulker_arrow", "blaze_arrow", "frost_arrow", "lightning_arrow", "verdant_arrow", "spore_arrow");

    private static final List<String> EFFECTS = List.of("challenge_complete", "challenge_miss", "challenge_streak",
            "training_miss", "training_streak");

    private static ResourceLocation id(String path) {

        return new ResourceLocation("archers_paradox", path);
    }

    private static Item item(String path) {

        assertTrue(Registry.ITEM.containsKey(id(path)), "Missing item archers_paradox:" + path);
        return Registry.ITEM.get(id(path));
    }

    private static EntityType<?> entityType(String path) {

        assertTrue(Registry.ENTITY_TYPE.containsKey(id(path)), "Missing entity type archers_paradox:" + path);
        return Registry.ENTITY_TYPE.get(id(path));
    }

    private static MobEffect effect(String path) {

        assertTrue(Registry.MOB_EFFECT.containsKey(id(path)), "Missing effect archers_paradox:" + path);
        return Registry.MOB_EFFECT.get(id(path));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void archersParadoxRegistersArrows(GameTestHelper helper) {

        Player shooter = helper.makeMockPlayer();
        shooter.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        for (String arrow : ARROWS) {
            Item item = item(arrow);
            EntityType<?> type = entityType(arrow);
            assertTrue(item instanceof ArrowItemCoFH, arrow + " is not an ArrowItemCoFH");
            ItemStack stack = new ItemStack(item);
            assertTrue(stack.is(ItemTags.ARROWS), arrow + " is not in #minecraft:arrows (vanilla bows would not use it)");
            assertTrue(type.is(EntityTypeTags.ARROWS), arrow + " entity is not in #minecraft:arrows");

            AbstractArrow entity = ((ArrowItemCoFH) item).createArrow(helper.getLevel(), stack, shooter);
            assertTrue(entity.getType() == type, arrow + " item creates a " + Registry.ENTITY_TYPE.getKey(entity.getType()));
            assertTrue(entity.getOwner() == shooter, arrow + " does not remember its shooter");
            // Arrows spawn on clients through vanilla's add-entity packet, which carries the shooter for the owner.
            Packet<?> packet = entity.getAddEntityPacket();
            assertTrue(packet instanceof ClientboundAddEntityPacket add && add.getType() == type && add.getData() == shooter.getId(),
                    arrow + " does not spawn through vanilla's add-entity packet with its owner");
        }
        for (String effect : EFFECTS) {
            effect(effect);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void archersParadoxRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : ARROWS) {
            var loaded = recipes.byKey(id(recipe));
            assertTrue(loaded.isPresent(), "archers_paradox:" + recipe + " did not load");
            assertTrue(loaded.get().getResultItem().is(item(recipe)), "archers_paradox:" + recipe + " makes the wrong item");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void vanillaBowFiresArchersParadoxArrows(GameTestHelper helper) {

        Item diamondArrow = item("diamond_arrow");
        Player shooter = helper.makeMockPlayer();
        shooter.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        shooter.getInventory().add(new ItemStack(diamondArrow, 4));
        ItemStack bow = new ItemStack(Items.BOW);

        ((BowItem) Items.BOW).releaseUsing(bow, helper.getLevel(), shooter, bow.getUseDuration() - 20);

        List<? extends Entity> fired = helper.getEntities(entityType("diamond_arrow"), new BlockPos(1, 2, 1), 8);
        assertTrue(fired.size() == 1, "A vanilla bow fired " + fired.size() + " Diamond Arrows");
        assertTrue(((AbstractArrow) fired.get(0)).getOwner() == shooter, "The fired Diamond Arrow has no owner");
        assertTrue(shooter.getInventory().countItem(diamondArrow) == 3, "The bow did not use one Diamond Arrow");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void vanillaCrossbowFiresArchersParadoxArrows(GameTestHelper helper) {

        Item prismarineArrow = item("prismarine_arrow");
        Player shooter = helper.makeMockPlayer();
        shooter.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        shooter.getInventory().add(new ItemStack(prismarineArrow, 4));

        // Fully drawn: loads one arrow, then firing the loaded crossbow creates the arrow entity.
        ((CrossbowItem) Items.CROSSBOW).releaseUsing(crossbow, helper.getLevel(), shooter, 0);
        assertTrue(CrossbowItem.isCharged(crossbow), "The crossbow did not load a Prismarine Arrow");
        Items.CROSSBOW.use(helper.getLevel(), shooter, InteractionHand.MAIN_HAND);

        List<? extends Entity> fired = helper.getEntities(entityType("prismarine_arrow"), new BlockPos(1, 2, 1), 8);
        assertTrue(fired.size() == 1, "A vanilla crossbow fired " + fired.size() + " Prismarine Arrows");
        assertTrue(shooter.getInventory().countItem(prismarineArrow) == 3, "The crossbow did not use one Prismarine Arrow");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void dispenserFiresArchersParadoxArrow(GameTestHelper helper) {

        Item quartzArrow = item("quartz_arrow");
        BlockPos dispenserPos = new BlockPos(1, 2, 1);
        helper.setBlock(dispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(dispenserPos);
        dispenser.setItem(0, new ItemStack(quartzArrow, 2));
        helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);

        EntityType<?> type = entityType("quartz_arrow");
        helper.succeedWhen(() -> {
            List<? extends Entity> fired = helper.getEntities(type, dispenserPos, 32);
            assertTrue(fired.size() == 1, "The dispenser fired " + fired.size() + " Quartz Arrows");
            assertTrue(((AbstractArrow) fired.get(0)).pickup == AbstractArrow.Pickup.ALLOWED, "A dispensed arrow cannot be picked up");
            assertTrue(dispenser.getItem(0).getCount() == 1, "The dispenser did not use one Quartz Arrow");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void explosiveArrowExplodesOnImpact(GameTestHelper helper) {

        for (int x = 1; x <= 3; ++x) {
            for (int z = 1; z <= 3; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Vec3 start = helper.absoluteVec(new Vec3(2.5, 5, 2.5));
        ExplosiveArrow arrow = new ExplosiveArrow(helper.getLevel(), start.x, start.y, start.z);
        arrow.setDeltaMovement(0, -1.5, 0);
        helper.getLevel().addFreshEntity(arrow);

        // Vanilla's arrow tick calls onHit with a MISS result every tick in flight; the arrow must still reach the ground.
        Vec3[] last = new Vec3[1];
        helper.onEachTick(() -> {
            if (!arrow.isRemoved()) {
                last[0] = arrow.position().subtract(helper.absoluteVec(Vec3.ZERO));
            }
        });
        helper.succeedWhen(() -> {
            assertTrue(arrow.isRemoved(), "The Explosive Arrow is still flying at " + helper.relativePos(arrow.blockPosition()));
            assertTrue(last[0] == null || last[0].y < 4.5, "The Explosive Arrow went off in mid-air, last seen at " + last[0]);
            assertTrue(!helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.DIRT), "The Explosive Arrow's explosion left the dirt it hit");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void frostArrowChillsTarget(GameTestHelper helper) {

        for (int x = 0; x <= 4; ++x) {
            for (int z = 0; z <= 4; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 2, 2.5));
        Vec3 start = helper.absoluteVec(new Vec3(2.5, 5, 2.5));
        FrostArrow arrow = new FrostArrow(helper.getLevel(), start.x, start.y, start.z);
        arrow.setDeltaMovement(0, -1.5, 0);
        helper.getLevel().addFreshEntity(arrow);

        MobEffect chilled = Registry.MOB_EFFECT.get(new ResourceLocation("cofh_core", "chilled"));
        assertTrue(chilled != null, "Missing effect cofh_core:chilled");
        helper.succeedWhen(() -> assertTrue(pig.hasEffect(chilled), "The Frost Arrow did not chill the pig it hit"));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void milkKeepsTrainingEffects(GameTestHelper helper) {

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 1.5));
        MobEffect miss = effect("training_miss");
        assertTrue(pig.addEffect(new MobEffectInstance(miss, 600)), "Could not give the pig Broken Streak");
        assertTrue(pig.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600)), "Could not give the pig Speed");

        new ItemStack(Items.MILK_BUCKET).finishUsingItem(helper.getLevel(), pig);

        assertTrue(!pig.hasEffect(MobEffects.MOVEMENT_SPEED), "Milk did not cure Speed");
        assertTrue(pig.hasEffect(miss), "Milk cured Broken Streak, which upstream lists no curative items for");
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
