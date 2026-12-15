package cofh.gametest;

import cofh.thermalfoundation.init.TFEquipment;
import cofh.thermalfoundation.item.equipment.ItemBowLegacy;
import cofh.thermalfoundation.item.equipment.ItemFishingRodLegacy;
import cofh.thermalfoundation.item.equipment.ItemShieldLegacy;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.HorseArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Thermal Foundation 1.12 equipment: every item registers with 1.12's numbers, the bows shoot, the shears shear, the
 * shields block, the fishing rods cast, the horse armor protects and the recipes load (aluminum and platinum only with
 * their ingot).
 */
public class ThermalFoundationEquipmentGameTests implements FabricGameTest {

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Item item(String path) {

        ResourceLocation id = new ResourceLocation("thermalfoundation", path);
        assertTrue(Registry.ITEM.containsKey(id), "Missing item " + id);
        return Registry.ITEM.get(id);
    }

    private static ItemStack stack(String path) {

        return new ItemStack(item(path));
    }

    private static double attribute(Item item, Attribute attribute) {

        return item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND).get(attribute).stream().mapToDouble(AttributeModifier::getAmount).sum();
    }

    private static void assertNear(double actual, double expected, String what) {

        assertTrue(Math.abs(actual - expected) < 1.0E-4, what + " is " + actual + ", expected " + expected);
    }

    /** A survival server player standing on {@code feet}, with an unconnected network handler. */
    private static ServerPlayer player(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "tf_equipment_test"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        return player;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void equipmentRegistersEveryItemNoDuplicates(GameTestHelper helper) {

        List<String> ids = TFEquipment.ids();
        // 5 full sets of 12 (aluminum, platinum, steel; iridium and mithril finished by the port), 14 metals x 5 (bow,
        // rod, shears, shield, horse armor), iron/gold/diamond bow, rod, shield + gold/diamond shears.
        assertTrue(ids.size() == 60 + 70 + 11, "Expected 141 equipment items, registered " + ids.size());
        for (String id : ids) {
            item(id);
            // Tools Complement's sets are not duplicated.
            assertTrue(!Registry.ITEM.containsKey(new ResourceLocation("tools_complement", id)), "thermalfoundation:" + id + " duplicates tools_complement:" + id);
        }
        for (String metal : List.of("copper", "tin", "silver", "lead", "nickel", "electrum", "invar", "bronze", "constantan")) {
            for (String kind : List.of("pickaxe", "sword", "hammer", "helmet")) {
                assertTrue(!Registry.ITEM.containsKey(new ResourceLocation("thermalfoundation", metal + "_" + kind)), "thermalfoundation:" + metal + "_" + kind + " duplicates Tools Complement");
            }
        }
        assertTrue(!Registry.ITEM.containsKey(new ResourceLocation("thermalfoundation", "iron_shears")), "Iron shears are vanilla's");
        assertTrue(stack("steel_pickaxe").getDescriptionId().equals("item.thermalfoundation.tool.steelPickaxe.name"), "Steel pickaxe key " + stack("steel_pickaxe").getDescriptionId());
        assertTrue(stack("aluminum_leggings").getDescriptionId().equals("item.thermalfoundation.armor.aluminumLegs.name"), "Aluminum leggings key");
        assertTrue(stack("nickel_horse_armor").getDescriptionId().equals("item.thermalfoundation.horseArmor.nickel.name"), "Nickel horse armor key");
        assertTrue(stack("mithril_hammer").getDescriptionId().equals("item.thermalfoundation.tool.mithrilHammer.name"), "Mithril hammer key");
        assertTrue(stack("diamond_fishing_rod").getDescriptionId().equals("item.thermalfoundation.tool.diamondFishingRod.name"), "Diamond fishing rod key");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void equipmentKeeps112Numbers(GameTestHelper helper) {

        // Durability: tools maxUses, sickle x4, hammer/excavator x2, bow +325, rod +5, shears -12, shield +275.
        Object[][] expected = {
                {"aluminum_pickaxe", 225}, {"steel_sword", 400}, {"platinum_axe", 1400}, {"aluminum_sickle", 900},
                {"platinum_hammer", 2800}, {"steel_excavator", 800}, {"copper_bow", 500}, {"iron_bow", 575},
                {"diamond_shears", 1549}, {"gold_fishing_rod", 37}, {"tin_shield", 425}, {"electrum_shears", 88},
                {"platinum_chestplate", 16 * 35}, {"steel_boots", 13 * 22}, {"aluminum_helmet", 11 * 12}};
        for (Object[] e : expected) {
            int max = item((String) e[0]).getMaxDamage();
            assertTrue(max == (Integer) e[1], e[0] + " has " + max + " durability, 1.12 had " + e[1]);
        }
        // Armor: 1.12 reduction and toughness.
        ArmorItem chest = (ArmorItem) item("platinum_chestplate");
        assertTrue(chest.getDefense() == 8 && chest.getToughness() == 2.0F, "Platinum chestplate " + chest.getDefense() + "/" + chest.getToughness());
        assertTrue(((ArmorItem) item("steel_leggings")).getDefense() == 5 && ((ArmorItem) item("aluminum_boots")).getDefense() == 1, "Steel leggings / aluminum boots defense");
        // Horse armor protection.
        assertTrue(((HorseArmorItem) item("platinum_horse_armor")).getProtection() == 12 && ((HorseArmorItem) item("copper_horse_armor")).getProtection() == 4, "Horse armor protection");
        // Attack values (total modifiers): sword 3 + damage, axe 8 (level > 0), hammer 10, hoe none.
        assertNear(attribute(item("steel_sword"), Attributes.ATTACK_DAMAGE), 5.5, "Steel sword damage");
        assertNear(attribute(item("aluminum_axe"), Attributes.ATTACK_DAMAGE), 8.0, "Aluminum axe damage");
        assertNear(attribute(item("aluminum_axe"), Attributes.ATTACK_SPEED), -3.2, "Aluminum axe speed");
        assertNear(attribute(item("steel_hammer"), Attributes.ATTACK_DAMAGE), 10.0, "Steel hammer damage");
        assertNear(attribute(item("steel_hammer"), Attributes.ATTACK_SPEED), -3.3, "Steel hammer speed");
        assertNear(attribute(item("platinum_pickaxe"), Attributes.ATTACK_DAMAGE), 5.5, "Platinum pickaxe damage");
        assertNear(attribute(item("aluminum_hoe"), Attributes.ATTACK_DAMAGE), 0.0, "Aluminum hoe damage");
        assertNear(attribute(item("aluminum_hoe"), Attributes.ATTACK_SPEED), -2.0, "Aluminum hoe speed");
        // Enchantability, bow and rod modifiers.
        assertTrue(item("silver_bow").getEnchantmentValue() == 25 && item("platinum_shield").getEnchantmentValue() == 16 && item("electrum_fishing_rod").getEnchantmentValue() == 30, "Enchantability");
        ItemBowLegacy steelBow = (ItemBowLegacy) item("steel_bow");
        Player mock = helper.makeMockPlayer();
        assertNear(steelBow.getDamageModifier(new ItemStack(steelBow), mock), 1.0 + 2.5 / 4, "Steel bow arrow damage");
        assertNear(steelBow.getVelocityModifier(new ItemStack(steelBow), mock), 1.0 + 6.5 / 20, "Steel bow arrow speed");
        assertNear(((ItemBowLegacy) item("copper_bow")).getZoom(), 0.15, "Copper bow zoom");
        assertNear(((ItemBowLegacy) item("electrum_bow")).getZoom(), 0.30, "Electrum bow zoom");
        assertNear(((ItemBowLegacy) item("iron_bow")).getZoom(), 0.2, "Iron bow zoom");
        ItemFishingRodLegacy rod = (ItemFishingRodLegacy) item("platinum_fishing_rod");
        assertTrue(rod.getLuckModifier() == 2 && rod.getSpeedModifier() == 3, "Platinum rod luck/lure " + rod.getLuckModifier() + "/" + rod.getSpeedModifier());
        // Iridium and mithril, finished by the port.
        assertTrue(item("iridium_pickaxe").getMaxDamage() == 1800 && item("mithril_sword").getMaxDamage() == 1000 && item("iridium_hammer").getMaxDamage() == 3600, "Iridium/mithril durability");
        assertTrue(((ArmorItem) item("iridium_chestplate")).getDefense() == 8 && ((ArmorItem) item("iridium_chestplate")).getToughness() == 3.0F && item("iridium_chestplate").getMaxDamage() == 16 * 40, "Iridium chestplate");
        assertTrue(item("mithril_helmet").getEnchantmentValue() == 28 && ((HorseArmorItem) item("iridium_horse_armor")).getProtection() == 13, "Mithril enchantability / iridium horse armor");
        assertNear(attribute(item("iridium_sword"), Attributes.ATTACK_DAMAGE), 7.0, "Iridium sword damage");
        // Repair materials.
        assertTrue(new ItemStack(item("steel_shield")).getItem().isValidRepairItem(new ItemStack(item("steel_shield")), new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "steel_ingot")))), "Steel shield is not repaired with steel");
        assertTrue(item("copper_bow").isValidRepairItem(stack("copper_bow"), new ItemStack(Items.COPPER_INGOT)), "Copper bow is not repaired with copper");
        assertTrue(((cofh.lib.api.item.IItemHooks) item("diamond_shears")).canApplyAtEnchantingTable(stack("diamond_shears"), Enchantments.BLOCK_EFFICIENCY), "Shears take Efficiency at the table");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void reinforcedBowShootsFasterHarderArrows(GameTestHelper helper) {

        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        ItemStack bow = stack("steel_bow");
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.getInventory().add(new ItemStack(Items.ARROW, 4));
        bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration() - 20);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8), a -> a.getOwner() == player);
        assertTrue(arrows.size() == 1, "The bow shot " + arrows.size() + " arrows");
        AbstractArrow arrow = arrows.get(0);
        assertNear(arrow.getBaseDamage(), 2.0 * (1.0 + 2.5 / 4), "Arrow damage");
        assertTrue(Math.abs(arrow.getDeltaMovement().length() - 3.0 * (1.0 + 6.5 / 20)) < 0.2, "Arrow speed " + arrow.getDeltaMovement().length());
        assertTrue(player.getInventory().countItem(Items.ARROW) == 3, "The bow did not use an arrow");
        assertTrue(bow.getDamageValue() == 1, "The bow took " + bow.getDamageValue() + " damage");
        arrow.discard();
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void shearsShearSheepAndCutLeaves(GameTestHelper helper) {

        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(2, 2, 2));
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        ItemStack shears = stack("bronze_shears");
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        player.interactOn(sheep, InteractionHand.MAIN_HAND);
        assertTrue(sheep.isSheared(), "Bronze shears did not shear the sheep");
        assertTrue(shears.getDamageValue() == 1, "Shearing took " + shears.getDamageValue() + " durability");
        // Loot asks for shears: leaves, grass and cobwebs drop themselves.
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        for (Block block : List.of(Blocks.OAK_LEAVES, Blocks.GRASS, Blocks.COBWEB, Blocks.VINE)) {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), level, at, null, player, shears);
            assertTrue(drops.stream().anyMatch(s -> s.is(block.asItem())), Registry.BLOCK.getKey(block) + " dropped " + drops + " for bronze shears");
        }
        assertTrue(shears.getDestroySpeed(Blocks.COBWEB.defaultBlockState()) == 15.0F, "Shears cut cobwebs slowly");
        // Breaking leaves with the shears in survival.
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.OAK_LEAVES);
        assertTrue(player.gameMode.destroyBlock(at), "The shears could not break leaves");
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2));
        assertTrue(items.stream().anyMatch(e -> e.getItem().is(Items.OAK_LEAVES)), "Leaves broken with shears dropped " + items.stream().map(ItemEntity::getItem).toList());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void shieldsBlockAndWear(GameTestHelper helper) {

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 1.5));
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        pig.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        pig.setYHeadRot(0.0F);
        pig.setYBodyRot(0.0F);
        pig.setItemInHand(InteractionHand.MAIN_HAND, stack("platinum_shield"));
        pig.startUsingItem(InteractionHand.MAIN_HAND);
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 3.5));
        helper.runAfterDelay(8, () -> {
            assertTrue(pig.isBlocking(), "The pig does not raise the platinum shield");
            pig.hurt(DamageSource.mobAttack(attacker), 5.0F);
            assertTrue(pig.getHealth() == pig.getMaxHealth(), "The platinum shield did not block: " + pig.getHealth());
            // A player's shield wears as vanilla's: 1 + floor(damage) for hits of 3 or more.
            ServerPlayer player = player(helper, new BlockPos(3, 2, 1));
            ItemStack shield = stack("lead_shield");
            player.setItemInHand(InteractionHand.OFF_HAND, shield);
            player.startUsingItem(InteractionHand.OFF_HAND);
            ((ItemShieldLegacy) shield.getItem()).onBlock(shield, player, DamageSource.mobAttack(attacker), 5.0F);
            assertTrue(shield.getDamageValue() == 6, "The lead shield took " + shield.getDamageValue() + " damage for a hit of 5");
            ((ItemShieldLegacy) shield.getItem()).onBlock(shield, player, DamageSource.mobAttack(attacker), 2.0F);
            assertTrue(shield.getDamageValue() == 6, "A hit under 3 wore the shield");
            assertTrue(net.minecraft.world.entity.Mob.getEquipmentSlotForItem(shield) == EquipmentSlot.OFFHAND, "Shields go in the off hand");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void fishingRodsCastAndReel(GameTestHelper helper) {

        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        ItemStack rod = stack("invar_fishing_rod");
        player.setItemInHand(InteractionHand.MAIN_HAND, rod);
        rod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        assertTrue(player.fishing != null, "The invar fishing rod did not cast");
        helper.runAfterDelay(5, () -> {
            assertTrue(player.fishing != null && player.fishing.isAlive(), "The hook of a CoFH rod did not stay out");
            rod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            assertTrue(player.fishing == null, "The rod did not reel the hook in");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void horseArmorEquipsAndProtects(GameTestHelper helper) {

        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(2, 2, 2));
        horse.setTamed(true);
        ItemStack armor = stack("platinum_horse_armor");
        assertTrue(horse.isArmor(armor), "Platinum horse armor is not horse armor");
        assertTrue(horse.getSlot(401).set(armor), "The horse did not take the armor");
        assertTrue(horse.getArmor().is(armor.getItem()), "The horse does not wear the armor");
        assertTrue(horse.getArmorValue() == 12, "Platinum horse armor gives " + horse.getArmorValue() + " armor, 1.12 gave 12");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void equipmentRecipesLoadAndCraft(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        List<String> missing = new ArrayList<>();
        for (String id : TFEquipment.ids()) {
            String metal = TFEquipment.metalOf(id);
            boolean expected = !TFEquipment.isOptional(metal) || TFEquipment.hasIngot(metal);
            var recipe = recipes.byKey(new ResourceLocation("thermalfoundation", id));
            if (recipe.isPresent() != expected) {
                missing.add(id + (expected ? " missing" : " loaded without its ingot"));
            } else if (recipe.isPresent() && !recipe.get().getResultItem().is(item(id))) {
                missing.add(id + " makes " + recipe.get().getResultItem());
            }
        }
        assertTrue(missing.isEmpty(), "Equipment recipes: " + missing);
        ItemStack steel = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "steel_ingot")));
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack e = ItemStack.EMPTY;
        assertCrafts(helper, new ItemStack[]{steel, steel, steel, e, stick, e, e, stick, e}, item("steel_pickaxe"));
        assertCrafts(helper, new ItemStack[]{e, steel, string, stick, e, string, e, steel, string}, item("steel_bow"));
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        assertCrafts(helper, new ItemStack[]{copper, copper, copper, copper, new ItemStack(Items.SHIELD), copper, e, copper, e}, item("copper_shield"));
        ItemStack tin = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "tin_ingot")));
        assertCrafts(helper, new ItemStack[]{tin, e, tin, new ItemStack(Items.LEATHER), new ItemStack(Items.WHITE_WOOL), new ItemStack(Items.LEATHER), tin, e, tin}, item("tin_horse_armor"));
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        assertCrafts(helper, new ItemStack[]{e, gold, e, gold, e, e, e, e, e}, item("gold_shears"));
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, ItemStack[] grid, Item expected) {

        CraftingContainer container = new CraftingContainer(new AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(Player player, int index) {

                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {

                return true;
            }
        }, 3, 3);
        for (int i = 0; i < grid.length; ++i) {
            container.setItem(i, grid[i].copy());
        }
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, container, level);
        assertTrue(recipe.isPresent(), "No recipe crafts " + Registry.ITEM.getKey(expected));
        ItemStack result = recipe.get().assemble(container);
        assertTrue(result.is(expected), "Expected " + Registry.ITEM.getKey(expected) + " but crafted " + result);
    }

}
