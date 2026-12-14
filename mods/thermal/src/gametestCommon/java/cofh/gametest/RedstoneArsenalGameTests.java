package cofh.gametest;

import cofh.lib.api.item.IEnergyContainerItem;
import cofh.redstonearsenal.capability.IFluxShieldedItem;
import cofh.redstonearsenal.item.IFluxItem;
import cofh.redstonearsenal.util.FluxShieldingHelper;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.UUID;

/**
 * Server checks for Redstone Arsenal: its content registers and its recipes load (including the converted Forge
 * {@code tag_empty} conditions), flux items are Team Reborn Energy storages that chargers fill, they spend that energy
 * when used (mining, area mining, attacking), and flux armor's shielding absorbs a hit.
 */
public class RedstoneArsenalGameTests implements FabricGameTest {

    private static final String RSA = "redstone_arsenal:";

    private static ResourceLocation id(String path) {

        return new ResourceLocation(path);
    }

    private static Block block(String id) {

        assertTrue(Registry.BLOCK.containsKey(id(id)), "Missing block " + id);
        return Registry.BLOCK.get(id(id));
    }

    private static Item item(String id) {

        assertTrue(Registry.ITEM.containsKey(id(id)), "Missing item " + id);
        return Registry.ITEM.get(id(id));
    }

    /**
     * A charged stack of a flux item.
     */
    private static ItemStack charged(String id, int energy) {

        ItemStack stack = new ItemStack(item(RSA + id));
        assertTrue(stack.getItem() instanceof IFluxItem, id + " is not a flux item");
        ((IEnergyContainerItem) stack.getItem()).setEnergyStored(stack, energy);
        return stack;
    }

    private static int energy(ItemStack stack) {

        return ((IEnergyContainerItem) stack.getItem()).getEnergyStored(stack);
    }

    private static ServerPlayer player(GameTestHelper helper) {

        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "rsa_test"), null);
        // An unconnected Connection queues packets: Porting Lib (with Create) sends block updates while a player mines.
        new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(), new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player);
        return player;
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void redstoneArsenalRegistersContent(GameTestHelper helper) {

        for (String block : List.of("flux_metal_block", "flux_gem_block", "flux_glow_air", "flux_path")) {
            block(RSA + block);
        }
        for (String item : List.of("flux_gem", "flux_ingot", "flux_nugget", "flux_dust", "flux_gear", "flux_plating",
                "obsidian_rod", "flux_obsidian_rod", "flux_metal_block", "flux_gem_block", "flux_sword", "flux_shield",
                "flux_bow", "flux_crossbow", "flux_quiver", "flux_trident", "flux_shovel", "flux_pickaxe", "flux_axe",
                "flux_sickle", "flux_excavator", "flux_hammer", "flux_fishing_rod", "flux_wrench", "flux_helmet",
                "flux_chestplate", "flux_leggings", "flux_boots", "flux_elytra", "flux_controller")) {
            item(RSA + item);
        }
        for (String entity : List.of("flux_slash", "flux_arrow", "flux_trident", "flux_wrench", "shockwave", "fish_hook")) {
            assertTrue(Registry.ENTITY_TYPE.containsKey(id(RSA + entity)), "Missing entity " + entity);
        }
        for (String sound : List.of("shielding.break", "shielding.recharge", "empower.on", "empower.off")) {
            assertTrue(Registry.SOUND_EVENT.containsKey(id(RSA + sound)), "Missing sound " + sound);
        }
        // Every flux item is a Team Reborn Energy storage (upstream: an energy capability on every flux item).
        for (String flux : List.of("flux_sword", "flux_shield", "flux_bow", "flux_crossbow", "flux_quiver", "flux_trident",
                "flux_shovel", "flux_pickaxe", "flux_axe", "flux_sickle", "flux_excavator", "flux_hammer",
                "flux_fishing_rod", "flux_wrench", "flux_helmet", "flux_chestplate", "flux_leggings", "flux_boots",
                "flux_elytra")) {
            ItemStack stack = new ItemStack(item(RSA + flux));
            assertTrue(EnergyStorage.ITEM.find(stack, ContainerItemContext.withInitial(stack)) != null, flux + " exposes no energy storage");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void redstoneArsenalRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("flux_sword", "flux_shield", "flux_bow", "flux_crossbow", "flux_quiver",
                "flux_trident", "flux_shovel", "flux_pickaxe", "flux_axe", "flux_sickle", "flux_excavator", "flux_hammer",
                "flux_fishing_rod", "flux_wrench", "flux_helmet", "flux_chestplate", "flux_leggings", "flux_boots",
                "flux_elytra", "flux_controller", "materials/flux_gem", "materials/flux_gear", "materials/flux_plating",
                "materials/obsidian_rod", "materials/flux_obsidian_rod", "storage/flux_metal_block",
                "storage/flux_ingot_from_block", "storage/flux_nugget_from_ingot", "smelting/flux_ingot_from_dust_smelting",
                "smelting/flux_ingot_from_dust_blasting")) {
            assertTrue(recipes.byKey(id(RSA + recipe)).isPresent(), recipe + " did not load");
        }
        // Forge's tag_empty conditions: Thermal adds gold dust, so the dust recipes load and the dustless one does not.
        assertTrue(recipes.byKey(id(RSA + "materials/flux_dust")).isPresent(), "flux_dust did not load although #forge:dusts/gold has items");
        assertTrue(recipes.byKey(id(RSA + "materials/flux_ingot_fire_charge_from_dust")).isPresent(), "flux_ingot_fire_charge_from_dust did not load");
        assertTrue(recipes.byKey(id(RSA + "materials/flux_ingot_fire_charge")).isEmpty(), "flux_ingot_fire_charge loaded although #forge:dusts/gold has items");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxItemsChargeAndDischargeThroughTeamRebornEnergy(GameTestHelper helper) {

        ItemStack stack = new ItemStack(item(RSA + "flux_pickaxe"));
        ContainerItemContext ctx = ContainerItemContext.withInitial(stack);
        EnergyStorage storage = EnergyStorage.ITEM.find(stack, ctx);
        assertTrue(storage != null, "Flux Pickaxe exposes no energy storage");
        assertTrue(storage.getCapacity() == 800000, "Flux Pickaxe capacity is " + storage.getCapacity());
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(25000, tx);
            // Upstream: 10000 RF/t transfer.
            assertTrue(inserted == 10000, "Inserted " + inserted + " RF instead of the 10000 RF/t transfer limit");
            tx.commit();
        }
        ItemStack chargedStack = ctx.getItemVariant().toStack();
        assertTrue(energy(chargedStack) == 10000, "Flux Pickaxe holds " + energy(chargedStack) + " RF after charging");
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = storage.extract(4000, tx);
            assertTrue(extracted == 4000, "Extracted " + extracted + " RF");
            tx.commit();
        }
        assertTrue(energy(ctx.getItemVariant().toStack()) == 6000, "Flux Pickaxe did not give its energy back");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void chargeBenchChargesAFluxSword(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, block("thermal:charge_bench"));
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        Storage<ItemVariant> items = ItemStorage.SIDED.find(level, abs, Direction.UP);
        EnergyStorage energy = EnergyStorage.SIDED.find(level, abs, Direction.UP);
        assertTrue(items != null && energy != null, "Charge bench exposes no item or energy storage");
        try (Transaction tx = Transaction.openOuter()) {
            assertTrue(items.insert(ItemVariant.of(item(RSA + "flux_sword")), 1, tx) == 1, "Charge bench refused a Flux Sword");
            tx.commit();
        }
        // The bench accepts 4000 RF per transfer, like Forge's per-call limit.
        for (int i = 0; i < 25; ++i) {
            try (Transaction tx = Transaction.openOuter()) {
                energy.insert(4000, tx);
                tx.commit();
            }
        }
        assertTrue(energy.getAmount() >= 40000, "Charge bench holds only " + energy.getAmount() + " RF");
        helper.succeedWhen(() -> {
            int stored = 0;
            for (StorageView<ItemVariant> view : items) {
                if (!view.isResourceBlank() && view.getResource().getItem() == item(RSA + "flux_sword")) {
                    stored = energy(view.getResource().toStack());
                }
            }
            assertTrue(stored >= 20000, "Flux Sword on a charge bench holds " + stored + " RF");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxPickaxeSpendsEnergyMining(GameTestHelper helper) {

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.STONE);
        ServerPlayer player = player(helper);
        ItemStack pickaxe = charged("flux_pickaxe", 100000);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        assertTrue(pickaxe.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "A charged Flux Pickaxe cannot harvest stone");
        assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "Breaking stone with a Flux Pickaxe failed");
        helper.assertBlockPresent(Blocks.AIR, pos);
        ItemStack held = player.getMainHandItem();
        assertTrue(energy(held) == 100000 - IFluxItem.ENERGY_PER_USE, "Flux Pickaxe holds " + energy(held) + " RF after mining one block");

        ItemStack empty = new ItemStack(item(RSA + "flux_pickaxe"));
        assertTrue(!empty.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "An empty Flux Pickaxe harvests stone");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxHammerMinesAnArea(GameTestHelper helper) {

        for (int x = 1; x <= 3; ++x) {
            for (int z = 1; z <= 3; ++z) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        BlockPos center = new BlockPos(2, 1, 2);
        BlockPos abs = helper.absolutePos(center);
        ServerPlayer player = player(helper);
        // Above the centre block, looking straight down at its top face.
        player.moveTo(abs.getX() + 0.5, abs.getY() + 2.0, abs.getZ() + 0.5, 0.0F, 90.0F);
        ItemStack hammer = charged("flux_hammer", 100000);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        assertTrue(player.gameMode.destroyBlock(abs), "Breaking stone with a Flux Hammer failed");
        for (int x = 1; x <= 3; ++x) {
            for (int z = 1; z <= 3; ++z) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, z));
            }
        }
        int spent = 100000 - energy(player.getMainHandItem());
        assertTrue(spent == 9 * IFluxItem.ENERGY_PER_USE, "Flux Hammer spent " + spent + " RF on a 3x3 area");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxSwordSpendsEnergyOnHit(GameTestHelper helper) {

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        ServerPlayer player = player(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(1, 2, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 180.0F, 0.0F);
        ItemStack sword = charged("flux_sword", 50000);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        float health = zombie.getHealth();
        player.attack(zombie);
        assertTrue(zombie.getHealth() < health, "The Flux Sword did not hurt the zombie");
        int spent = 50000 - energy(player.getMainHandItem());
        assertTrue(spent == IFluxItem.ENERGY_PER_USE, "Flux Sword spent " + spent + " RF on a hit");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void fluxArmorShieldingAbsorbsAHit(GameTestHelper helper) {

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        ItemStack chestplate = charged("flux_chestplate", 100000);
        zombie.setItemSlot(EquipmentSlot.CHEST, chestplate);
        ItemStack worn = zombie.getItemBySlot(EquipmentSlot.CHEST);
        assertTrue(worn.getItem() instanceof IFluxShieldedItem shield && shield.currCharges(worn, zombie) == 1, "A charged Flux Chestplate has no shield charge");
        assertTrue(FluxShieldingHelper.countCharges(zombie)[1] == 1, "Flux shielding charges were not counted");

        float health = zombie.getHealth();
        assertTrue(!zombie.hurt(DamageSource.CACTUS, 5.0F), "A flux-shielded zombie took a hit");
        assertTrue(zombie.getHealth() == health, "Flux shielding did not absorb the hit");
        int spent = 100000 - energy(worn);
        assertTrue(spent == IFluxItem.ENERGY_PER_USE_EMPOWERED, "Flux shielding spent " + spent + " RF");
        assertTrue(((IFluxShieldedItem) worn.getItem()).currCharges(worn, zombie) == 0, "The shield charge did not go on cooldown");

        // The next hit lands; the armor pays for it in energy instead of durability (cactus damage does not bypass armor).
        zombie.invulnerableTime = 0;
        assertTrue(zombie.hurt(DamageSource.CACTUS, 5.0F), "A zombie with a spent flux shield ignored a hit");
        assertTrue(zombie.getHealth() < health, "The second hit did no damage");
        int armorSpent = 100000 - IFluxItem.ENERGY_PER_USE_EMPOWERED - energy(worn);
        assertTrue(armorSpent == (int) (5.0F * 0.25F * IFluxItem.ENERGY_PER_USE), "Flux armor spent " + armorSpent + " RF absorbing a hit");
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
