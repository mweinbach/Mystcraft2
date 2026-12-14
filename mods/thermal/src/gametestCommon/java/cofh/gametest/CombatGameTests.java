package cofh.gametest;

import cofh.core.reach.ReachHelper;
import cofh.ensorcellation.enchantment.VorpalEnchantment;
import cofh.lib.api.event.LivingDropsCallback;
import cofh.lib.api.event.ProjectileImpactCallback;
import cofh.lib.api.event.ShieldBlockCallback;
import cofh.lib.api.item.IItemHooks;
import cofh.redstonearsenal.entity.FluxSlash;
import cofh.redstonearsenal.item.FluxElytraItem;
import cofh.redstonearsenal.item.FluxTridentItem;
import cofh.redstonearsenal.item.IFluxItem;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reach and combat hooks of the CoFH add-ons: Ensorcellation's Reach and the Flux Trident's attack range (with and
 * without Pehkui, with and without Reach Entity Attributes), CoFH's shield block, projectile impact and living drops
 * events, mobs' hammers disabling shields, the flux items' damage hook, Pilfering on block clicks and the Flux Elytra
 * hiding the cape.
 * <p>
 * Run with {@code -PwithPehkui} and {@code -PwithReachEntityAttributes} too: the reach tests then check that CoFH's
 * reach still applies on top of (or through) those mods.
 */
public class CombatGameTests implements FabricGameTest {

    private static final String HALF_BLOCK = "cofh_test_half_block";
    private static final String CANCEL_BLOCK = "cofh_test_cancel_block";
    private static final String CANCEL_IMPACT = "cofh_test_cancel_impact";
    private static final String EDIT_DROPS = "cofh_test_edit_drops";
    private static final List<ItemStack> SEEN_DROPS = new ArrayList<>();
    private static String lastDropsInfo = "";

    static {
        ShieldBlockCallback.EVENT.register(block -> {
            if (block.getEntity().getTags().contains(HALF_BLOCK)) {
                block.setBlockedDamage(block.getBlockedDamage() * 0.5F);
            }
            if (block.getEntity().getTags().contains(CANCEL_BLOCK)) {
                block.setCanceled(true);
            }
        });
        ProjectileImpactCallback.EVENT.register((projectile, hit) -> projectile.getTags().contains(CANCEL_IMPACT));
        LivingDropsCallback.EVENT.register((entity, source, drops, looting, recentlyHit) -> {
            if (entity.getTags().contains(EDIT_DROPS)) {
                drops.forEach(drop -> SEEN_DROPS.add(drop.getItem().copy()));
                lastDropsInfo = "recentlyHit=" + recentlyHit + ", killer=" + source.getEntity();
                drops.removeIf(drop -> drop.getItem().is(Items.DIAMOND_SWORD));
            }
            return false;
        });
    }

    // region REACH

    /**
     * The nearest lever a player without Reach cannot use is 6.1 blocks from the eyes (centre to eyes, as vanilla
     * measures) or the next one out where the environment measures more leniently (Pehkui measures to the nearest face
     * of the block); Reach I must then reach it.
     */
    @GameTest (template = EMPTY_STRUCTURE)
    public void reachExtendsBlockUse(GameTestHelper helper) {

        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 0));
        BlockPos lever = null;
        for (int z = 6; z <= 7 && lever == null; ++z) {
            BlockPos pos = new BlockPos(1, 2, z);
            helper.setBlock(pos, floorLever());
            player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit(helper, pos), z));
            if (!helper.getBlockState(pos).getValue(LeverBlock.POWERED)) {
                lever = pos;
            }
        }
        assertTrue(lever != null, "A player without Reach used every lever up to 7.1 blocks away");

        player.setItemSlot(EquipmentSlot.CHEST, enchanted(new ItemStack(Items.IRON_CHESTPLATE), "reach", 1));
        tickEquipment(player, helper, new BlockPos(1, 2, 0));
        assertTrue(ReachHelper.usesAttributes() || ReachHelper.getBlockReachBonus(player) == 1.0D, "Reach I is not a 1 block bonus");
        if (ReachHelper.usesAttributes()) {
            Attribute reach = ReachHelper.blockReachAttribute();
            assertTrue(reach != null && player.getAttributeValue(reach) == 1.0D, "Reach I did not raise Reach Entity Attributes' reach to 1");
        }
        player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit(helper, lever), 10));
        assertTrue(helper.getBlockState(lever).getValue(LeverBlock.POWERED), "Reach I did not let the player use a lever at " + lever + " (" + environment() + ")");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void reachExtendsBlockBreaking(GameTestHelper helper) {

        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 0));
        BlockPos flower = null;
        for (int z = 6; z <= 7 && flower == null; ++z) {
            BlockPos pos = new BlockPos(1, 2, z);
            helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
            helper.setBlock(pos, Blocks.POPPY);
            player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, helper.absolutePos(pos), Direction.UP, z));
            if (helper.getBlockState(pos).is(Blocks.POPPY)) {
                flower = pos;
            }
        }
        assertTrue(flower != null, "A player without Reach broke every flower up to 7.1 blocks away");

        player.setItemSlot(EquipmentSlot.CHEST, enchanted(new ItemStack(Items.IRON_CHESTPLATE), "reach", 1));
        tickEquipment(player, helper, new BlockPos(1, 2, 0));
        player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, helper.absolutePos(flower), Direction.UP, 10));
        assertTrue(!helper.getBlockState(flower).is(Blocks.POPPY), "Reach I did not let the player break a flower at " + flower + " (" + environment() + ")");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxTridentExtendsAttackReach(GameTestHelper helper) {

        floor(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 7.2));
        ServerPlayer player = player(helper, new BlockPos(1, 2, 0));

        // The zombie is about 6.9 blocks from the eyes: beyond the server's 6.
        player.connection.handleInteract(ServerboundInteractPacket.createAttackPacket(zombie, false));
        assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "A player hit a zombie 6.9 blocks away with an empty hand");

        ItemStack trident = new ItemStack(item("redstone_arsenal:flux_trident"));
        player.setItemInHand(InteractionHand.MAIN_HAND, trident);
        tickEquipment(player, helper, new BlockPos(1, 2, 0));
        if (ReachHelper.usesAttributes()) {
            // Reach Entity Attributes keeps the server's interaction check on its block reach (6 blocks from the eyes)
            // and uses the attack range for the client's entity pick (3 blocks + attack range), so check what it reads.
            Attribute range = ReachHelper.attackRangeAttribute();
            assertTrue(range != null && player.getAttributeValue(range) == 2.0D, "The Flux Trident did not add 2 to Reach Entity Attributes' attack range");
            double reach = reaAttackRange(player, ReachHelper.BASE_ENTITY_REACH);
            assertTrue(Math.abs(reach - 5.0D) < 1.0E-6D, "Reach Entity Attributes reads an attack range of " + reach + " with a Flux Trident, not 5");
            helper.succeed();
            return;
        }
        assertTrue(ReachHelper.getEntityReachBonus(player) == 2.0D, "The Flux Trident does not add 2 blocks of attack reach");
        assertTrue(FluxTridentItem.getHeldAttackRangeBonus(player) == 2.0D, "Flux Trident attack range bonus");
        player.connection.handleInteract(ServerboundInteractPacket.createAttackPacket(zombie, false));
        assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "The Flux Trident did not reach a zombie 6.9 blocks away (" + environment() + ")");
        helper.succeed();
    }

    /**
     * With Pehkui: a block reach scale of 1.2 and Reach I together reach a lever 8.1 blocks away, which neither reaches on
     * its own (Pehkui alone: 7.2; Reach alone: 7). Without Pehkui there is nothing to chain with.
     */
    @GameTest (template = EMPTY_STRUCTURE)
    public void reachChainsWithPehkui(GameTestHelper helper) {

        if (!FabricLoader.getInstance().isModLoaded("pehkui")) {
            helper.succeed();
            return;
        }
        for (int z = 0; z <= 8; ++z) {
            helper.setBlock(new BlockPos(1, 1, z), Blocks.STONE);
        }
        BlockPos lever = new BlockPos(1, 2, 8);
        helper.setBlock(lever, floorLever());
        ServerPlayer player = player(helper, new BlockPos(1, 2, 0));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(lever)), Direction.UP, helper.absolutePos(lever), false);
        setPehkuiScale(player, "BLOCK_REACH", 1.2F);

        player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 1));
        assertTrue(!helper.getBlockState(lever).getValue(LeverBlock.POWERED), "Pehkui's 1.2 reach scale alone reached 8.1 blocks");

        player.setItemSlot(EquipmentSlot.CHEST, enchanted(new ItemStack(Items.IRON_CHESTPLATE), "reach", 1));
        tickEquipment(player, helper, new BlockPos(1, 2, 0));
        player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 2));
        assertTrue(helper.getBlockState(lever).getValue(LeverBlock.POWERED), "Reach I did not add to Pehkui's reach scale (" + environment() + ")");
        helper.succeed();
    }
    // endregion

    // region SHIELDS

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void shieldBlockEventBlocksPartOfAHit(GameTestHelper helper) {

        floor(helper);
        Pig half = blockingPig(helper, new Vec3(1.5, 2, 1.5), new ItemStack(Items.SHIELD), HALF_BLOCK);
        Pig cancel = blockingPig(helper, new Vec3(4.5, 2, 1.5), new ItemStack(Items.SHIELD), CANCEL_BLOCK);
        Pig full = blockingPig(helper, new Vec3(1.5, 2, 5.5), new ItemStack(Items.SHIELD), null);
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(3.0, 2, 3.5));

        helper.runAfterDelay(8, () -> {
            float[] taken = new float[3];
            List<Pig> pigs = List.of(half, cancel, full);
            for (int i = 0; i < 3; ++i) {
                Pig pig = pigs.get(i);
                assertTrue(pig.isBlocking(), "The pig does not raise its shield");
                // Start from a known state, whatever else in the test world reached the pig in the meantime.
                pig.setHealth(pig.getMaxHealth());
                pig.invulnerableTime = 0;
                attacker.moveTo(pig.getX(), pig.getY(), pig.getZ() + 2.0D);
                pig.hurt(DamageSource.mobAttack(attacker), 4.0F);
                taken[i] = pig.getMaxHealth() - pig.getHealth();
            }
            assertTrue(taken[2] == 0.0F, "A raised shield did not block the whole hit: " + taken[2] + " damage taken");
            assertTrue(Math.abs(taken[0] - 2.0F) < 1.0E-4F, "Half blocked, the pig should take 2 damage, took " + taken[0]);
            assertTrue(Math.abs(taken[1] - 4.0F) < 1.0E-4F, "A cancelled block should let the whole hit (4) through, took " + taken[1]);
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void fluxShieldBlocksThroughShieldEvent(GameTestHelper helper) {

        floor(helper);
        ItemStack shield = charged(new ItemStack(item("redstone_arsenal:flux_shield")));
        Pig pig = blockingPig(helper, new Vec3(1.5, 2, 1.5), shield, null);
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 3.5));

        helper.runAfterDelay(8, () -> {
            ItemStack held = pig.getUseItem();
            int before = ((IFluxItem) held.getItem()).getEnergyStored(held);
            pig.hurt(DamageSource.mobAttack(attacker), 5.0F);
            int after = ((IFluxItem) held.getItem()).getEnergyStored(held);
            assertTrue(pig.getHealth() == pig.getMaxHealth(), "The Flux Shield did not block the hit");
            assertTrue(after < before, "The Flux Shield's onBlock (CoFH's ShieldBlockCallback listener) spent no energy");
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void mobHammersDisableShields(GameTestHelper helper) {

        floor(helper);
        assertDisables(helper, new ItemStack(item("tools_complement:iron_hammer")), new ItemStack(Items.SHIELD), Items.SHIELD);
        Item fluxShield = item("redstone_arsenal:flux_shield");
        assertDisables(helper, new ItemStack(Items.IRON_AXE), charged(new ItemStack(fluxShield)), fluxShield);
        helper.succeed();
    }

    private static void assertDisables(GameTestHelper helper, ItemStack weapon, ItemStack shield, Item cooled) {

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
        zombie.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        Player player = helper.makeMockPlayer();
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2, 2.5)));
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        // 25 % a hit, as Forge and vanilla: 100 hits all failing is a 1 in 10^12 chance.
        for (int i = 0; i < 100 && !player.getCooldowns().isOnCooldown(cooled); ++i) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            zombie.doHurtTarget(player);
        }
        assertTrue(player.getCooldowns().isOnCooldown(cooled), Registry.ITEM.getKey(weapon.getItem()) + " held by a mob never disabled " + Registry.ITEM.getKey(shield.getItem()));
        zombie.discard();
    }
    // endregion

    // region PROJECTILES

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void projectileImpactCanBeCancelled(GameTestHelper helper) {

        floor(helper);
        ServerLevel level = helper.getLevel();
        Pig arrowTarget = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 1.5));
        Pig frostTarget = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 1.5));
        Pig slashTarget = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 5.5));
        Pig hitTarget = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2, 5.5));

        // Vanilla AbstractArrow#tick.
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 5, 1.5));
        Arrow arrow = new Arrow(level, start.x, start.y, start.z);
        arrow.setDeltaMovement(0, -1.5, 0);
        arrow.addTag(CANCEL_IMPACT);
        level.addFreshEntity(arrow);
        // Archer's Paradox's custom Frost Arrow tick.
        start = helper.absoluteVec(new Vec3(4.5, 5, 1.5));
        cofh.archersparadox.entity.projectile.FrostArrow frost = new cofh.archersparadox.entity.projectile.FrostArrow(level, start.x, start.y, start.z);
        frost.setDeltaMovement(0, -1.5, 0);
        frost.addTag(CANCEL_IMPACT);
        level.addFreshEntity(frost);
        // Redstone Arsenal's Flux Slash, cancelled and not.
        slash(helper, new Vec3(1.5, 5, 5.5), true);
        slash(helper, new Vec3(4.5, 5, 5.5), false);

        MobEffect chilled = Registry.MOB_EFFECT.get(new ResourceLocation("cofh_core", "chilled"));
        helper.runAfterDelay(20, () -> {
            assertTrue(arrowTarget.getHealth() == arrowTarget.getMaxHealth(), "A cancelled arrow impact still hurt the pig");
            assertTrue(!frostTarget.hasEffect(chilled) && frostTarget.getHealth() == frostTarget.getMaxHealth(), "A cancelled Frost Arrow impact still hit the pig");
            assertTrue(slashTarget.getHealth() == slashTarget.getMaxHealth(), "A cancelled Flux Slash impact still hurt the pig");
            assertTrue(hitTarget.getHealth() < hitTarget.getMaxHealth(), "The Flux Slash does not hurt a pig it hits");
            helper.succeed();
        });
    }

    private static void slash(GameTestHelper helper, Vec3 at, boolean cancel) {

        Vec3 start = helper.absoluteVec(at);
        FluxSlash slash = new FluxSlash(helper.getLevel(), start.x, start.y, start.z);
        slash.setDeltaMovement(0, -0.8, 0);
        if (cancel) {
            slash.addTag(CANCEL_IMPACT);
        }
        helper.getLevel().addFreshEntity(slash);
    }
    // endregion

    // region DROPS

    @GameTest (template = EMPTY_STRUCTURE)
    public void livingDropsAreAnEditableList(GameTestHelper helper) {

        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(3, 2, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(new ItemStack(Items.IRON_SWORD), "vorpal", 1));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        zombie.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
        zombie.addTag(EDIT_DROPS);

        int headBase = VorpalEnchantment.headBase;
        SEEN_DROPS.clear();
        try {
            VorpalEnchantment.headBase = 100; // Vorpal's head drop is a chance; make it certain for the test.
            // Recently hit by the player (Vorpal's critical hit may already kill it), then killed.
            zombie.hurt(DamageSource.playerAttack(player), 1.0F);
            zombie.die(DamageSource.playerAttack(player));
        } finally {
            VorpalEnchantment.headBase = headBase;
        }
        assertTrue(SEEN_DROPS.stream().anyMatch(stack -> stack.is(Items.DIAMOND_SWORD)), "The zombie's equipment was not in the drop list: " + SEEN_DROPS);
        assertTrue(SEEN_DROPS.stream().anyMatch(stack -> stack.is(Items.ZOMBIE_HEAD)), "Vorpal's head was not added to the drop list: " + SEEN_DROPS + " (" + lastDropsInfo + ", vorpal " + cofh.lib.util.Utils.getHeldEnchantmentLevel(player, Registry.ENCHANTMENT.get(new ResourceLocation("ensorcellation", "vorpal"))) + ")");
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8.0D);
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        assertTrue(items.stream().noneMatch(item -> item.getItem().is(Items.DIAMOND_SWORD)), "A drop removed from the list was still spawned");
        assertTrue(items.stream().anyMatch(item -> item.getItem().is(Items.ZOMBIE_HEAD)), "The edited drop list was not spawned");
        items.forEach(ItemEntity::discard);
        helper.succeed();
    }
    // endregion

    // region ITEMS

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxItemsSpendEnergyWhenDamaged(GameTestHelper helper) {

        // Not a creative (mock) player: flux items spend no energy for those.
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
        ItemStack chestplate = charged(new ItemStack(item("redstone_arsenal:flux_chestplate")));
        IFluxItem flux = (IFluxItem) chestplate.getItem();
        int before = flux.getEnergyStored(chestplate);
        int left = ((IItemHooks) chestplate.getItem()).damageItemCoFH(chestplate, 2, wearer, z -> {
        });
        assertTrue(left == 0, "A flux item should take no durability damage");
        assertTrue(before - flux.getEnergyStored(chestplate) == 2 * flux.getEnergyPerUse(false), "A flux item damaged by 2 should spend 2 uses of energy");
        // Flux items have no durability, so hurtAndBreak leaves them alone (Forge did not ask damageItem either).
        int energy = flux.getEnergyStored(chestplate);
        chestplate.hurtAndBreak(3, wearer, z -> {
        });
        assertTrue(!chestplate.isEmpty() && flux.getEnergyStored(chestplate) == energy, "hurtAndBreak changed a flux item");
        // A damageable CoFH item still takes the damage hurtAndBreak asks for.
        ItemStack hammer = new ItemStack(item("tools_complement:iron_hammer"));
        hammer.hurtAndBreak(3, wearer, z -> {
        });
        assertTrue(hammer.getDamageValue() == 3, "A CoFH hammer took " + hammer.getDamageValue() + " damage for 3");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxElytraHidesCape(GameTestHelper helper) {

        assertTrue(FluxElytraItem.hidesCape(new ItemStack(item("redstone_arsenal:flux_elytra"))), "The Flux Elytra does not hide the cape");
        assertTrue(!FluxElytraItem.hidesCape(new ItemStack(item("redstone_arsenal:flux_chestplate"))), "A Flux Chestplate hides the cape");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void pilferingStealsOnBlockClicks(GameTestHelper helper) {

        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        ItemStack rod = enchanted(new ItemStack(Items.FISHING_ROD), "pilfering", 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, rod);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(4.5, 2, 4.5));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        FishingHook hook = new FishingHook(player, helper.getLevel(), 0, 0);
        // Pilfering is off by default, as upstream.
        cofh.lib.enchantment.EnchantmentCoFH pilfering = (cofh.lib.enchantment.EnchantmentCoFH) Registry.ENCHANTMENT.get(new ResourceLocation("ensorcellation", "pilfering"));
        boolean enabled = pilfering.isEnabled();
        pilfering.setEnable(true);
        setField(FishingHook.class, hook, "hookedIn", zombie);
        assertTrue(player.fishing == hook && hook.getHookedIn() == zombie, "The test hook is not attached");

        // Forge's RightClickBlock: a click on a block steals before the rod is used.
        BlockPos stone = helper.absolutePos(new BlockPos(1, 1, 2));
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), rod, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false));
        } finally {
            pilfering.setEnable(enabled);
        }
        int worn = (zombie.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 0 : 1) + (zombie.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0 : 1);
        assertTrue(worn == 1, "Pilfering should steal one armor piece on a block click, " + (2 - worn) + " stolen");
        hook.discard();
        helper.succeed();
    }
    // endregion

    // region HELPERS

    private static BlockHitResult hit(GameTestHelper helper, BlockPos pos) {

        BlockPos absolute = helper.absolutePos(pos);
        return new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
    }

    private static net.minecraft.world.level.block.state.BlockState floorLever() {

        return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR);
    }

    private static void floor(GameTestHelper helper) {

        for (int x = 0; x <= 6; ++x) {
            for (int z = 0; z <= 7; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    /**
     * A survival server player standing on {@code feet}, facing +Z, with an unconnected network handler so the
     * server's packet handlers run as for a real player.
     */
    private static ServerPlayer player(GameTestHelper helper, BlockPos feet) {

        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "combat_test"), null);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        place(player, helper, feet);
        return player;
    }

    private static void place(ServerPlayer player, GameTestHelper helper, BlockPos feet) {

        BlockPos pos = helper.absolutePos(feet);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
    }

    /**
     * Ticks the player once, so it sees its equipment change (attribute modifiers, Ensorcellation's equipment hook),
     * then puts it back.
     */
    private static void tickEquipment(ServerPlayer player, GameTestHelper helper, BlockPos feet) {

        player.doTick();
        place(player, helper, feet);
    }

    private static Pig blockingPig(GameTestHelper helper, Vec3 at, ItemStack shield, String tag) {

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, at);
        Vec3 pos = helper.absoluteVec(at);
        pig.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        pig.setYHeadRot(0.0F);
        pig.setYBodyRot(0.0F);
        pig.setItemInHand(InteractionHand.MAIN_HAND, shield);
        pig.startUsingItem(InteractionHand.MAIN_HAND);
        if (tag != null) {
            pig.addTag(tag);
        }
        return pig;
    }

    private static ItemStack charged(ItemStack stack) {

        IFluxItem flux = (IFluxItem) stack.getItem();
        flux.setEnergyStored(stack, flux.getMaxEnergyStored(stack));
        return stack;
    }

    private static ItemStack enchanted(ItemStack stack, String path, int level) {

        Enchantment enchantment = Registry.ENCHANTMENT.get(new ResourceLocation("ensorcellation", path));
        assertTrue(enchantment != null, "Missing enchantment ensorcellation:" + path);
        stack.enchant(enchantment, level);
        return stack;
    }

    private static Item item(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.ITEM.containsKey(key), "Missing item " + id);
        return Registry.ITEM.get(key);
    }

    private static String environment() {

        return (ReachHelper.usesAttributes() ? "Reach Entity Attributes" : "CoFH reach mixins") + (FabricLoader.getInstance().isModLoaded("pehkui") ? " + Pehkui" : "");
    }

    /**
     * Pehkui's {@code ScaleTypes.<type>.getScaleData(entity).setScale(scale)}, by reflection: Pehkui is not a compile
     * dependency.
     */
    private static void setPehkuiScale(net.minecraft.world.entity.Entity entity, String type, float scale) {

        try {
            Class<?> types = Class.forName("virtuoel.pehkui.api.ScaleTypes");
            Object scaleType = types.getField(type).get(null);
            Method getData = scaleType.getClass().getMethod("getScaleData", net.minecraft.world.entity.Entity.class);
            Object data = getData.invoke(scaleType, entity);
            data.getClass().getMethod("setScale", float.class).invoke(data, scale);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("Could not set Pehkui's " + type + " scale: " + e);
        }
    }

    /**
     * {@code ReachEntityAttributes.getAttackRange(entity, base)} by reflection (not a compile dependency).
     */
    private static double reaAttackRange(net.minecraft.world.entity.LivingEntity entity, double base) {

        try {
            Class<?> rea = Class.forName("com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes");
            return (double) rea.getMethod("getAttackRange", net.minecraft.world.entity.LivingEntity.class, double.class).invoke(null, entity, base);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("Could not ask Reach Entity Attributes: " + e);
        }
    }

    private static void setField(Class<?> owner, Object target, String name, Object value) {

        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("Could not set " + owner.getSimpleName() + "#" + name + ": " + e);
        }
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    // endregion

}
