package cofh.gametest;

import cofh.ensorcellation.enchantment.override.VanillaOverrides;
import cofh.ensorcellation.event.CommonEvents;
import cofh.ensorcellation.event.SoulboundEvents;
import cofh.lib.api.item.IItemHooks;
import cofh.lib.enchantment.EnchantmentCoFH;
import cofh.lib.util.Utils;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Server checks for Ensorcellation: every enchantment registers, the config's enable flags gate them, the vanilla
 * enchantments take on their overrides' rules, and the Fabric replacements for upstream's Forge event handlers apply
 * the enchantments in the world (Leech, Ender Disruption, Curse of Mercy, Vitality, Soulbound, Curse of Foolishness).
 */
public class EnsorcellationGameTests implements FabricGameTest {

    private static final List<String> ENCHANTMENTS = List.of("magic_protection", "displacement", "fire_rebuke",
            "frost_rebuke", "air_affinity", "xp_boost", "gourmand", "reach", "vitality", "damage_ender", "damage_illager",
            "damage_villager", "cavalier", "frost_aspect", "instigating", "leech", "magic_edge", "vorpal", "excavating",
            "hunter", "quick_draw", "trueshot", "volley", "angler", "pilfering", "bulwark", "phalanx", "soulbound",
            "curse_fool", "curse_mercy");

    private static final List<Enchantment> OVERRIDDEN = List.of(Enchantments.ALL_DAMAGE_PROTECTION,
            Enchantments.BLAST_PROTECTION, Enchantments.FALL_PROTECTION, Enchantments.FIRE_PROTECTION,
            Enchantments.PROJECTILE_PROTECTION, Enchantments.FIRE_ASPECT, Enchantments.FROST_WALKER, Enchantments.KNOCKBACK,
            Enchantments.MOB_LOOTING, Enchantments.THORNS, Enchantments.MENDING);

    private static EnchantmentCoFH enchantment(String path) {

        ResourceLocation id = new ResourceLocation("ensorcellation", path);
        assertTrue(Registry.ENCHANTMENT.containsKey(id), "Missing enchantment " + id);
        Enchantment enchantment = Registry.ENCHANTMENT.get(id);
        assertTrue(enchantment instanceof EnchantmentCoFH, id + " is not a CoFH enchantment");
        return (EnchantmentCoFH) enchantment;
    }

    private static ItemStack enchanted(ItemStack stack, Enchantment enchantment, int level) {

        stack.enchant(enchantment, level);
        return stack;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void ensorcellationRegistersEnchantments(GameTestHelper helper) {

        for (String path : ENCHANTMENTS) {
            enchantment(path);
        }
        for (Enchantment vanilla : OVERRIDDEN) {
            assertTrue(VanillaOverrides.get(vanilla) != null, "No override for " + Registry.ENCHANTMENT.getKey(vanilla));
            assertTrue(Registry.ENCHANTMENT.getKey(vanilla).getNamespace().equals("minecraft"), "Vanilla enchantment was replaced");
        }
        // Fortune and Luck of the Sea share Looting's class but have no override.
        assertTrue(VanillaOverrides.get(Enchantments.BLOCK_FORTUNE) == null, "Fortune has an override");
        assertTrue(Enchantments.BLOCK_FORTUNE.getMaxLevel() == 3, "Fortune's max level changed");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void ensorcellationConfigGatesEnchantments(GameTestHelper helper) {

        Path config = FabricLoader.getInstance().getConfigDir().resolve("ensorcellation-server.toml");
        assertTrue(Files.isRegularFile(config), "ensorcellation-server.toml was not written");

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        // Disabled by default upstream.
        for (String path : List.of("magic_edge", "damage_ender", "displacement", "fire_rebuke", "frost_rebuke", "gourmand",
                "cavalier", "instigating", "damage_villager", "pilfering")) {
            EnchantmentCoFH enchantment = enchantment(path);
            assertTrue(!enchantment.isEnabled(), path + " should be disabled by default");
            assertTrue(enchantment.getDescriptionId().equals("enchantment.cofh_core.disabled"), path + " is not named as disabled");
            assertTrue(!enchantment.isDiscoverable() && !enchantment.isTradeable(), path + " can still be found or traded");
        }
        EnchantmentCoFH magicEdge = enchantment("magic_edge");
        assertTrue(!IItemHooks.stackCanApplyAtEnchantingTable(sword, magicEdge), "The enchanting table offers disabled Magic Edge");
        assertTrue(Utils.getItemEnchantmentLevel(magicEdge, enchanted(sword.copy(), magicEdge, 1)) == 0, "Disabled Magic Edge still has a level");
        // Enabled by default.
        EnchantmentCoFH leech = enchantment("leech");
        assertTrue(leech.isEnabled(), "Leech should be enabled by default");
        assertTrue(IItemHooks.stackCanApplyAtEnchantingTable(sword, leech), "The enchanting table does not offer Leech for swords");
        assertTrue(IItemHooks.stackCanApplyAtEnchantingTable(new ItemStack(Items.IRON_AXE), leech), "The enchanting table does not offer Leech for axes");
        assertTrue(!IItemHooks.stackCanApplyAtEnchantingTable(new ItemStack(Items.IRON_PICKAXE), leech), "The enchanting table offers Leech for pickaxes");
        assertTrue(enchantment("vorpal").getMaxLevel() == 3, "Vorpal's configured max level is not applied");
        assertTrue(enchantment("soulbound").getMaxLevel() == 1, "Permanent Soulbound should have one level");
        // The enable flag is read at runtime.
        leech.setEnable(false);
        try {
            assertTrue(!IItemHooks.stackCanApplyAtEnchantingTable(sword, leech), "Disabling Leech does not remove it from the table");
        } finally {
            leech.setEnable(true);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void vanillaEnchantmentsUseOverrides(GameTestHelper helper) {

        ItemStack axe = new ItemStack(Items.IRON_AXE);
        assertTrue(Enchantments.FIRE_ASPECT.canEnchant(axe), "Fire Aspect cannot be applied to axes");
        assertTrue(Enchantments.KNOCKBACK.canEnchant(axe), "Knockback cannot be applied to axes");
        assertTrue(Enchantments.MOB_LOOTING.canEnchant(axe), "Looting cannot be applied to axes");
        assertTrue(!Enchantments.BLOCK_FORTUNE.canEnchant(new ItemStack(Items.IRON_SWORD)), "Fortune can be applied to swords");
        assertTrue(IItemHooks.stackCanApplyAtEnchantingTable(axe, Enchantments.FIRE_ASPECT), "The enchanting table does not offer Fire Aspect for axes");
        assertTrue(Enchantments.THORNS.canEnchant(new ItemStack(Items.SHIELD)), "Thorns cannot be applied to shields");
        assertTrue(IItemHooks.stackCanApplyAtEnchantingTable(new ItemStack(Items.IRON_HORSE_ARMOR), Enchantments.ALL_DAMAGE_PROTECTION), "Protection is not offered for horse armor");
        assertTrue(Enchantments.ALL_DAMAGE_PROTECTION.getMaxLevel() == 4 && Enchantments.FIRE_ASPECT.getMaxLevel() == 2, "Override max levels are not applied");
        assertTrue(Enchantments.FROST_WALKER.isTreasureOnly() && Enchantments.MENDING.isTreasureOnly(), "Treasure settings are not applied");
        assertTrue(Enchantments.FROST_WALKER.getDescriptionId().equals("enchantment.ensorcellation.frost_walker"), "Frost Walker is not renamed for freezing lava");
        assertTrue(Enchantments.MENDING.getDescriptionId().equals("enchantment.minecraft.mending"), "Mending is renamed although Preservation is off");
        assertTrue(Enchantments.ALL_DAMAGE_PROTECTION.getDescriptionId().equals("enchantment.minecraft.protection"), "Protection lost its name");
        // Protection types exclude each other, except Feather Falling.
        Enchantment magic = enchantment("magic_protection");
        assertTrue(!Enchantments.ALL_DAMAGE_PROTECTION.isCompatibleWith(Enchantments.FIRE_PROTECTION), "Protection and Fire Protection are compatible");
        assertTrue(!Enchantments.ALL_DAMAGE_PROTECTION.isCompatibleWith(magic) && !magic.isCompatibleWith(Enchantments.ALL_DAMAGE_PROTECTION), "Protection and Magic Protection are compatible");
        assertTrue(Enchantments.ALL_DAMAGE_PROTECTION.isCompatibleWith(Enchantments.FALL_PROTECTION), "Protection and Feather Falling are incompatible");
        assertTrue(!Enchantments.ALL_DAMAGE_PROTECTION.isCompatibleWith(Enchantments.ALL_DAMAGE_PROTECTION), "Protection is compatible with itself");
        assertTrue(!Enchantments.MOB_LOOTING.isCompatibleWith(enchantment("excavating")), "Looting and Excavating are compatible");
        // Magic Protection protects from magic damage.
        assertTrue(magic.getDamageProtection(2, DamageSource.MAGIC) == 4, "Magic Protection does not protect from magic");
        assertTrue(Enchantments.FIRE_PROTECTION.getDamageProtection(2, DamageSource.IN_FIRE) == 4, "Fire Protection lost its protection");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void leechHealsTheKiller(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enchanted(new ItemStack(Items.IRON_SWORD), enchantment("leech"), 2));
        player.setHealth(10.0F);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        pig.hurt(DamageSource.playerAttack(player), 1000.0F);
        assertTrue(pig.isDeadOrDying(), "The pig survived");
        assertTrue(player.getHealth() == 12.0F, "Leech II should heal 2 on a kill, health is " + player.getHealth());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void enderDisruptionAddsDamage(GameTestHelper helper) {

        EnchantmentCoFH damageEnder = enchantment("damage_ender");
        boolean enabled = damageEnder.isEnabled();
        damageEnder.setEnable(true);
        try {
            Player player = helper.makeMockPlayer();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enchanted(new ItemStack(Items.STICK), damageEnder, 1));
            Endermite mite = helper.spawn(EntityType.ENDERMITE, new BlockPos(1, 2, 1));
            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(3, 2, 3));
            mite.hurt(DamageSource.playerAttack(player), 2.0F);
            pig.hurt(DamageSource.playerAttack(player), 2.0F);
            assertTrue(Math.abs(mite.getHealth() - (mite.getMaxHealth() - 4.5F)) < 1.0E-4F, "Ender Disruption I should add 2.5 damage, endermite health is " + mite.getHealth());
            assertTrue(Math.abs(pig.getHealth() - (pig.getMaxHealth() - 2.0F)) < 1.0E-4F, "Ender Disruption hurt a pig more, health is " + pig.getHealth());
        } finally {
            damageEnder.setEnable(enabled);
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void curseOfMercySparesTheTarget(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enchanted(new ItemStack(Items.IRON_SWORD), enchantment("curse_mercy"), 1));
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        pig.hurt(DamageSource.playerAttack(player), 1000.0F);
        assertTrue(pig.isAlive() && pig.getHealth() == 1.0F, "Curse of Mercy should leave 1 health, health is " + pig.getHealth());
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void vitalityRaisesMaxHealth(GameTestHelper helper) {

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        zombie.setItemSlot(EquipmentSlot.CHEST, enchanted(new ItemStack(Items.IRON_CHESTPLATE), enchantment("vitality"), 2));
        helper.succeedWhen(() -> assertTrue(zombie.getAttributeValue(Attributes.MAX_HEALTH) == 28.0D, "Vitality II should add 8 max health, max health is " + zombie.getAttributeValue(Attributes.MAX_HEALTH)));
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void soulboundKeepsItemsThroughDeath(GameTestHelper helper) {

        EnchantmentCoFH soulbound = enchantment("soulbound");
        Player player = helper.makeMockPlayer();
        player.getInventory().items.set(0, enchanted(new ItemStack(Items.DIAMOND_SWORD), soulbound, 2));
        player.getInventory().items.set(1, new ItemStack(Items.STICK, 16));
        player.getInventory().armor.set(EquipmentSlot.HEAD.getIndex(), enchanted(new ItemStack(Items.IRON_HELMET), soulbound, 1));
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        player.die(DamageSource.OUT_OF_WORLD);

        assertTrue(player.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)), "The Soulbound sword was dropped");
        assertTrue(!player.getInventory().contains(new ItemStack(Items.STICK)), "The sticks were kept");
        assertTrue(player.getInventory().armor.get(EquipmentSlot.HEAD.getIndex()).is(Items.IRON_HELMET), "The Soulbound helmet was dropped");

        // Respawn: Forge's PlayerEvent.Clone (Fabric's ServerPlayerEvents.COPY_FROM).
        Player respawned = helper.makeMockPlayer();
        SoulboundEvents.handlePlayerCloneEvent(respawned, player, true);
        ItemStack sword = ItemStack.EMPTY;
        for (ItemStack stack : respawned.getInventory().items) {
            if (stack.is(Items.DIAMOND_SWORD)) {
                sword = stack;
            }
        }
        assertTrue(!sword.isEmpty(), "The Soulbound sword did not follow the player");
        assertTrue(EnchantmentHelper.getItemEnchantmentLevel(soulbound, sword) == 1, "Permanent Soulbound should drop to level I");
        assertTrue(respawned.getInventory().armor.get(EquipmentSlot.HEAD.getIndex()).is(Items.IRON_HELMET), "The Soulbound helmet did not follow the player");
        assertTrue(!player.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)), "The sword stayed with the old player");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void curseOfFoolishnessBlocksExperience(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, enchanted(new ItemStack(Items.IRON_HELMET), enchantment("curse_fool"), 1));
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        ExperienceOrb orb = new ExperienceOrb(helper.getLevel(), pos.x, pos.y, pos.z, 10);
        orb.playerTouch(player);
        assertTrue(player.totalExperience == 0, "Curse of Foolishness let the player gain " + player.totalExperience + " experience");
        assertTrue(orb.isRemoved(), "The orb was not used up");

        // Without the curse, the orb is picked up (through CoFH Core's Improved Mending).
        Player plain = helper.makeMockPlayer();
        ExperienceOrb orb2 = new ExperienceOrb(helper.getLevel(), pos.x, pos.y, pos.z, 10);
        orb2.playerTouch(plain);
        assertTrue(plain.totalExperience == 10, "A player without the curse gained " + plain.totalExperience + " experience");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void volleyFiresThreeArrowsFromVanillaBow(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        ItemStack bow = enchanted(new ItemStack(Items.BOW), enchantment("volley"), 1);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
        player.getInventory().items.set(5, new ItemStack(Items.ARROW, 16));
        // Fully drawn: 20 ticks into the bow's use duration.
        bow.releaseUsing(helper.getLevel(), player, bow.getUseDuration() - 20);
        List<Arrow> arrows = helper.getLevel().getEntitiesOfClass(Arrow.class, new AABB(player.blockPosition()).inflate(4.0D));
        assertTrue(arrows.size() == 3, "Volley should fire 3 arrows from a vanilla bow, fired " + arrows.size());
        assertTrue(player.getInventory().items.get(5).getCount() == 15, "Volley should use one arrow");
        arrows.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void reachAndAirAffinityApply(GameTestHelper helper) {

        Player player = helper.makeMockPlayer();
        assertTrue(CommonEvents.extendReachSqr(player, 36.0D) == 36.0D, "Reach without the enchantment");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(new ItemStack(Items.IRON_CHESTPLATE), enchantment("reach"), 1));
        assertTrue(CommonEvents.extendReachSqr(player, 36.0D) == 49.0D, "Reach I should add a block to the server's reach check");

        // A mock player is never on the ground: vanilla divides its break speed by 5, Air Affinity cancels that.
        Player plain = helper.makeMockPlayer();
        float speed = plain.getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        Player affine = helper.makeMockPlayer();
        affine.setItemSlot(EquipmentSlot.HEAD, enchanted(new ItemStack(Items.IRON_HELMET), enchantment("air_affinity"), 1));
        float affineSpeed = affine.getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        assertTrue(!plain.isOnGround() && Math.abs(affineSpeed - speed * 5.0F) < 1.0E-4F, "Air Affinity should cancel the airborne penalty: " + speed + " -> " + affineSpeed);
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
