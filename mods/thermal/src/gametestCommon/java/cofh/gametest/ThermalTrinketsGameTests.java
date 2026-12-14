package cofh.gametest;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.item.IMultiModeItem;
import cofh.lib.api.item.ICoFHItem;
import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.api.item.IFluidContainerItem;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler.FluidAction;
import cofh.lib.util.constants.NBTTags;
import cofh.redstonearsenal.capability.IFluxShieldedItem;
import cofh.redstonearsenal.util.FluxShieldingHelper;
import cofh.core.util.helpers.ArcheryHelper;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * Upstream's Curios support, on Trinkets (run with {@code -PwithTrinkets}): the worn Thermal items go in the Trinkets
 * slots upstream's Curios tags name (back, belt, charm) and tick there as Curios ticks them; the helpers that searched
 * Curios slots search Trinkets slots: flux shielding, CoFH ammo (Potion Quiver), the Flux Capacitor's and Fluid
 * Reservoir's targets, and Satchel pickup. Without Trinkets each test checks that the proxy is a no-op and passes.
 */
public class ThermalTrinketsGameTests implements FabricGameTest {

    private static boolean trinkets() {

        return FabricLoader.getInstance().isModLoaded(TrinketsProxy.ID_TRINKETS);
    }

    private static Item item(String id) {

        ResourceLocation key = new ResourceLocation(id);
        assertTrue(Registry.ITEM.containsKey(key), "Missing item " + id);
        return Registry.ITEM.get(key);
    }

    /**
     * A survival player in the test area. Not a {@code ServerPlayer}: those are spawn-invulnerable for their first
     * 60 ticks, and one without a connection counts as a fake player that Thermal's worn items ignore.
     */
    private static Player player(GameTestHelper helper, BlockPos relative) {

        BlockPos pos = helper.absolutePos(relative);
        Player player = new Player(helper.getLevel(), pos, 0.0F, new GameProfile(UUID.randomUUID(), "trinkets_test"), null) {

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

    private static ItemStack worn(Player player, Item item) {

        Container worn = TrinketsProxy.getAllWorn(player);
        for (int i = 0; i < worn.getContainerSize(); ++i) {
            if (worn.getItem(i).is(item)) {
                return worn.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static final String[] BACK_OR_BELT = {"chest/back", "legs/belt"};
    private static final String[] CHARM = {"chest/charm"};

    private static ItemStack equip(Player player, ItemStack stack, String[] expectedSlots) {

        Item item = stack.getItem();
        assertTrue(TrinketsTestSupport.equip(player, stack), Registry.ITEM.getKey(item) + " could not be equipped in a Trinkets slot");
        String slot = TrinketsTestSupport.slotOf(player, item);
        assertTrue(java.util.Arrays.asList(expectedSlots).contains(slot), Registry.ITEM.getKey(item) + " went to " + slot + ", expected one of " + String.join(", ", expectedSlots));
        ItemStack worn = worn(player, item);
        assertTrue(!worn.isEmpty(), Registry.ITEM.getKey(item) + " is not among the worn items");
        return worn;
    }

    private static int energy(ItemStack stack) {

        return ((IEnergyContainerItem) stack.getItem()).getEnergyStored(stack);
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void trinketsProxyMatchesLoader(GameTestHelper helper) {

        Player player = player(helper, new BlockPos(1, 1, 1));
        assertTrue(TrinketsProxy.isLoaded() == trinkets(), "TrinketsProxy.isLoaded() is " + TrinketsProxy.isLoaded() + " with Trinkets " + (trinkets() ? "loaded" : "absent"));
        if (!trinkets()) {
            assertTrue(TrinketsProxy.getAllWorn(player).getContainerSize() == 0, "Worn slots exist without Trinkets");
            assertTrue(FluxShieldingHelper.countCharges(player)[1] == 0, "Flux shielding found charges without armor or Trinkets");
        } else {
            assertTrue(TrinketsProxy.getAllWorn(player).getContainerSize() >= 3, "A player has fewer than three Trinkets slots");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void wornItemsGoInCuriosEquivalentSlots(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player probe = player(helper, new BlockPos(1, 1, 1));
        assertTrue(TrinketsTestSupport.slotCount(probe, "chest", "back") >= 1, "Players have no chest/back slot");
        assertTrue(TrinketsTestSupport.slotCount(probe, "legs", "belt") >= 1, "Players have no legs/belt slot");
        assertTrue(TrinketsTestSupport.slotCount(probe, "chest", "charm") >= 1, "Players have no chest/charm slot");

        // Upstream's curios tags: back and belt for the satchel and potion quiver, charm for the rest.
        equip(player(helper, new BlockPos(1, 1, 1)), new ItemStack(item("thermal:satchel")), BACK_OR_BELT);
        equip(player(helper, new BlockPos(1, 1, 1)), new ItemStack(item("thermal:potion_quiver")), BACK_OR_BELT);
        for (String id : new String[]{"thermal:flux_capacitor", "thermal:flux_magnet", "thermal:fluid_reservoir", "thermal:potion_infuser"}) {
            equip(player(helper, new BlockPos(1, 1, 1)), new ItemStack(item(id)), CHARM);
        }
        // A satchel fills one of back and belt; a second one takes the other.
        Player both = player(helper, new BlockPos(1, 1, 1));
        equip(both, new ItemStack(item("thermal:satchel")), BACK_OR_BELT);
        assertTrue(TrinketsTestSupport.equip(both, new ItemStack(item("thermal:satchel"))), "A second satchel did not go in the other of back and belt");
        assertTrue(TrinketsTestSupport.slotCount(both, "chest", "back") + TrinketsTestSupport.slotCount(both, "legs", "belt") >= 2, "Back and belt slots missing");
        assertTrue(!TrinketsTestSupport.equip(player(helper, new BlockPos(1, 1, 1)), new ItemStack(Items.STONE)), "Stone went in a Trinkets slot");

        for (String id : TrinketsProxy.WORN_ITEMS) {
            assertTrue(TrinketsTestSupport.hasTicker(item(id)), id + " does not tick in a Trinkets slot");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void wornFluxShieldingAbsorbsAHit(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 2, 1));
        ItemStack chestplate = new ItemStack(item("redstone_arsenal:flux_chestplate"));
        ((IEnergyContainerItem) chestplate.getItem()).setEnergyStored(chestplate, 100000);
        // No upstream tag puts flux armor in a Curios slot; a pack can. Place it directly, as such a tag would allow.
        Container worn = TrinketsProxy.getAllWorn(player);
        worn.setItem(0, chestplate);
        ItemStack shield = worn.getItem(0);
        assertTrue(shield.getItem() instanceof IFluxShieldedItem item && item.currCharges(shield, player) == 1, "A charged Flux Chestplate has no shield charge");
        assertTrue(FluxShieldingHelper.countCharges(player)[1] == 1, "Flux shielding in a Trinkets slot was not counted");
        assertTrue(FluxShieldingHelper.findShieldedItem(player) == shield, "Flux shielding in a Trinkets slot was not found");

        float health = player.getHealth();
        assertTrue(!player.hurt(DamageSource.CACTUS, 5.0F), "A player with worn flux shielding took a hit");
        assertTrue(player.getHealth() == health, "Worn flux shielding did not absorb the hit");
        assertTrue(((IFluxShieldedItem) shield.getItem()).currCharges(shield, player) == 0, "The worn shield charge did not go on cooldown");
        assertTrue(energy(shield) < 100000, "Worn flux shielding spent no energy");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void wornPotionQuiverSuppliesABow(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 2, 1));
        ItemStack quiver = new ItemStack(item("thermal:potion_quiver"));
        quiver.getOrCreateTag().putInt(NBTTags.TAG_ARROWS, 10);
        quiver = equip(player, quiver, BACK_OR_BELT);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        assertTrue(ArcheryHelper.findAmmo(player, bow) == quiver, "The bow does not draw from the worn Potion Quiver");

        int before = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).size();
        ((BowItem) Items.BOW).releaseUsing(bow, helper.getLevel(), player, bow.getUseDuration() - 20);
        int after = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).size();
        assertTrue(after == before + 1, "Releasing the bow fired " + (after - before) + " arrows");
        assertTrue(quiver.getOrCreateTag().getInt(NBTTags.TAG_ARROWS) == 9, "The worn quiver holds " + quiver.getOrCreateTag().getInt(NBTTags.TAG_ARROWS) + " arrows after one shot");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void wornFluxCapacitorChargesHeldItem(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 1, 1));
        ItemStack capacitor = new ItemStack(item("thermal:flux_capacitor"));
        ((IEnergyContainerItem) capacitor.getItem()).setEnergyStored(capacitor, 100000);
        ((ICoFHItem) capacitor.getItem()).setActive(capacitor, true);
        ItemStack worn = equip(player, capacitor, CHARM);
        ItemStack drill = new ItemStack(item("thermal:flux_drill"));
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);

        helper.succeedWhen(() -> {
            // The player is not in the level; tick it as the server would. Trinkets ticks the worn capacitor.
            player.tick();
            assertTrue(energy(player.getMainHandItem()) > 0, "The worn Flux Capacitor did not charge the held Flux Drill");
            assertTrue(energy(worn) < 100000, "The worn Flux Capacitor spent no energy");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void fluxCapacitorChargesWornItem(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 1, 1));
        ItemStack capacitor = new ItemStack(item("thermal:flux_capacitor"));
        ((IEnergyContainerItem) capacitor.getItem()).setEnergyStored(capacitor, 100000);
        ((ICoFHItem) capacitor.getItem()).setActive(capacitor, true);
        player.getInventory().setItem(9, capacitor);
        ItemStack magnet = equip(player, new ItemStack(item("thermal:flux_magnet")), CHARM);

        helper.succeedWhen(() -> {
            player.tick();
            assertTrue(energy(magnet) > 0, "A Flux Capacitor in the inventory did not charge the worn Flux Magnet");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void wornFluxMagnetPullsItems(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 1, 1));
        ItemStack magnet = new ItemStack(item("thermal:flux_magnet"));
        ((IEnergyContainerItem) magnet.getItem()).setEnergyStored(magnet, 100000);
        ((IMultiModeItem) magnet.getItem()).setMode(magnet, 1);
        ItemStack worn = equip(player, magnet, CHARM);

        BlockPos target = helper.absolutePos(new BlockPos(3, 1, 1));
        ItemEntity item = new ItemEntity(helper.getLevel(), target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        item.setNoGravity(true);
        item.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(item);

        helper.succeedWhen(() -> {
            player.tick();
            boolean pulled = item.position().distanceToSqr(player.position()) < 1.0 || player.getInventory().countItem(Items.DIAMOND) > 0;
            assertTrue(pulled, "The worn Flux Magnet did not pull the diamond (" + item.position() + " vs " + player.position() + ")");
            assertTrue(energy(worn) < 100000, "The worn Flux Magnet spent no energy");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void wornFluidReservoirFillsHeldBucket(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 1, 1));
        ItemStack reservoir = new ItemStack(item("thermal:fluid_reservoir"));
        ((IFluidContainerItem) reservoir.getItem()).fill(reservoir, new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
        assertTrue(((IFluidContainerItem) reservoir.getItem()).getFluidAmount(reservoir) == 4000, "The Fluid Reservoir did not take 4000 mB of water");
        ((ICoFHItem) reservoir.getItem()).setActive(reservoir, true);
        ItemStack worn = equip(player, reservoir, CHARM);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));

        helper.succeedWhen(() -> {
            player.tick();
            assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "The worn Fluid Reservoir did not fill the held bucket (" + player.getMainHandItem() + ")");
            assertTrue(((IFluidContainerItem) worn.getItem()).getFluidAmount(worn) == 3000, "The worn Fluid Reservoir holds " + ((IFluidContainerItem) worn.getItem()).getFluidAmount(worn) + " mB");
        });
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void wornSatchelPicksUpItems(GameTestHelper helper) {

        if (!trinkets()) {
            helper.succeed();
            return;
        }
        Player player = player(helper, new BlockPos(1, 1, 1));
        ItemStack satchel = new ItemStack(item("thermal:satchel"));
        ((IMultiModeItem) satchel.getItem()).setMode(satchel, 1);
        equip(player, satchel, BACK_OR_BELT);

        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, new ItemStack(Items.COBBLESTONE, 16));
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        item.playerTouch(player);

        assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 0, "The cobblestone went to the player's inventory instead of the worn satchel");
        ItemStack worn = worn(player, item("thermal:satchel"));
        String contents = worn.getOrCreateTag().toString();
        assertTrue(contents.contains("minecraft:cobblestone"), "The worn satchel does not hold the cobblestone: " + contents);
        assertTrue(item.getItem().isEmpty() || item.isRemoved(), "The cobblestone item entity still holds " + item.getItem());
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
