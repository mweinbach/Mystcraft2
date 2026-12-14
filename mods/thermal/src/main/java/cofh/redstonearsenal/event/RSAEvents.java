package cofh.redstonearsenal.event;

import cofh.core.reach.ReachHelper;
import cofh.core.util.helpers.AreaEffectHelper;
import cofh.redstonearsenal.item.FluxArmorItem;
import cofh.redstonearsenal.item.FluxSickleItem;
import cofh.redstonearsenal.item.FluxTridentItem;
import cofh.redstonearsenal.util.FluxShieldingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import static net.minecraft.world.entity.EquipmentSlot.MAINHAND;

/**
 * Port: upstream's Forge event subscribers. Each handler is called from a Fabric API event or from a mixin in
 * {@code cofh.redstonearsenal.mixin} at the point where Forge fired the event:
 * <ul>
 * <li>{@code AttackEntityEvent} and {@code IForgeItem#onLeftClickEntity}: Fabric's {@link AttackEntityCallback};</li>
 * <li>{@code LivingFallEvent} and {@code PlayerFlyableFallEvent}: {@code PlayerMixin} around {@code causeFallDamage};</li>
 * <li>{@code LivingEquipmentChangeEvent}: {@code LivingEntityMixin} in {@code collectEquipmentChanges};</li>
 * <li>{@code PlayerEvent.BreakSpeed}: {@code BlockBehaviourMixin} in {@code getDestroyProgress};</li>
 * <li>{@code BlockToolModificationEvent} (Flux Shovel): {@code FluxShovelItem#useOn} itself;</li>
 * <li>{@code LivingAttackEvent}: {@code LivingEntityMixin} at the head of {@code hurt};</li>
 * <li>{@code LivingHurtEvent}: {@code LivingEntityMixin} and {@code PlayerMixin} around {@code actuallyHurt}.</li>
 * </ul>
 */
public class RSAEvents {

    private RSAEvents() {

    }

    public static void register() {

        // Forge: the Flux Trident's ATTACK_RANGE modifier, without Reach Entity Attributes (cofh.core.reach).
        ReachHelper.registerEntityReach(FluxTridentItem::getHeldAttackRangeBonus);

        AttackEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
            if (player.isSpectator()) {
                return InteractionResult.PASS;
            }
            handleAttackEntityEvent(player, target);
            // Forge: IForgeItem#onLeftClickEntity; returning true cancels the attack.
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof FluxSickleItem sickle && sickle.onLeftClickEntity(stack, player, target)
                    || stack.getItem() instanceof FluxTridentItem trident && trident.onLeftClickEntity(stack, player, target)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    public static void handleAttackEntityEvent(Player player, Entity target) {

        ItemStack stack = player.getMainHandItem();
        // Flux Trident
        if (stack.getItem() instanceof FluxTridentItem trident && player.isAutoSpinAttack()) {
            if (trident.plungeAttack(player.level, player, stack)) {
                target.invulnerableTime = 0;
            }
        }
    }

    /**
     * Forge's {@code LivingFallEvent} for players.
     *
     * @return the fall damage multiplier, or a negative value if the fall is cancelled.
     */
    public static float handleLivingFallEvent(Player player, float damageMultiplier) {

        // Flux Trident
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof FluxTridentItem trident && player.isAutoSpinAttack()) {
            if (trident.plungeAttack(player.level, player, stack)) {
                FluxTridentItem.stopSpinAttack(player);
                return -1.0F;
            } else {
                return 0.4F;
            }
        }
        return damageMultiplier;
    }

    public static void handlePlayerFlyableFallEvent(Player player) {

        // Flux Trident
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof FluxTridentItem trident && player.isAutoSpinAttack()) {
            if (trident.plungeAttack(player.level, player, stack)) {
                FluxTridentItem.stopSpinAttack(player);
            }
        }
    }

    public static void handleLivingEquipmentChangeEvent(LivingEntity entity, EquipmentSlot slot, ItemStack from, ItemStack to) {

        //Flux Trident
        if (slot.equals(MAINHAND) && entity.isAutoSpinAttack()
                && from.getItem() instanceof FluxTridentItem && !(to.getItem() instanceof FluxTridentItem)) {
            FluxTridentItem.stopSpinAttack(entity);
        }
    }

    public static float handleBreakSpeedEvent(Player player, BlockState state, BlockPos pos, float speed) {

        ItemStack stack = player.getMainHandItem();
        // Flux Sickle
        if (stack.getItem() instanceof FluxSickleItem sickle && speed > 0.0F &&
                sickle.isEmpowered(stack) && !AreaEffectHelper.isMature(player.level, pos, state)) {
            return 0.0F;
        }
        return speed;
    }

    /**
     * Forge's {@code LivingAttackEvent}.
     *
     * @return false if the attack is cancelled.
     */
    public static boolean handleLivingAttackEvent(LivingEntity target, DamageSource source, float amount) {

        // Flux Shielding
        if (amount <= 500.0F && !(target instanceof Player player && (player.isCreative() || player.isSpectator())) && !(source.isBypassArmor() && source.isBypassMagic())) {
            ItemStack shieldedItem = FluxShieldingHelper.findShieldedItem(target);
            if (!shieldedItem.isEmpty()) {
                if (target.invulnerableTime > 0) {
                    return false;
                } else if (FluxShieldingHelper.useFluxShieldCharge(target, shieldedItem)) {
                    target.invulnerableTime = 10;
                    if (target instanceof ServerPlayer) {
                        FluxShieldingHelper.updateHUD((ServerPlayer) target);
                    }
                    return false;
                }
                return true;
            }
        }

        // Flux Armor Helmet Damage
        if (source.isDamageHelmet()) {
            ItemStack helmet = target.getItemBySlot(EquipmentSlot.HEAD);
            float damage = Math.max(0.5F, amount * 0.25F);
            if (helmet.getItem() instanceof FluxArmorItem armor) {
                int use = Math.min((int) (damage * armor.getEnergyPerUse(false)), armor.getEnergyStored(helmet));
                armor.useEnergy(helmet, use, target);
            }
        }
        return true;
    }

    /**
     * Forge's {@code LivingHurtEvent}.
     *
     * @return the modified damage amount.
     */
    public static float handleLivingHurtEvent(LivingEntity target, DamageSource source, float amount) {

        // Flux Shielding
        if (source.isBypassArmor() && source.isBypassMagic()) {
            return amount;
        }
        if (amount <= 0.0F) {
            return amount;
        }
        if (FluxShieldingHelper.useFluxShieldCharge(target)) {
            amount = Math.max(amount - 500.0F, 0);
            if (target instanceof ServerPlayer) {
                FluxShieldingHelper.updateHUD((ServerPlayer) target);
            }
        } else if (!source.isBypassArmor()) { // Flux Armor Damage
            float damage = Math.max(0.5F, amount * 0.25F);
            target.getArmorSlots().forEach(stack -> {
                if (stack.getItem() instanceof FluxArmorItem armor) {
                    int use = Math.min((int) (damage * armor.getEnergyPerUse(false)), armor.getEnergyStored(stack));
                    armor.useEnergy(stack, use, target);
                }
            });
        }
        return amount;
    }

}
