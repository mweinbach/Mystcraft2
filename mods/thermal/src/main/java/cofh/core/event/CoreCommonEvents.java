package cofh.core.event;

import cofh.core.config.CoreCommonConfig;
import cofh.core.config.CoreEnchantConfig;
import cofh.core.util.helpers.XpHelper;
import cofh.lib.util.Utils;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import static cofh.core.init.CoreMobEffects.SLIMED;
import static cofh.lib.util.Utils.getItemEnchantmentLevel;
import static cofh.lib.util.Utils.getMaxEquippedEnchantmentLevel;
import static net.minecraft.world.item.enchantment.Enchantments.FALL_PROTECTION;
import static net.minecraft.world.item.enchantment.Enchantments.MENDING;

public class CoreCommonEvents {

    private CoreCommonEvents() {

    }

    public static void register() {

        ServerTickEvents.START_SERVER_TICK.register(server -> Utils.tickTimeConstants());
        // Forge: BlockEntity#onLoad.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof cofh.core.block.entity.TileCoFH tile) {
                tile.onLoad();
            }
        });
        // Forge: Item#onItemUseFirst, which runs before the targeted block is used.
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !(stack.getItem() instanceof cofh.lib.api.item.IItemHooks hooks)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            return hooks.onItemUseFirst(stack, new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        });
    }

    /**
     * Improved Feather Falling. Called from {@code FarmBlockMixin}.
     *
     * @return false to stop the farmland turning to dirt.
     */
    public static boolean canTrampleFarmland(Entity entity) {

        if (!CoreEnchantConfig.improvedFeatherFalling()) {
            return true;
        }
        if (entity instanceof LivingEntity) {
            int encFeatherFalling = getMaxEquippedEnchantmentLevel((LivingEntity) entity, FALL_PROTECTION);
            return encFeatherFalling <= 0;
        }
        return true;
    }

    /**
     * Slimed entities bounce instead of taking fall damage. Called from {@code LivingEntityMixin}.
     *
     * @return false to cancel the fall.
     */
    public static boolean onLivingFall(LivingEntity living, float distance) {

        if (distance >= 3.0) {
            if (living.hasEffect(SLIMED.get())) {
                Vec3 motion = living.getDeltaMovement();
                living.setDeltaMovement(motion.x, 0.08 * Math.sqrt(distance / 0.08), motion.z);
                living.hurtMarked = true;
                return false;
            }
        }
        return true;
    }

    /**
     * Called from {@code FishingHookMixin} when a fishing rod reels in loot.
     */
    public static void onItemFished(FishingHook hook) {

        if (!CoreCommonConfig.enableFishingExhaustion()) {
            return;
        }
        Entity player = hook.getOwner();
        if (!(player instanceof Player) || cofh.lib.util.Utils.isFakePlayer(player)) {
            return;
        }
        ((Player) player).causeFoodExhaustion(CoreCommonConfig.amountFishingExhaustion());
    }

    /**
     * Improved Mending and XP storage items. Called from {@code ExperienceOrbMixin} when a player can take an orb.
     *
     * @return true if the orb was handled here and vanilla's pickup must not run.
     */
    public static boolean onPickupXp(Player player, ExperienceOrb orb) {

        // Improved Mending
        if (CoreEnchantConfig.improvedMending()) {
            player.takeXpDelay = 2;
            player.take(orb, 1);
            // A merged orb carries `count` pickups of `value` each; use one here, as vanilla does (upstream dropped the rest).
            int pickupValue = orb.value;

            Map.Entry<EquipmentSlot, ItemStack> entry = getMostDamagedItem(player);
            if (entry != null) {
                ItemStack itemstack = entry.getValue();
                if (!itemstack.isEmpty() && itemstack.isDamaged()) {
                    int i = Math.min(orb.value * 2, itemstack.getDamageValue());
                    orb.value -= durabilityToXp(i);
                    itemstack.setDamageValue(itemstack.getDamageValue() - i);
                }
            }
            XpHelper.attemptStoreXP(player, orb);
            if (orb.value > 0) {
                player.giveExperiencePoints(orb.value);
            }
            orb.value = pickupValue;
            if (--orb.count <= 0) {
                orb.discard();
            }
            return true;
        }
        XpHelper.attemptStoreXP(player, orb);
        return false;
    }

    /**
     * Sapling growth reduction. Called from the tree grower mixins.
     *
     * @return false to stop the tree from growing.
     */
    public static boolean canGrowTree(RandomSource random) {

        if (!CoreCommonConfig.enableSaplingGrowthMod()) {
            return true;
        }
        return random.nextInt(CoreCommonConfig.amountSaplingGrowthMod()) == 0;
    }

    // region HELPERS
    private static Map.Entry<EquipmentSlot, ItemStack> getMostDamagedItem(Player player) {

        Map<EquipmentSlot, ItemStack> map = MENDING.getSlotItems(player);
        Map.Entry<EquipmentSlot, ItemStack> mostDamaged = null;
        if (map.isEmpty()) {
            return null;
        }
        double durability = 0.0D;

        for (Map.Entry<EquipmentSlot, ItemStack> entry : map.entrySet()) {
            ItemStack stack = entry.getValue();
            if (!stack.isEmpty() && getItemEnchantmentLevel(MENDING, stack) > 0) {
                if (calcDurabilityRatio(stack) > durability) {
                    mostDamaged = entry;
                    durability = calcDurabilityRatio(stack);
                }
            }
        }
        return mostDamaged;
    }

    private static int durabilityToXp(int durability) {

        return durability / 2;
    }

    private static int xpToDurability(int xp) {

        return xp * 2;
    }

    private static double calcDurabilityRatio(ItemStack stack) {

        return (double) stack.getDamageValue() / stack.getMaxDamage();
    }
    // endregion
}
