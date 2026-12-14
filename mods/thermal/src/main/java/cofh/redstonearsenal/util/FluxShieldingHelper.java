package cofh.redstonearsenal.util;

import cofh.core.compat.trinkets.TrinketsProxy;
import cofh.core.util.ProxyUtils;
import cofh.lib.util.helpers.MathHelper;
import cofh.redstonearsenal.capability.IFluxShieldedItem;
import cofh.redstonearsenal.network.client.FluxShieldingPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;
import java.util.function.Predicate;

import static cofh.redstonearsenal.init.RSASounds.SOUND_SHIELDING_BREAK;
import static cofh.redstonearsenal.init.RSASounds.SOUND_SHIELDING_RECHARGE;

public class FluxShieldingHelper {

    public static final String TAG_FLUX_SHIELD = "FluxShield";

    public static int currentCharges = 0;
    public static int maximumCharges = 0;

    public static ItemStack findShieldedItem(LivingEntity entity) {

        Predicate<ItemStack> isShieldedItem = i -> i.getItem() instanceof IFluxShieldedItem cap && cap.currCharges(i, entity) > 0;

        // ARMOR
        for (ItemStack piece : entity.getArmorSlots()) {
            if (isShieldedItem.test(piece)) {
                return piece;
            }
        }
        // CURIOS (Port: Trinkets slots)
        Container worn = TrinketsProxy.getAllWorn(entity);
        for (int i = 0; i < worn.getContainerSize(); ++i) {
            ItemStack slot = worn.getItem(i);
            if (isShieldedItem.test(slot)) {
                return slot;
            }
        }
        return ItemStack.EMPTY;
    }

    public static int[] countCharges(LivingEntity entity) {

        final int[] counter = {0, 0};
        if (entity == null) {
            return counter;
        }
        Consumer<ItemStack> count = i -> {
            counter[0] += getCurrCharges(entity, i);
            counter[1] += getMaxCharges(entity, i);
        };

        // ARMOR
        for (ItemStack item : entity.getArmorSlots()) {
            count.accept(item);
        }
        // CURIOS (Port: Trinkets slots)
        Container worn = TrinketsProxy.getAllWorn(entity);
        for (int i = 0; i < worn.getContainerSize(); ++i) {
            count.accept(worn.getItem(i));
        }
        return counter;
    }

    public static boolean hasFluxShieldCharge(LivingEntity entity) {

        return !findShieldedItem(entity).isEmpty();
    }

    public static boolean useFluxShieldCharge(LivingEntity entity) {

        return useFluxShieldCharge(entity, findShieldedItem(entity));
    }

    public static boolean useFluxShieldCharge(LivingEntity entity, ItemStack stack) {

        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof IFluxShieldedItem cap && cap.useCharge(stack, entity)) {
            onUseFluxShieldCharge(entity);
            return true;
        }
        return false;
    }

    public static int getCurrCharges(LivingEntity entity, ItemStack stack) {

        return !stack.isEmpty() && stack.getItem() instanceof IFluxShieldedItem cap ? cap.currCharges(stack, entity) : 0;
    }

    public static int getMaxCharges(LivingEntity entity, ItemStack stack) {

        return !stack.isEmpty() && stack.getItem() instanceof IFluxShieldedItem cap ? cap.maxCharges(stack, entity) : 0;
    }

    public static boolean equalCharges(LivingEntity entity, ItemStack a, ItemStack b) {

        return getCurrCharges(entity, a) == getCurrCharges(entity, b) && getMaxCharges(entity, a) == getMaxCharges(entity, b);
    }

    protected static void onUseFluxShieldCharge(LivingEntity entity) {

        entity.level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SOUND_SHIELDING_BREAK.get(), entity.getSoundSource(), 1.5F, 0.65F + MathHelper.RANDOM.nextFloat() * 0.2F);
        AABB bounds = entity.getBoundingBox();
        Vec3 pos = bounds.getCenter();
        if (!entity.level.isClientSide) {
            ((ServerLevel) entity.level).sendParticles(DustParticleOptions.REDSTONE, pos.x(), pos.y(), pos.z(), 20, bounds.getXsize() * 0.5 + 0.2, bounds.getYsize() * 0.5 + 0.2, bounds.getZsize() * 0.5 + 0.2, 0);
        }
    }

    public static void updateHUD(int currCharges, int maxCharges) {

        Player player = ProxyUtils.getClientPlayer();
        Level level = ProxyUtils.getClientWorld();
        if (maxCharges - currCharges < maximumCharges - currentCharges) {
            if (level != null && player != null) {
                level.playSound(player, player, SOUND_SHIELDING_RECHARGE.get(), SoundSource.PLAYERS, 0.75F, 0.3F * currCharges / maxCharges + 0.7F);
            }
        }
        currentCharges = currCharges;
        maximumCharges = maxCharges;
    }

    public static void updateHUD(int[] charges) {

        updateHUD(charges[0], charges[1]);
    }

    public static void updateHUD(Player player) {

        updateHUD(countCharges(player));
    }

    public static void updateHUD(ServerPlayer player) {

        FluxShieldingPacket.sendToClient(countCharges(player), player);
    }

}
