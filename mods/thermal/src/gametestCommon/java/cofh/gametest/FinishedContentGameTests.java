package cofh.gametest;

import cofh.core.item.IAugmentableItem;
import cofh.ensorcellation.enchantment.MobCaptureEnchantment;
import cofh.ensorcellation.enchantment.ProspectingEnchantment;
import cofh.ensorcellation.enchantment.override.SoulSpeedEnchantmentImp;
import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import cofh.ensorcellation.event.HarvestEvents;
import cofh.gametest.mixin.FishingHookAccessor;
import cofh.thermal.innovation.item.ToolAugments;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Content the CoFH add-ons and Thermal Innovation left unfinished upstream, finished by the port (see
 * {@code notes3/finish.md}): Ensorcellation's Prospecting, Smashing, Smelting, Mob Capture and Soul Speed for horses;
 * Redstone Arsenal's Flux Hoe; Archer's Paradox's Quiver and fletcher trades; Thermal Innovation's Flux Grapple and
 * Wireless Charger.
 */
public class FinishedContentGameTests implements FabricGameTest {

    // region HELPERS
    static Item item(String id) {

        Item item = Registry.ITEM.get(new ResourceLocation(id));
        assertTrue(item != Items.AIR, id + " is not registered");
        return item;
    }

    static Enchantment enchantment(String id) {

        Enchantment enchantment = Registry.ENCHANTMENT.get(new ResourceLocation(id));
        assertTrue(enchantment != null, id + " is not registered");
        return enchantment;
    }

    static ItemStack enchanted(Item item, String... enchantments) {

        ItemStack stack = new ItemStack(item);
        for (String id : enchantments) {
            stack.enchant(enchantment(id), 1);
        }
        return stack;
    }

    static ServerPlayer serverPlayer(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "finished_content"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        return player;
    }

    /**
     * The items a block would drop if harvested with {@code tool}, through {@code Block#dropResources} (so through
     * the harvest hooks), collected from the world.
     */
    static List<ItemStack> harvest(GameTestHelper helper, BlockState state, BlockPos relative, Entity breaker, ItemStack tool) {

        BlockPos pos = helper.absolutePos(relative);
        AABB box = new AABB(pos).inflate(1.5D);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
        Block.dropResources(state, helper.getLevel(), pos, null, breaker, tool);
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            drops.add(entity.getItem().copy());
            entity.discard();
        }
        return drops;
    }

    static int count(List<ItemStack> drops, Item item) {

        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    static boolean only(List<ItemStack> drops, Item item) {

        return !drops.isEmpty() && drops.stream().allMatch(stack -> stack.is(item));
    }

    static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    // endregion

    // region ENSORCELLATION
    @GameTest (template = EMPTY_STRUCTURE)
    public void finishedEnchantmentsAreRegisteredAndApplicable(GameTestHelper helper) {

        Enchantment smelting = enchantment("ensorcellation:smelting");
        Enchantment smashing = enchantment("ensorcellation:smashing");
        Enchantment prospecting = enchantment("ensorcellation:prospecting");
        Enchantment mobCapture = enchantment("ensorcellation:mob_capture");

        assertTrue(smelting.canEnchant(new ItemStack(Items.IRON_SHOVEL)) && smelting.canEnchant(new ItemStack(Items.IRON_AXE)), "Smelting should go on digging tools");
        assertTrue(!smelting.canEnchant(new ItemStack(Items.IRON_SWORD)), "Smelting went on a sword");
        assertTrue(smashing.canEnchant(new ItemStack(Items.IRON_PICKAXE)) && !smashing.canEnchant(new ItemStack(Items.IRON_SHOVEL)), "Smashing is for pickaxes");
        assertTrue(smashing.canEnchant(new ItemStack(item("thermal:flux_drill"))), "Smashing should go on the Fluxbore (#c:pickaxes)");
        assertTrue(prospecting.canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)) && !prospecting.canEnchant(new ItemStack(Items.DIAMOND_AXE)), "Prospecting is for pickaxes");
        assertTrue(mobCapture.canEnchant(new ItemStack(Items.FISHING_ROD)) && !mobCapture.canEnchant(new ItemStack(Items.BOW)), "Mob Capture is for fishing rods");
        assertTrue(mobCapture.getMaxLevel() == 2 && mobCapture.isTreasureOnly(), "Mob Capture should be a treasure enchantment up to II");
        for (Enchantment enchantment : List.of(smelting, smashing, prospecting)) {
            assertTrue(!enchantment.isCompatibleWith(Enchantments.SILK_TOUCH), enchantment.getDescriptionId() + " combines with Silk Touch");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void smeltingEnchantmentSmeltsDrops(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(4, 2, 4));
        List<ItemStack> ingots = harvest(helper, Blocks.IRON_ORE.defaultBlockState(), new BlockPos(1, 2, 1), player, enchanted(Items.IRON_PICKAXE, "ensorcellation:smelting"));
        assertTrue(only(ingots, Items.IRON_INGOT), "Smelting: iron ore should drop iron ingots: " + ingots);
        List<ItemStack> raw = harvest(helper, Blocks.IRON_ORE.defaultBlockState(), new BlockPos(1, 2, 7), player, new ItemStack(Items.IRON_PICKAXE));
        assertTrue(only(raw, Items.RAW_IRON), "Without Smelting iron ore should drop raw iron: " + raw);
        List<ItemStack> sand = harvest(helper, Blocks.SAND.defaultBlockState(), new BlockPos(7, 2, 1), player, enchanted(Items.IRON_SHOVEL, "ensorcellation:smelting"));
        assertTrue(only(sand, Items.GLASS), "Smelting: a shovel should dig sand as glass: " + sand);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void smeltingEnchantmentAndAugmentSmeltOnce(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(4, 2, 4));
        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        ((IAugmentableItem) drill.getItem()).setAugments(drill, List.of(new ItemStack(item("thermal:" + ToolAugments.ID_TOOL_SMELTING_AUGMENT))));
        drill.enchant(enchantment("ensorcellation:smelting"), 1);
        assertTrue(ToolAugments.hasSmelting(drill) && HarvestEvents.smelts(drill), "The test Fluxbore should have both the Smelting Augment and Smelting");

        // Stone drops cobblestone; smelted once that is stone, smelted twice it would be smooth stone.
        List<ItemStack> drops = harvest(helper, Blocks.STONE.defaultBlockState(), new BlockPos(1, 2, 1), player, drill);
        assertTrue(only(drops, Items.STONE), "Smelting and the Smelting Augment together must smelt once (stone, not smooth stone): " + drops);
        List<ItemStack> enchantOnly = harvest(helper, Blocks.STONE.defaultBlockState(), new BlockPos(7, 2, 1), player, enchanted(Items.IRON_PICKAXE, "ensorcellation:smelting"));
        assertTrue(only(enchantOnly, Items.STONE), "Smelting alone: stone should drop stone: " + enchantOnly);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void smashingSmashesOres(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(4, 2, 4));
        ItemStack smashing = enchanted(Items.DIAMOND_PICKAXE, "ensorcellation:smashing");

        List<ItemStack> iron = harvest(helper, Blocks.IRON_ORE.defaultBlockState(), new BlockPos(1, 2, 1), player, smashing);
        assertTrue(only(iron, item("thermal:iron_dust")) && count(iron, item("thermal:iron_dust")) == 2, "Smashing: iron ore should drop two iron dust (the Pulverizer's 2.0): " + iron);

        List<ItemStack> diamonds = harvest(helper, Blocks.DIAMOND_ORE.defaultBlockState(), new BlockPos(7, 2, 1), player, smashing);
        int gems = count(diamonds, Items.DIAMOND);
        assertTrue(only(diamonds, Items.DIAMOND) && (gems == 2 || gems == 3), "Smashing: diamond ore should drop 2-3 diamonds (the Pulverizer's 2.5): " + diamonds);

        List<ItemStack> cobble = harvest(helper, Blocks.STONE.defaultBlockState(), new BlockPos(1, 2, 7), player, smashing);
        assertTrue(only(cobble, Items.COBBLESTONE), "Smashing must leave stone alone (not an ore): " + cobble);

        // Smashing runs before Smelting, as in 1.12: the dust is smelted into ingots.
        ItemStack both = enchanted(Items.DIAMOND_PICKAXE, "ensorcellation:smashing", "ensorcellation:smelting");
        List<ItemStack> ingots = harvest(helper, Blocks.IRON_ORE.defaultBlockState(), new BlockPos(7, 2, 7), player, both);
        assertTrue(only(ingots, Items.IRON_INGOT) && count(ingots, Items.IRON_INGOT) == 2, "Smashing and Smelting: iron ore should drop two iron ingots: " + ingots);

        // Silk Touch turns all of it off, as in 1.12.
        ItemStack silk = enchanted(Items.DIAMOND_PICKAXE, "ensorcellation:smashing");
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        List<ItemStack> ore = harvest(helper, Blocks.IRON_ORE.defaultBlockState(), new BlockPos(4, 2, 7), player, silk);
        assertTrue(only(ore, Items.IRON_ORE), "With Silk Touch, Smashing must not apply: " + ore);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void prospectingFindsThingsInStone(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(4, 2, 4));
        int chance = ProspectingEnchantment.chance;
        ProspectingEnchantment.chance = 100;
        try {
            ItemStack pick = enchanted(Items.IRON_PICKAXE, "ensorcellation:prospecting");
            List<ItemStack> stone = harvest(helper, Blocks.STONE.defaultBlockState(), new BlockPos(1, 2, 1), player, pick);
            assertTrue(count(stone, Items.COBBLESTONE) == 1 && stone.size() >= 2, "Prospecting at 100%: stone should drop its cobblestone and a find: " + stone);
            List<ItemStack> netherrack = harvest(helper, Blocks.NETHERRACK.defaultBlockState(), new BlockPos(7, 2, 1), player, pick);
            assertTrue(count(netherrack, Items.NETHERRACK) == 1 && netherrack.size() >= 2, "Prospecting at 100%: netherrack should drop itself and a find: " + netherrack);
            List<ItemStack> dirt = harvest(helper, Blocks.DIRT.defaultBlockState(), new BlockPos(1, 2, 7), player, pick);
            assertTrue(only(dirt, Items.DIRT) && dirt.size() == 1, "Prospecting must only work on natural stone: " + dirt);
            List<ItemStack> plain = harvest(helper, Blocks.STONE.defaultBlockState(), new BlockPos(7, 2, 7), player, new ItemStack(Items.IRON_PICKAXE));
            assertTrue(only(plain, Items.COBBLESTONE), "A pickaxe without Prospecting found something: " + plain);
        } finally {
            ProspectingEnchantment.chance = chance;
        }
        // Both loot tables load and roll.
        for (BlockState state : List.of(Blocks.DEEPSLATE.defaultBlockState(), Blocks.BASALT.defaultBlockState())) {
            List<ItemStack> roll = HarvestEvents.rollProspecting(state, helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 1)), player, new ItemStack(Items.IRON_PICKAXE));
            assertTrue(roll.size() == 1 && !roll.get(0).isEmpty(), "Prospecting's loot table for " + state + " rolled " + roll);
        }
        helper.succeed();
    }

    private static FishingHook hook(GameTestHelper helper, ServerPlayer angler, Entity target) {

        FishingHook hook = new FishingHook(angler, helper.getLevel(), 0, 0);
        helper.getLevel().addFreshEntity(hook);
        ((FishingHookAccessor) hook).thermalgametest$setHookedEntity(target);
        return hook;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void mobCaptureCatchesReeledInMobsInSpawnEggs(GameTestHelper helper) {

        int base = MobCaptureEnchantment.captureBase;
        int perLevel = MobCaptureEnchantment.captureLevel;
        try {
            ServerPlayer angler = serverPlayer(helper, new BlockPos(1, 2, 1));
            ItemStack rod = new ItemStack(Items.FISHING_ROD);
            rod.enchant(enchantment("ensorcellation:mob_capture"), 2);
            angler.setItemInHand(InteractionHand.MAIN_HAND, rod);

            // Never catches at 0%: the rod pulls the cow as usual.
            MobCaptureEnchantment.captureBase = 0;
            MobCaptureEnchantment.captureLevel = 0;
            Cow kept = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
            hook(helper, angler, kept).retrieve(rod);
            assertTrue(kept.isAlive(), "At 0% Mob Capture still caught the cow");

            MobCaptureEnchantment.captureBase = 100;
            assertTrue(MobCaptureEnchantment.captureChance(2) >= 100, "The test capture chance should be 100%");
            Cow cow = helper.spawn(EntityType.COW, new BlockPos(6, 2, 6));
            cow.setCustomName(Component.literal("Bessie"));
            cow.setHealth(6.0F);
            hook(helper, angler, cow).retrieve(rod);
            assertTrue(cow.isRemoved(), "Mob Capture at 100% did not catch the cow");

            List<ItemEntity> eggs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(6, 2, 6))).inflate(3.0D), e -> e.getItem().is(Items.COW_SPAWN_EGG));
            assertTrue(eggs.size() == 1, "The caught cow should drop one cow spawn egg, found " + eggs);
            ItemStack egg = eggs.get(0).getItem();
            CompoundTag data = egg.getTagElement("EntityTag");
            assertTrue(data != null && !data.contains("UUID") && !data.contains("Pos"), "The egg should carry the cow's data without its UUID and position: " + data);
            assertTrue(eggs.get(0).getDeltaMovement().horizontalDistanceSqr() > 0.0D, "The egg should fly towards the angler");

            // The egg spawns the same cow (name and health) at the new place.
            BlockPos spawnAt = helper.absolutePos(new BlockPos(2, 2, 6));
            Entity spawned = EntityType.COW.spawn(helper.getLevel(), egg, angler, spawnAt, MobSpawnType.SPAWN_EGG, true, false);
            assertTrue(spawned instanceof Cow, "The egg did not spawn a cow");
            Cow back = (Cow) spawned;
            assertTrue(back.hasCustomName() && "Bessie".equals(back.getCustomName().getString()) && Math.abs(back.getHealth() - 6.0F) < 0.01F,
                    "The released cow lost its name or health: " + back.getCustomName() + ", " + back.getHealth());
            assertTrue(back.blockPosition().closerThan(spawnAt, 2.0D), "The released cow should appear where the egg was used, not where it was caught: " + back.blockPosition());

            // Bosses and blacklisted mobs (and mobs without an egg) cannot be caught.
            ElderGuardian guardian = helper.spawn(EntityType.ELDER_GUARDIAN, new BlockPos(1, 2, 6));
            assertTrue(MobCaptureEnchantment.eggFor(guardian, angler) == null, "An elder guardian (boss) could be caught");
            hook(helper, angler, guardian).retrieve(rod);
            assertTrue(guardian.isAlive(), "Mob Capture caught a blacklisted elder guardian");
            guardian.discard();
        } finally {
            MobCaptureEnchantment.captureBase = base;
            MobCaptureEnchantment.captureLevel = perLevel;
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void soulSpeedWorksOnHorseArmor(GameTestHelper helper) {

        assertTrue(VanillaOverrides.get(Enchantments.SOUL_SPEED) instanceof SoulSpeedEnchantmentImp soulSpeed && soulSpeed.worksOnHorses(), "Soul Speed should have its horse armor override");
        ItemStack armor = new ItemStack(Items.DIAMOND_HORSE_ARMOR);
        assertTrue(Enchantments.SOUL_SPEED.canEnchant(armor), "Soul Speed cannot go on horse armor (anvil)");
        assertTrue(Enchantments.SOUL_SPEED.canEnchant(new ItemStack(Items.DIAMOND_BOOTS)) && !Enchantments.SOUL_SPEED.canEnchant(new ItemStack(Items.DIAMOND_CHESTPLATE)), "Soul Speed lost its vanilla items");
        armor.enchant(Enchantments.SOUL_SPEED, 3);

        for (int x = 0; x < 7; ++x) {
            for (int z = 0; z < 7; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.SOUL_SAND);
            }
        }
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(1, 2, 1));
        Horse plain = helper.spawn(EntityType.HORSE, new BlockPos(5, 2, 5));
        for (Horse h : List.of(horse, plain)) {
            h.setTamed(true);
            h.setNoAi(true);
        }
        horse.getSlot(401).set(armor);
        plain.getSlot(401).set(new ItemStack(Items.DIAMOND_HORSE_ARMOR));
        assertTrue(horse.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_HORSE_ARMOR), "The horse is not wearing its armor in the chest slot");
        assertTrue(EnchantmentHelper.hasSoulSpeed(horse), "A horse with Soul Speed horse armor does not have Soul Speed");
        assertTrue(!EnchantmentHelper.hasSoulSpeed(plain), "A horse with plain horse armor has Soul Speed");

        helper.runAfterDelay(3, () -> {
            // Moving to a new block makes vanilla's LivingEntity#onChangedBlock add the Soul Speed boost.
            horse.teleportTo(horse.getX() + 1.0D, horse.getY(), horse.getZ() + 1.0D);
            plain.teleportTo(plain.getX() - 1.0D, plain.getY(), plain.getZ() - 1.0D);
            helper.runAfterDelay(3, () -> {
                AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
                AttributeInstance plainSpeed = plain.getAttribute(Attributes.MOVEMENT_SPEED);
                UUID soulSpeed = UUID.fromString("87f46a96-686f-4796-b035-22e16ee9e038");
                assertTrue(speed.getModifier(soulSpeed) != null, "The horse on soul sand got no Soul Speed boost: " + speed.getModifiers());
                assertTrue(plainSpeed.getModifier(soulSpeed) == null, "The plain horse got a Soul Speed boost");
                assertTrue(speed.getValue() - speed.getBaseValue() > 0.03D, "Soul Speed III should add more than 0.03 speed: " + speed.getValue() + " base " + speed.getBaseValue());
                helper.succeed();
            });
        });
    }
    // endregion

    // region REDSTONE ARSENAL: FLUX HOE
    private static ItemStack fluxHoe(int energy, boolean empowered) {

        ItemStack hoe = new ItemStack(item("redstone_arsenal:flux_hoe"));
        ((cofh.lib.api.item.IEnergyContainerItem) hoe.getItem()).setEnergyStored(hoe, energy);
        ((cofh.redstonearsenal.item.IMultiModeFluxItem) hoe.getItem()).setMode(hoe, empowered ? 1 : 0);
        return hoe;
    }

    private static int energy(ItemStack stack) {

        return ((cofh.lib.api.item.IEnergyContainerItem) stack.getItem()).getEnergyStored(stack);
    }

    private static net.minecraft.world.InteractionResult till(GameTestHelper helper, ServerPlayer player, ItemStack hoe, BlockPos relative) {

        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockPos pos = helper.absolutePos(relative);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.5, 0), net.minecraft.core.Direction.UP, pos, false);
        return hoe.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxHoeIsRegisteredAndCraftable(GameTestHelper helper) {

        ItemStack hoe = new ItemStack(item("redstone_arsenal:flux_hoe"));
        assertTrue(hoe.getItem() instanceof net.minecraft.world.item.HoeItem, "The Flux Hoe should be a hoe");
        assertTrue(team.reborn.energy.api.EnergyStorage.ITEM.find(hoe, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withInitial(hoe)) != null, "The Flux Hoe exposes no energy storage");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("redstone_arsenal", "flux_hoe")).isPresent(), "The Flux Hoe has no recipe");
        assertTrue(hoe.is(net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags.HOES), "The Flux Hoe is not in #c:hoes");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxHoeTillsOneOrNineBlocks(GameTestHelper helper) {

        for (int x = 0; x < 9; ++x) {
            for (int z = 0; z < 5; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        ServerPlayer player = serverPlayer(helper, new BlockPos(4, 2, 6));

        // Uncharged: nothing.
        ItemStack empty = fluxHoe(0, false);
        assertTrue(till(helper, player, empty, new BlockPos(1, 1, 1)) == net.minecraft.world.InteractionResult.PASS, "An uncharged Flux Hoe tilled");
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(1, 1, 1));

        // Quelled: one block, 500 RF.
        ItemStack quelled = fluxHoe(100000, false);
        till(helper, player, quelled, new BlockPos(1, 1, 1));
        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(1, 1, 1));
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(2, 1, 1));
        assertTrue(energy(quelled) == 100000 - cofh.redstonearsenal.item.IFluxItem.ENERGY_PER_USE, "A quelled till should cost 500 RF, left " + energy(quelled));

        // Empowered: the 3x3 around the clicked block, 2000 RF; a block with something on top stays dirt.
        helper.setBlock(new BlockPos(7, 2, 3), Blocks.STONE);
        ItemStack empowered = fluxHoe(100000, true);
        till(helper, player, empowered, new BlockPos(6, 1, 2));
        for (BlockPos pos : BlockPos.betweenClosed(5, 1, 1, 7, 1, 3)) {
            if (pos.getX() == 7 && pos.getZ() == 3) {
                helper.assertBlockPresent(Blocks.DIRT, pos);
            } else {
                helper.assertBlockPresent(Blocks.FARMLAND, pos);
            }
        }
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 2));
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(8, 1, 2));
        assertTrue(energy(empowered) == 100000 - cofh.redstonearsenal.item.IFluxItem.ENERGY_PER_USE_EMPOWERED, "An empowered till should cost 2000 RF, left " + energy(empowered));

        // Empowered on an untillable block: nothing, no energy.
        ItemStack again = fluxHoe(100000, true);
        assertTrue(till(helper, player, again, new BlockPos(7, 2, 3)) == net.minecraft.world.InteractionResult.PASS && energy(again) == 100000, "Tilling stone did something");
        helper.succeed();
    }
    // endregion

    // region ARCHER'S PARADOX: QUIVER AND FLETCHER TRADES
    private static ItemStack quiver(ItemStack... slots) {

        ItemStack quiver = new ItemStack(item("archers_paradox:quiver"));
        cofh.archersparadox.item.QuiverItem item = (cofh.archersparadox.item.QuiverItem) quiver.getItem();
        cofh.lib.inventory.SimpleItemInv inv = item.getContainerInventory(quiver);
        for (int i = 0; i < slots.length; ++i) {
            inv.set(i, slots[i]);
        }
        inv.write(item.getOrCreateInvTag(quiver));
        item.onContainerInventoryChanged(quiver);
        return quiver;
    }

    private static int arrowsIn(ItemStack quiver, int slot) {

        return ((cofh.archersparadox.item.QuiverItem) quiver.getItem()).getContainerInventory(quiver).get(slot).getCount();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void quiverIsRegisteredAndCraftable(GameTestHelper helper) {

        ItemStack quiver = new ItemStack(item("archers_paradox:quiver"));
        assertTrue(quiver.getItem() instanceof cofh.lib.api.item.IArcheryAmmoItem, "The Quiver is not CoFH archery ammo");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("archers_paradox", "quiver")).isPresent(), "The Quiver has no recipe");
        for (String slot : List.of("chest/back", "legs/belt")) {
            assertTrue(quiver.is(net.minecraft.tags.TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("trinkets", slot))), "The Quiver cannot go in the Trinkets " + slot + " slot");
        }
        assertTrue(quiver.getItem() != item("thermal:potion_quiver") && quiver.getItem() != item("redstone_arsenal:flux_quiver"), "The Quiver should be its own item");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void quiverFiresTheSelectedArrow(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(2, 2, 2));
        player.getInventory().clearContent();
        ItemStack quiver = quiver(ItemStack.EMPTY, new ItemStack(item("archers_paradox:quartz_arrow"), 4), new ItemStack(Items.ARROW, 2));
        cofh.archersparadox.item.QuiverItem item = (cofh.archersparadox.item.QuiverItem) quiver.getItem();
        player.getInventory().setItem(9, quiver);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);

        // Slot 1 (the selected slot 0 is empty, so the next one with arrows): a quartz arrow.
        assertTrue(item.getAmmoSlot(quiver) == 1, "An empty selected slot should fall through to slot 2, got " + item.getAmmoSlot(quiver));
        ItemStack found = cofh.core.util.helpers.ArcheryHelper.findAmmo(player, bow);
        assertTrue(found == quiver, "A bow does not find the Quiver in the inventory: " + found);
        // A vanilla bow released after a full draw (BowItemMixin hands the shot to ArcheryHelper for CoFH ammo).
        player.startUsingItem(InteractionHand.MAIN_HAND);
        bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration() - 20);
        assertTrue(arrowsIn(quiver, 1) == 3, "Firing should take one quartz arrow from the quiver, left " + arrowsIn(quiver, 1));
        List<net.minecraft.world.entity.projectile.AbstractArrow> shot = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, player.getBoundingBox().inflate(4.0D));
        assertTrue(shot.size() == 1 && shot.get(0) instanceof cofh.archersparadox.entity.projectile.QuartzArrow, "The bow should have shot one Quartz Arrow: " + shot);
        shot.forEach(Entity::discard);

        // Select slot 3: plain arrows.
        item.setMode(quiver, 2);
        cofh.core.util.helpers.ArcheryHelper.fireArrow(bow, quiver, player, 20, helper.getLevel());
        assertTrue(arrowsIn(quiver, 2) == 1 && arrowsIn(quiver, 1) == 3, "Slot 3 selected: one plain arrow should be used");
        List<net.minecraft.world.entity.projectile.AbstractArrow> plain = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, player.getBoundingBox().inflate(4.0D));
        assertTrue(plain.size() == 1 && plain.get(0).getType() == EntityType.ARROW, "A plain arrow should have been shot: " + plain);
        plain.forEach(Entity::discard);

        // Infinity covers plain arrows only.
        ItemStack infinity = new ItemStack(Items.BOW);
        infinity.enchant(Enchantments.INFINITY_ARROWS, 1);
        assertTrue(item.isInfinite(quiver, infinity, player), "Infinity should cover the Quiver's plain arrows");
        item.setMode(quiver, 1);
        assertTrue(!item.isInfinite(quiver, infinity, player), "Infinity covered Quartz Arrows");

        // Emptied: the bow no longer finds it.
        ItemStack empty = quiver();
        assertTrue(item.isEmpty(empty, player) && !item.hasArrows(empty), "An empty quiver has ammo");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void quiverMenuTakesOnlyArrows(GameTestHelper helper) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(2, 2, 2));
        player.getInventory().clearContent();
        ItemStack quiver = quiver();
        player.setItemInHand(InteractionHand.MAIN_HAND, quiver);
        cofh.archersparadox.inventory.container.QuiverContainer menu = new cofh.archersparadox.inventory.container.QuiverContainer(1, player.getInventory(), player);
        assertTrue(menu.getContainerInventorySize() == 5 && menu.slots.size() == 5 + 36, "The quiver menu should have 5 slots and the player inventory, has " + menu.slots.size());
        assertTrue(menu.slots.get(0).mayPlace(new ItemStack(Items.SPECTRAL_ARROW)) && menu.slots.get(4).mayPlace(new ItemStack(item("archers_paradox:frost_arrow"))), "The quiver refuses arrows");
        assertTrue(!menu.slots.get(0).mayPlace(new ItemStack(Items.STONE)) && !menu.slots.get(0).mayPlace(new ItemStack(Items.STICK)), "The quiver takes non-arrows");
        menu.slots.get(3).set(new ItemStack(Items.TIPPED_ARROW, 7));
        menu.removed(player);
        assertTrue(arrowsIn(quiver, 3) == 7, "Arrows put in the menu were not saved in the quiver");
        assertTrue(menu.stillValid(player), "The menu should stay open while the quiver is held");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fletchersSellArchersParadoxArrows(GameTestHelper helper) {

        net.minecraft.world.entity.npc.Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        it.unimi.dsi.fastutil.ints.Int2ObjectMap<net.minecraft.world.entity.npc.VillagerTrades.ItemListing[]> trades = net.minecraft.world.entity.npc.VillagerTrades.TRADES.get(net.minecraft.world.entity.npc.VillagerProfession.FLETCHER);
        java.util.Map<Integer, List<String>> expected = java.util.Map.of(
                1, List.of("training_arrow"),
                2, List.of("prismarine_arrow", "quartz_arrow", "slime_arrow"),
                3, List.of("blaze_arrow", "frost_arrow", "lightning_arrow"),
                4, List.of("challenge_arrow"),
                5, List.of("phantasmal_arrow"));
        boolean enabled = cofh.archersparadox.event.APCommonSetupEvents.enableFletcherTrades;
        try {
            cofh.archersparadox.event.APCommonSetupEvents.enableFletcherTrades = true;
            for (var entry : expected.entrySet()) {
                List<String> sold = new ArrayList<>();
                for (net.minecraft.world.entity.npc.VillagerTrades.ItemListing listing : trades.get((int) entry.getKey())) {
                    net.minecraft.world.item.trading.MerchantOffer offer = listing.getOffer(villager, villager.getRandom());
                    if (offer != null && Registry.ITEM.getKey(offer.getResult().getItem()).getNamespace().equals("archers_paradox")) {
                        assertTrue(offer.getBaseCostA().is(Items.EMERALD) && offer.getCostB().is(Items.ARROW), "An Archer's Paradox trade should take emeralds and arrows: " + offer.getBaseCostA() + " + " + offer.getCostB());
                        sold.add(Registry.ITEM.getKey(offer.getResult().getItem()).getPath());
                    }
                }
                assertTrue(sold.containsAll(entry.getValue()) && sold.size() == entry.getValue().size(), "Fletcher level " + entry.getKey() + " should sell " + entry.getValue() + ", sells " + sold);
            }
            cofh.archersparadox.event.APCommonSetupEvents.enableFletcherTrades = false;
            for (net.minecraft.world.entity.npc.VillagerTrades.ItemListing listing : trades.get(1)) {
                net.minecraft.world.item.trading.MerchantOffer offer = listing.getOffer(villager, villager.getRandom());
                assertTrue(offer == null || !Registry.ITEM.getKey(offer.getResult().getItem()).getNamespace().equals("archers_paradox"), "With Enable Fletcher Trades off, a fletcher still sells " + (offer == null ? "" : offer.getResult()));
            }
        } finally {
            cofh.archersparadox.event.APCommonSetupEvents.enableFletcherTrades = enabled;
        }
        villager.discard();
        helper.succeed();
    }
    // endregion

    // region THERMAL INNOVATION: FLUXHOOK
    private static ItemStack grapple(int energy) {

        ItemStack grapple = new ItemStack(item("thermal:flux_grapple"));
        ((cofh.lib.api.item.IEnergyContainerItem) grapple.getItem()).setEnergyStored(grapple, energy);
        return grapple;
    }

    /** A stone wall across the test area at z = 8. */
    private static void wall(GameTestHelper helper) {

        for (int x = 0; x <= 4; ++x) {
            for (int y = 1; y <= 6; ++y) {
                helper.setBlock(new BlockPos(x, y, 8), Blocks.STONE);
            }
        }
    }

    private static ServerPlayer grappler(GameTestHelper helper, ItemStack grapple, float pitch) {

        ServerPlayer player = serverPlayer(helper, new BlockPos(2, 2, 1));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 1));
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, pitch);
        player.setYHeadRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, grapple);
        return player;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxhookIsRegisteredAndCraftable(GameTestHelper helper) {

        ItemStack grapple = new ItemStack(item("thermal:flux_grapple"));
        assertTrue(grapple.getItem() instanceof cofh.thermal.innovation.item.RFGrappleItem, "thermal:flux_grapple is not the Fluxhook");
        item("thermal:grapple_hook");
        assertTrue(Registry.ENTITY_TYPE.containsKey(new ResourceLocation("thermal", "flux_grapple")), "The Fluxhook's hook entity is not registered");
        for (String recipe : List.of("flux_grapple", "grapple_hook")) {
            assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermal", recipe)).isPresent(), "Missing recipe thermal:" + recipe);
        }
        assertTrue(team.reborn.energy.api.EnergyStorage.ITEM.find(grapple, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withInitial(grapple)) != null, "The Fluxhook exposes no energy storage");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxhookPullsTowardsTheBlockItHooks(GameTestHelper helper) {

        wall(helper);
        ItemStack grapple = grapple(50000);
        cofh.thermal.innovation.item.RFGrappleItem item = (cofh.thermal.innovation.item.RFGrappleItem) grapple.getItem();
        ServerPlayer player = grappler(helper, grapple, 0.0F);
        assertTrue(grapple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "The Fluxhook did not fire");
        assertTrue(energy(grapple) == 50000 - item.getEnergyPerUse(), "Firing should cost " + item.getEnergyPerUse() + " RF, left " + energy(grapple));
        cofh.thermal.innovation.entity.GrappleHook hook = cofh.thermal.innovation.entity.GrappleHook.getHook(player);
        assertTrue(hook != null, "No hook entity after firing");
        helper.startSequence()
                .thenWaitUntil(() -> assertTrue(hook.getState() == cofh.thermal.innovation.entity.GrappleHook.HookState.HOOKED_BLOCK, "The hook has not hooked the wall: " + hook.getState() + " at " + hook.position()))
                .thenWaitUntil(() -> assertTrue(player.getDeltaMovement().z > 0.5D, "The hooked cable does not pull the player towards the wall: " + player.getDeltaMovement()))
                .thenExecute(() -> {
                    assertTrue(Math.abs(hook.getZ() - (helper.absolutePos(new BlockPos(2, 2, 8)).getZ())) < 0.2D, "The hook should sit on the wall's face, is at z " + hook.getZ());
                    assertTrue(energy(grapple) < 50000 - item.getEnergyPerUse(), "Pulling should cost energy per tick");
                    // Using it again recalls the hook.
                    grapple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
                    assertTrue(hook.getState() == cofh.thermal.innovation.entity.GrappleHook.HookState.RETRACT, "A second use should recall the hook");
                })
                .thenWaitUntil(() -> assertTrue(hook.isRemoved(), "The recalled hook did not come back"))
                .thenExecute(() -> assertTrue(player.getCooldowns().isOnCooldown(item), "The Fluxhook should reload after its hook returns"))
                .thenSucceed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxhookNeedsEnergyAndComesBackAtItsReach(GameTestHelper helper) {

        ServerPlayer empty = grappler(helper, grapple(100), 0.0F);
        assertTrue(!empty.getMainHandItem().use(helper.getLevel(), empty, InteractionHand.MAIN_HAND).getResult().consumesAction(), "A Fluxhook without 200 RF fired");
        assertTrue(cofh.thermal.innovation.entity.GrappleHook.getHook(empty) == null, "An uncharged Fluxhook made a hook");

        // Fired up into the open sky: it flies out to its reach and returns.
        ItemStack grapple = grapple(50000);
        ServerPlayer player = grappler(helper, grapple, -60.0F);
        grapple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        cofh.thermal.innovation.entity.GrappleHook hook = cofh.thermal.innovation.entity.GrappleHook.getHook(player);
        assertTrue(hook != null, "No hook");
        Vec3 start = player.getEyePosition();
        double[] farthest = {0};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    farthest[0] = Math.max(farthest[0], hook.position().distanceTo(start));
                    assertTrue(hook.getState() == cofh.thermal.innovation.entity.GrappleHook.HookState.RETRACT, "The hook has not turned back yet");
                })
                .thenWaitUntil(() -> assertTrue(hook.isRemoved(), "The hook did not return"))
                .thenExecute(() -> assertTrue(farthest[0] >= cofh.thermal.innovation.item.RFGrappleItem.BASE_REACH - 3 && farthest[0] <= cofh.thermal.innovation.item.RFGrappleItem.BASE_REACH + 3,
                        "The hook should turn back at its 24 block reach, went " + farthest[0]))
                .thenSucceed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxhookPullsHookedMobsAndOwnerTogether(GameTestHelper helper) {

        ItemStack grapple = grapple(50000);
        ServerPlayer player = grappler(helper, grapple, 12.0F);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 6));
        cow.setNoAi(true);
        grapple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        cofh.thermal.innovation.entity.GrappleHook hook = cofh.thermal.innovation.entity.GrappleHook.getHook(player);
        assertTrue(hook != null, "No hook");
        double share = cofh.thermal.innovation.entity.GrappleHook.proportion(player, cow);
        assertTrue(share > 0.0D && share < 1.0D, "A player and a cow should share the pull, got " + share);
        helper.startSequence()
                .thenWaitUntil(() -> assertTrue(hook.getState() == cofh.thermal.innovation.entity.GrappleHook.HookState.HOOKED_ENTITY && hook.getHookedEntity() == cow, "The hook did not catch the cow: " + hook.getState()))
                .thenWaitUntil(() -> {
                    assertTrue(player.getDeltaMovement().z > 0.0D, "The player is not pulled towards the cow: " + player.getDeltaMovement());
                    assertTrue(cow.getDeltaMovement().z < 0.0D, "The cow is not pulled towards the player: " + cow.getDeltaMovement());
                })
                .thenSucceed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxhookTetherHoldsAndReelsIn(GameTestHelper helper) {

        wall(helper);
        ItemStack grapple = grapple(50000);
        cofh.thermal.innovation.item.RFGrappleItem item = (cofh.thermal.innovation.item.RFGrappleItem) grapple.getItem();
        item.setMode(grapple, 1);
        ServerPlayer player = grappler(helper, grapple, 0.0F);
        grapple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        cofh.thermal.innovation.entity.GrappleHook hook = cofh.thermal.innovation.entity.GrappleHook.getHook(player);
        assertTrue(hook != null, "No hook");
        double[] length = {0};
        int[] energy = {0};
        helper.startSequence()
                .thenWaitUntil(() -> assertTrue(hook.getState() == cofh.thermal.innovation.entity.GrappleHook.HookState.HOOKED_BLOCK, "The hook has not hooked the wall"))
                .thenExecuteAfter(3, () -> {
                    // Slack: the player has not moved past the cable's length, so nothing pulls and nothing is spent.
                    assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "A slack tether pulled the player: " + player.getDeltaMovement());
                    length[0] = hook.getLength();
                    energy[0] = energy(grapple);
                    // Step back three blocks: the cable goes taut and pulls the player back.
                    player.moveTo(player.getX(), player.getY(), player.getZ() - 3.0D, 0.0F, 0.0F);
                })
                .thenExecuteAfter(2, () -> {
                    assertTrue(player.getDeltaMovement().z > 0.0D, "A taut tether did not pull the player back: " + player.getDeltaMovement());
                    assertTrue(Math.abs(hook.getLength() - length[0]) < 1.0E-6D && energy(grapple) == energy[0], "Holding the tether should neither reel in nor use energy");
                    player.setShiftKeyDown(true);
                })
                .thenExecuteAfter(4, () -> {
                    assertTrue(hook.getLength() < length[0] - 0.5D, "Sneaking did not reel the tether in: " + hook.getLength() + " from " + length[0]);
                    assertTrue(energy(grapple) < energy[0], "Reeling in should use energy");
                    // Switching away from the Fluxhook drops the hook.
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> assertTrue(hook.isRemoved(), "The hook stayed after the Fluxhook left the hand"))
                .thenSucceed();
    }
    // endregion

    // region THERMAL INNOVATION: WIRELESS CHARGER
    @GameTest (template = EMPTY_STRUCTURE)
    public void wirelessChargerIsRegisteredAndCraftable(GameTestHelper helper) {

        Block block = Registry.BLOCK.get(new ResourceLocation("thermal", "wireless_charger"));
        assertTrue(block != Blocks.AIR, "thermal:wireless_charger is not registered");
        item("thermal:wireless_charger");
        assertTrue(Registry.BLOCK_ENTITY_TYPE.containsKey(new ResourceLocation("thermal", "wireless_charger")), "The Wireless Charger has no block entity type");
        assertTrue(Registry.MENU.containsKey(new ResourceLocation("thermal", "wireless_charger")), "The Wireless Charger has no menu");
        assertTrue(helper.getLevel().getRecipeManager().byKey(new ResourceLocation("thermal", "wireless_charger")).isPresent(), "The Wireless Charger has no recipe");
        assertTrue(block.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "The Wireless Charger is not mineable with a pickaxe");
        assertTrue(helper.getLevel().getServer().getLootTables().get(block.getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "The Wireless Charger has no loot table");
        helper.setBlock(new BlockPos(1, 2, 1), block);
        assertTrue(helper.getBlockEntity(new BlockPos(1, 2, 1)) instanceof cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity, "The placed Wireless Charger has no block entity");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void wirelessChargerChargesItemsOfNearbyPlayers(GameTestHelper helper) {

        BlockPos chargerPos = new BlockPos(2, 2, 2);
        helper.setBlock(chargerPos, Registry.BLOCK.get(new ResourceLocation("thermal", "wireless_charger")));
        cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity charger = (cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity) helper.getBlockEntity(chargerPos);
        charger.getEnergyStorage().setEnergyStored(400000);
        assertTrue(charger.getRadius() == cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity.RADIUS, "The charger's base radius should be 4");

        ServerPlayer near = serverPlayer(helper, new BlockPos(2, 2, 5));
        near.getInventory().clearContent();
        ItemStack capacitor = new ItemStack(item("thermal:flux_capacitor"));
        ItemStack helmet = new ItemStack(item("redstone_arsenal:flux_helmet"));
        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        near.getInventory().setItem(12, capacitor);
        near.setItemSlot(EquipmentSlot.HEAD, helmet);
        near.setItemSlot(EquipmentSlot.OFFHAND, drill);
        near.getInventory().setItem(13, new ItemStack(Items.DIRT));
        ServerPlayer far = serverPlayer(helper, new BlockPos(2, 2, 12));
        far.getInventory().clearContent();
        ItemStack farCapacitor = new ItemStack(item("thermal:flux_capacitor"));
        far.getInventory().setItem(9, farCapacitor);

        ServerLevel level = helper.getLevel();
        level.addNewPlayer(near);
        level.addNewPlayer(far);
        Runnable cleanup = () -> {
            level.removePlayerImmediately(near, Entity.RemovalReason.DISCARDED);
            level.removePlayerImmediately(far, Entity.RemovalReason.DISCARDED);
        };
        int[] maxTransfer = {0};
        try {
            helper.startSequence()
                    .thenWaitUntil(() -> {
                        maxTransfer[0] = Math.max(maxTransfer[0], charger.getLastTransfer());
                        ItemStack heldCapacitor = near.getInventory().getItem(12);
                        assertTrue(energy(heldCapacitor) > 0 && energy(near.getItemBySlot(EquipmentSlot.HEAD)) > 0 && energy(near.getItemBySlot(EquipmentSlot.OFFHAND)) > 0,
                                "The charger has not charged the nearby player's inventory, helmet and off hand yet (charger " + charger.getEnergyStorage().getEnergyStored()
                                        + " RF, max out " + charger.getEnergyStorage().getMaxExtract() + ", last " + charger.getLastTransfer() + ", players in area "
                                        + level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, charger.getArea()).size() + ", rs " + charger.redstoneControl().getState()
                                        + ", items " + energy(near.getInventory().getItem(12)) + "/" + energy(near.getItemBySlot(EquipmentSlot.HEAD)) + "/" + energy(near.getItemBySlot(EquipmentSlot.OFFHAND)) + ")");
                    })
                    .thenExecute(() -> {
                        assertTrue(energy(far.getInventory().getItem(9)) == 0, "A player 10 blocks away was charged (radius 4)");
                        assertTrue(charger.getEnergyStorage().getEnergyStored() < 400000, "The charger did not spend energy");
                        assertTrue(maxTransfer[0] <= charger.getMaxSpeed(), "The charger sent " + maxTransfer[0] + " RF in a tick, above its " + charger.getMaxSpeed() + " RF/t");
                        assertTrue(charger.getLastPlayers() <= 1, "Only one player is in range");
                        assertTrue(helper.getBlockState(chargerPos).getValue(cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE), "The charger should be active while charging");
                        // An Area augment widens the cube by one block each way.
                        charger.getItemInv().set(1, new ItemStack(item("thermal:area_radius_augment")));
                        charger.onInventoryChanged(1);
                        assertTrue(charger.getRadius() == cofh.thermal.innovation.block.entity.WirelessChargerBlockEntity.RADIUS + 1, "An Area augment should add 1 to the radius, got " + charger.getRadius());
                        // Empty: nothing more is sent and it goes idle.
                        charger.getEnergyStorage().setEnergyStored(0);
                    })
                    .thenExecuteAfter(3, () -> {
                        assertTrue(charger.getLastTransfer() == 0 && !helper.getBlockState(chargerPos).getValue(cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE), "An empty charger should be idle");
                        cleanup.run();
                    })
                    .thenSucceed();
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }
    }
    // endregion

}
