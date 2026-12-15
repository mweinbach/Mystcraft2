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

}
