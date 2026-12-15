package cofh.gametest;

import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.core.util.managers.dynamo.MagmaticFuelManager;
import cofh.thermal.core.util.managers.machine.CrucibleRecipeManager;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import cofh.thermal.lib.util.recipes.internal.IMachineRecipe;
import cofh.thermalfoundation.fluid.AerotheumFluid;
import cofh.thermalfoundation.fluid.ElementalFluid;
import cofh.thermalfoundation.init.TFElementals;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import ports.fluidphysics.FluidPhysics;

import java.util.List;
import java.util.Optional;

/**
 * Thermal Foundation 1.12's elemental fluids and dusts: registration, buckets, each fluid's world and entity effects,
 * the production chain (crafting, Magma Crucible, Centrifugal Separator, Magmatic Dynamo) and the 1.12 recipes that
 * use them (Cryo-Stabilized Fluxduct, Viaduct, Signalum and Resonant Upgrade Kits).
 */
public class ThermalFoundationElementalGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static ResourceLocation tf(String path) {

        return new ResourceLocation("thermalfoundation", path);
    }

    static Item item(String path) {

        Item item = Registry.ITEM.get(tf(path));
        assertTrue(item != Items.AIR, "No item thermalfoundation:" + path);
        return item;
    }

    /** Fills the cuboid min..max with {@code shell}, so the cells a test then sets are enclosed. */
    static void box(GameTestHelper helper, Block shell, BlockPos min, BlockPos max) {

        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            helper.setBlock(pos, shell);
        }
    }

    static boolean is(GameTestHelper helper, BlockPos pos, Block block) {

        return helper.getBlockState(pos).is(block);
    }

    // region REGISTRATION
    @GameTest (template = EMPTY_STRUCTURE)
    public void elementalFluidsAndDustsAreRegistered(GameTestHelper helper) {

        for (ElementalFluid fluid : TFElementals.FLUIDS) {
            String name = fluid.name();
            Fluid still = Registry.FLUID.get(tf(name));
            Fluid flowing = Registry.FLUID.get(tf(name + "_flowing"));
            assertTrue(still == fluid.still().get() && flowing == fluid.flowing().get(), "Fluids thermalfoundation:" + name + "(_flowing) are not registered");
            Block block = Registry.BLOCK.get(tf("fluid_" + name));
            assertTrue(block instanceof LiquidBlock && block.defaultBlockState().getFluidState().getType() == still, "No fluid block fluid_" + name);
            Item bucket = item(name + "_bucket");
            assertTrue(bucket instanceof BucketItem && still.getBucket() == bucket, "The " + name + " bucket does not hold the fluid");
            Storage<FluidVariant> storage = FluidStorage.ITEM.find(new ItemStack(bucket), ContainerItemContext.withInitial(new ItemStack(bucket)));
            assertTrue(storage != null, "Fabric sees no fluid in the " + name + " bucket");
            boolean found = false;
            for (StorageView<FluidVariant> view : storage) {
                found |= view.getResource().getFluid() == still && view.getAmount() == FluidConstants.BUCKET;
            }
            assertTrue(found, "The " + name + " bucket does not hold a bucket of " + name);
            assertTrue(FluidAttributes.isCoFH(still) && FluidAttributes.isCoFH(flowing), name + " has no CoFH fluid attributes");
            assertTrue(FluidAttributes.of(still).getDescriptionId().equals("fluid." + name), name + " is not named with 1.12's fluid." + name);
            Item dust = item("dust_" + name);
            assertTrue(new ItemStack(dust).is(TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("forge", "dusts/" + name))), "dust_" + name + " is not #forge:dusts/" + name);
            boolean physics = FluidPhysics.propertiesOf(still) != null;
            assertTrue(physics == !(fluid instanceof AerotheumFluid), name + (physics ? " has" : " lacks") + " Fluid Physics");
        }
        assertTrue(FluidPhysics.propertiesOf(TFElementals.CRYOTHEUM.still().get()).canDrown(), "Cryotheum does not drown (1.12 did)");
        assertTrue(!FluidPhysics.propertiesOf(TFElementals.PYROTHEUM.still().get()).canDrown(), "Pyrotheum drowns (1.12 did not)");
        assertTrue(FluidAttributes.of(TFElementals.PYROTHEUM.still().get()).getLightLevel() == 15 && FluidAttributes.of(TFElementals.AEROTHEUM.still().get()).getDensity() < 0, "1.12 fluid properties lost");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void bucketsPlaceAndPickUpSources(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        BlockPos floor = new BlockPos(1, 1, 1);
        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(2, 3, 2));
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        helper.setBlock(new BlockPos(1, 3, 1), Blocks.AIR);
        BucketItem bucket = (BucketItem) TFElementals.PETROTHEUM.bucket().get();
        BlockPos abs = helper.absolutePos(floor.above());
        assertTrue(bucket.emptyContents(player, helper.getLevel(), abs, null), "The Petrotheum bucket placed nothing");
        FluidState placed = helper.getLevel().getFluidState(abs);
        assertTrue(TFElementals.PETROTHEUM.isThis(placed) && placed.isSource(), "The bucket did not place a Petrotheum source");
        ItemStack picked = ((LiquidBlock) TFElementals.PETROTHEUM.fluidBlock()).pickupBlock(helper.getLevel(), abs, helper.getLevel().getBlockState(abs));
        assertTrue(picked.getItem() == bucket && helper.getLevel().getBlockState(abs).isAir(), "Picking up the source gave " + picked);
        helper.succeed();
    }
    // endregion

    // region WORLD EFFECTS
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void cryotheumFreezesWaterAndLava(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(4, 3, 2));
        BlockPos water = new BlockPos(1, 2, 1), cryo = new BlockPos(2, 2, 1), lava = new BlockPos(3, 2, 1), leaves = new BlockPos(2, 3, 1);
        helper.setBlock(water, Blocks.WATER);
        helper.setBlock(lava, Blocks.LAVA);
        helper.setBlock(leaves, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        // The glass south of the Cryotheum has air above it, so Cryotheum snows on it.
        helper.setBlock(new BlockPos(2, 3, 0), Blocks.AIR);
        helper.setBlock(cryo, TFElementals.CRYOTHEUM.fluidBlock());
        // Flowing water and lava (which decay before Cryotheum ticks in a closed test) go through the same table.
        assertTrue(TFElementals.CRYOTHEUM.getInteraction(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3)).is(Blocks.SNOW_BLOCK), "Flowing water does not freeze to snow");
        assertTrue(TFElementals.CRYOTHEUM.getInteraction(Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2)).is(Blocks.STONE), "Flowing lava does not cool to stone");
        assertTrue(TFElementals.CRYOTHEUM.getInteraction(Blocks.FIRE.defaultBlockState()).isAir() && TFElementals.CRYOTHEUM.getInteraction(Blocks.GRASS_BLOCK.defaultBlockState()).is(Blocks.DIRT), "Fire or grass interactions missing");
        helper.succeedWhen(() -> {
            assertTrue(is(helper, water, Blocks.ICE), "Cryotheum did not freeze the water source to ice: " + helper.getBlockState(water));
            assertTrue(is(helper, lava, Blocks.OBSIDIAN), "Cryotheum did not turn the lava source to obsidian: " + helper.getBlockState(lava));
            assertTrue(helper.getBlockState(leaves).isAir(), "Cryotheum did not wither the leaves above it");
            assertTrue(is(helper, new BlockPos(2, 3, 0), Blocks.SNOW), "Cryotheum did not snow on top of the solid block beside it");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void pyrotheumBakesAndIgnitesNeighbours(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(4, 3, 4));
        BlockPos pyro = new BlockPos(2, 2, 2);
        BlockPos cobble = new BlockPos(1, 2, 2), sand = new BlockPos(3, 2, 2), water = new BlockPos(2, 2, 1), clay = new BlockPos(2, 2, 3), planks = new BlockPos(2, 3, 2);
        helper.setBlock(cobble, Blocks.COBBLESTONE);
        helper.setBlock(sand, Blocks.SAND);
        helper.setBlock(water, Blocks.WATER);
        helper.setBlock(clay, Blocks.CLAY);
        helper.setBlock(planks, Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.COBBLESTONE_STAIRS);
        helper.setBlock(pyro, TFElementals.PYROTHEUM.fluidBlock());
        helper.succeedWhen(() -> {
            assertTrue(is(helper, cobble, Blocks.STONE), "Pyrotheum did not bake cobblestone to stone");
            assertTrue(is(helper, sand, Blocks.GLASS), "Pyrotheum did not melt sand to glass");
            assertTrue(is(helper, water, Blocks.STONE), "Pyrotheum did not turn water to stone");
            assertTrue(is(helper, clay, Blocks.TERRACOTTA), "Pyrotheum did not fire clay");
            assertTrue(is(helper, new BlockPos(1, 2, 1), Blocks.STONE_BRICK_STAIRS), "Pyrotheum did not turn the corner cobblestone stairs to stone brick stairs");
            assertTrue(!is(helper, planks, Blocks.OAK_PLANKS), "Pyrotheum did not set the planks above it alight");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void petrotheumBreaksStone(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(4, 3, 4));
        BlockPos petro = new BlockPos(2, 2, 2);
        BlockPos[] stones = {new BlockPos(1, 2, 2), new BlockPos(3, 2, 2), new BlockPos(2, 2, 1), new BlockPos(2, 2, 3)};
        Block[] kinds = {Blocks.STONE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE};
        for (int i = 0; i < stones.length; i++) {
            helper.setBlock(stones[i], kinds[i]);
        }
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        helper.setBlock(petro, TFElementals.PETROTHEUM.fluidBlock());
        helper.succeedWhen(() -> {
            for (BlockPos pos : stones) {
                assertTrue(is(helper, pos, Blocks.GRAVEL), "Petrotheum did not break " + pos + " to gravel: " + helper.getBlockState(pos));
            }
            assertTrue(is(helper, new BlockPos(1, 2, 1), Blocks.STONE), "Petrotheum reached a corner (1.12 checked only faces)");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void manaTransmutesAndPowers(GameTestHelper helper) {

        box(helper, Blocks.SMOOTH_STONE, new BlockPos(0, 1, 0), new BlockPos(4, 3, 4));
        BlockPos mana = new BlockPos(2, 2, 2);
        BlockPos dirt = new BlockPos(1, 2, 2), glass = new BlockPos(3, 2, 2), lead = new BlockPos(2, 2, 1), lamp = new BlockPos(2, 2, 3), lapis = new BlockPos(2, 1, 2);
        helper.setBlock(dirt, Blocks.DIRT);
        helper.setBlock(glass, Blocks.GLASS);
        helper.setBlock(lead, Registry.BLOCK.get(new ResourceLocation("thermal", "lead_block")));
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        helper.setBlock(lapis, Blocks.LAPIS_ORE);
        helper.setBlock(mana, TFElementals.MANA.fluidBlock());
        // The transmutations 1.12 left commented out, finished by the port.
        assertTrue(TFElementals.MANA.getInteraction(Blocks.RED_STAINED_GLASS.defaultBlockState()).is(Blocks.GLASS), "Stained glass does not clear");
        assertTrue(TFElementals.MANA.getInteraction(Blocks.CACTUS.defaultBlockState()).is(Blocks.CAKE), "Cactus does not become cake");
        assertTrue(TFElementals.MANA.getInteraction(Blocks.DRAGON_EGG.defaultBlockState()).is(Blocks.BEDROCK), "The dragon egg does not become bedrock");
        assertTrue(TFElementals.MANA.getInteraction(Blocks.ENDER_CHEST.defaultBlockState()).getBlock() == Registry.BLOCK.get(new ResourceLocation("thermal", "ender_fluid")), "The ender chest does not become Resonant Ender");
        helper.succeedWhen(() -> {
            assertTrue(is(helper, dirt, Blocks.GRASS_BLOCK), "Mana did not turn dirt to grass");
            assertTrue(is(helper, glass, Blocks.SAND), "Mana did not turn glass to sand");
            assertTrue(is(helper, lead, Blocks.GOLD_BLOCK), "Mana did not turn the lead block to gold");
            assertTrue(is(helper, lapis, Blocks.LAPIS_BLOCK), "Mana did not turn lapis ore to a lapis block");
            assertTrue(helper.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "Mana's redstone signal did not light the lamp");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void aerotheumRisesAndLevitates(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(2, 6, 2));
        for (int y = 2; y <= 5; y++) {
            helper.setBlock(new BlockPos(1, y, 1), Blocks.AIR);
        }
        BlockPos source = new BlockPos(1, 2, 1);
        Pig pig = helper.spawn(EntityType.PIG, source);
        helper.setBlock(source, TFElementals.AEROTHEUM.fluidBlock());
        helper.succeedWhen(() -> {
            assertTrue(TFElementals.AEROTHEUM.isRising(helper.getBlockState(new BlockPos(1, 5, 1))) || TFElementals.AEROTHEUM.isThis(helper.getBlockState(new BlockPos(1, 5, 1))),
                    "Aerotheum did not rise to the top of its column: " + helper.getBlockState(new BlockPos(1, 5, 1)));
            assertTrue(pig.hasEffect(MobEffects.LEVITATION), "Aerotheum gave the pig no Levitation");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void sourceBlocksSinkThroughTheirFlow(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(2, 7, 2));
        for (int y = 2; y <= 6; y++) {
            helper.setBlock(new BlockPos(1, y, 1), Blocks.AIR);
        }
        helper.setBlock(new BlockPos(1, 6, 1), TFElementals.CRYOTHEUM.fluidBlock());
        helper.succeedWhen(() -> {
            FluidState bottom = helper.getLevel().getFluidState(helper.absolutePos(new BlockPos(1, 2, 1)));
            assertTrue(TFElementals.CRYOTHEUM.isThis(bottom) && bottom.isSource(), "The Cryotheum source did not sink to the bottom");
            assertTrue(helper.getBlockState(new BlockPos(1, 6, 1)).isAir(), "The Cryotheum source stayed at the top");
        });
    }
    // endregion

    // region ENTITY EFFECTS
    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void pyrotheumBurnsEntities(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(4, 4, 2));
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(3, 2, 1);
        helper.setBlock(a.above(), Blocks.AIR);
        helper.setBlock(b.above(), Blocks.AIR);
        helper.setBlock(a, TFElementals.PYROTHEUM.fluidBlock());
        helper.setBlock(b, TFElementals.PYROTHEUM.fluidBlock());
        Pig pig = helper.spawn(EntityType.PIG, a);
        Blaze blaze = helper.spawn(EntityType.BLAZE, b);
        helper.succeedWhen(() -> {
            assertTrue(pig.getHealth() < pig.getMaxHealth(), "Pyrotheum did not burn the pig");
            assertTrue(blaze.getHealth() == blaze.getMaxHealth(), "Pyrotheum hurt a fire-immune Blaze");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "thermalfoundation_creeper")
    public void pyrotheumDetonatesCreepers(GameTestHelper helper) {

        GameRules.BooleanValue griefing = helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean was = griefing.get();
        griefing.set(false, helper.getLevel().getServer());
        box(helper, Blocks.GLASS, new BlockPos(1, 1, 1), new BlockPos(3, 4, 3));
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.above(), Blocks.AIR);
        helper.setBlock(pos, TFElementals.PYROTHEUM.fluidBlock());
        Creeper creeper = helper.spawn(EntityType.CREEPER, pos);
        helper.succeedWhen(() -> {
            assertTrue(!creeper.isAlive(), "The creeper in Pyrotheum did not explode");
            griefing.set(was, helper.getLevel().getServer());
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void cryotheumChillsEntities(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(6, 4, 2));
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(3, 2, 1), c = new BlockPos(5, 2, 1);
        for (BlockPos pos : List.of(a, b, c)) {
            helper.setBlock(pos.above(), Blocks.AIR);
            helper.setBlock(pos, TFElementals.CRYOTHEUM.fluidBlock());
        }
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, a);
        Blaze blaze = helper.spawn(EntityType.BLAZE, b);
        Pig pig = helper.spawn(EntityType.PIG, c);
        pig.setSecondsOnFire(10);
        helper.succeedWhen(() -> {
            assertTrue(!zombie.isAlive(), "The zombie in Cryotheum was not turned");
            assertTrue(!helper.getLevel().getEntitiesOfClass(SnowGolem.class, new net.minecraft.world.phys.AABB(helper.absolutePos(a)).inflate(1)).isEmpty(), "No snow golem replaced the zombie");
            assertTrue(blaze.getHealth() <= blaze.getMaxHealth() - 10 || !blaze.isAlive(), "Cryotheum did not hurt the Blaze by 10");
            assertTrue(pig.getHealth() < pig.getMaxHealth() && !pig.isOnFire(), "Cryotheum did not chill and extinguish the pig");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void petrotheumGivesHaste(GameTestHelper helper) {

        box(helper, Blocks.GLASS, new BlockPos(0, 1, 0), new BlockPos(2, 4, 2));
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.above(), Blocks.AIR);
        helper.setBlock(pos, TFElementals.PETROTHEUM.fluidBlock());
        Pig pig = helper.spawn(EntityType.PIG, pos);
        helper.succeedWhen(() -> assertTrue(pig.hasEffect(MobEffects.DIG_SPEED), "Petrotheum gave no Haste"));
    }
    // endregion

    // region RECIPES
    static Recipe<?> recipe(GameTestHelper helper, String namespace, String path) {

        Optional<? extends Recipe<?>> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(namespace, path));
        assertTrue(recipe.isPresent(), "No recipe " + namespace + ":" + path);
        return recipe.get();
    }

    static boolean takes(Recipe<?> recipe, Item item) {

        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.test(new ItemStack(item, 64))) {
                return true;
            }
        }
        if (recipe instanceof ThermalRecipe thermal) {
            for (Ingredient ingredient : thermal.getInputItems()) {
                if (ingredient.test(new ItemStack(item, 64))) {
                    return true;
                }
            }
        }
        return false;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void dustsAreCraftedAndMeltedIntoTheirFluids(GameTestHelper helper) {

        // Crafting: 2 blaze powder + redstone + sulfur -> 2 Pyrotheum dust (1.12 dust_pyrotheum.json).
        CraftingContainer grid = new CraftingContainer(new AbstractContainerMenu(null, 0) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
        grid.setItem(0, new ItemStack(Items.BLAZE_POWDER));
        grid.setItem(1, new ItemStack(Items.BLAZE_POWDER));
        grid.setItem(2, new ItemStack(Items.REDSTONE));
        grid.setItem(3, new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "sulfur_dust"))));
        ItemStack out = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(r -> r.assemble(grid)).orElse(ItemStack.EMPTY);
        assertTrue(out.is(TFElementals.DUST_PYROTHEUM.get()) && out.getCount() == 2, "The Pyrotheum dust recipe made " + out);
        for (String name : List.of("cryotheum", "aerotheum", "petrotheum")) {
            recipe(helper, "thermalfoundation", "dust_" + name);
        }
        // Magma Crucible: one dust -> 250 mB of its fluid.
        for (ElementalFluid fluid : TFElementals.FLUIDS) {
            ItemStack dust = new ItemStack(item("dust_" + fluid.name()));
            assertTrue(CrucibleRecipeManager.instance().validRecipe(dust), "The Magma Crucible does not melt " + dust);
            boolean melts = false;
            for (IMachineRecipe r : CrucibleRecipeManager.instance().getRecipeList()) {
                if (!r.getInputItems().isEmpty() && r.getInputItems().get(0).is(dust.getItem())) {
                    for (FluidStack output : r.getOutputFluids(null)) {
                        melts |= output.getFluid() == fluid.still().get() && output.getAmount() == 250;
                    }
                }
            }
            assertTrue(melts, "The Magma Crucible does not melt " + dust + " into 250 mB of " + fluid.name());
            if (fluid == TFElementals.MANA) {
                continue;
            }
            Recipe<?> separation = recipe(helper, "thermalfoundation", "centrifuge_dust_" + fluid.name());
            assertTrue(takes(separation, dust.getItem()), "The " + fluid.name() + " separation does not take its dust");
        }
        // Finished by the port: Mana Dust (four elemental dusts and lapis) melts into Primal Mana.
        assertTrue(CrucibleRecipeManager.instance().validRecipe(new ItemStack(TFElementals.DUST_MANA.get())), "Mana Dust does not melt into Primal Mana");
        assertTrue(takes(recipe(helper, "thermalfoundation", "dust_mana"), TFElementals.DUST_AEROTHEUM.get()), "The Mana Dust recipe does not take the elemental dusts");
        // Magmatic Dynamo: Pyrotheum at 1.12's 2,000,000 RF per bucket, twenty times modern lava's 100,000 (the
        // manager keeps energy per 100 mB).
        int energy = MagmaticFuelManager.instance().getEnergy(new FluidStack(TFElementals.PYROTHEUM.still().get(), 1000));
        int lava = MagmaticFuelManager.instance().getEnergy(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000));
        assertTrue(energy == 200000 && energy == lava * 20, "Pyrotheum gives the Magmatic Dynamo " + energy + " RF per 100 mB (lava " + lava + ")");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void classicRecipesUseTheElementals(GameTestHelper helper) {

        // Thermal Dynamics: the Fluid Transposer fills, as Fluid Encapsulator recipes (UseFluidTransposer, default on).
        Recipe<?> cryo = recipe(helper, "thermaldynamics", "energy_duct_super");
        assertTrue(cryo instanceof ThermalRecipe t && t.getInputFluids().get(0).test(new FluidStack(TFElementals.CRYOTHEUM.still().get(), 500)) && t.getEnergy() == 4000,
                "The Cryo-Stabilized Fluxduct is not filled with 500 mB of Gelid Cryotheum");
        Recipe<?> via = recipe(helper, "thermaldynamics", "transport_duct_basic");
        assertTrue(via instanceof ThermalRecipe t2 && t2.getInputFluids().get(0).test(new FluidStack(TFElementals.AEROTHEUM.still().get(), 100)) && t2.getEnergy() == 800,
                "The Viaduct is not treated with 100 mB of Aerotheum");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermaldynamics", "energy_duct_super_crafting")).isEmpty(), "The bucket fallback loaded with UseFluidTransposer on");
        // Thermal Expansion's Fluid Transposer cryotheum fills, as Fluid Encapsulator recipes.
        Recipe<?> packed = recipe(helper, "thermalexpansion", "transposer_packed_ice");
        assertTrue(packed instanceof ThermalRecipe t3 && t3.getInputFluids().get(0).test(new FluidStack(TFElementals.CRYOTHEUM.still().get(), 200)) && t3.getOutputItems().get(0).is(Items.PACKED_ICE),
                "Ice and 200 mB of Cryotheum do not make packed ice");
        assertTrue(takes(recipe(helper, "thermalexpansion", "transposer_cryotheum_redstone"), TFElementals.DUST_CRYOTHEUM.get()), "Cryotheum Dust does not freeze Destabilized Redstone");
        // Thermal Foundation kits: dustCryotheum and dustPyrotheum.
        assertTrue(takes(recipe(helper, "thermalfoundation", "signalum_upgrade_kit"), TFElementals.DUST_CRYOTHEUM.get()), "The Signalum Upgrade Kit does not take Cryotheum dust");
        assertTrue(takes(recipe(helper, "thermalfoundation", "resonant_upgrade_kit"), TFElementals.DUST_PYROTHEUM.get()), "The Resonant Upgrade Kit does not take Pyrotheum dust");
        assertTrue(!takes(recipe(helper, "thermalfoundation", "signalum_upgrade_kit"), Registry.ITEM.get(new ResourceLocation("thermal", "blizz_powder"))), "The Signalum kit still takes Blizz Powder");
        helper.succeed();
    }
    // endregion

}
