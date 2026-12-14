package cofh.ensorcellation.event;

import cofh.core.util.helpers.ArcheryHelper;
import cofh.ensorcellation.enchantment.*;
import cofh.ensorcellation.enchantment.override.FrostWalkerEnchantmentImp;
import cofh.lib.util.Utils;
import cofh.lib.util.constants.NBTTags;
import cofh.lib.util.helpers.MathHelper;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import cofh.core.reach.ReachHelper;
import cofh.lib.api.event.LivingDropsCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static cofh.core.util.references.EnsorcIDs.ID_REACH;
import static cofh.core.util.references.EnsorcIDs.ID_VITALITY;
import static cofh.ensorcellation.init.EnsorcEnchantments.*;
import static cofh.lib.util.Constants.*;
import static cofh.lib.util.Utils.getHeldEnchantmentLevel;
import static cofh.lib.util.Utils.getMaxEquippedEnchantmentLevel;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION;
import static net.minecraft.world.item.enchantment.Enchantments.FROST_WALKER;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.storage.loot.parameters.LootContextParams.*;

/**
 * Port: upstream's Forge event subscriber. Each handler is called from the place Forge fired its event:
 * <ul>
 *     <li>{@code LivingAttackEvent}, {@code LivingHurtEvent}, {@code LivingDamageEvent}, {@code LivingDropsEvent},
 *     {@code LivingExperienceDropEvent}, {@code LivingEquipmentChangeEvent}, {@code LivingTickEvent},
 *     {@code LivingEntityUseItemEvent.Finish}: {@code cofh.ensorcellation.mixin.LivingEntityMixin} and
 *     {@code PlayerMixin};</li>
 *     <li>{@code ItemFishedEvent}: {@code FishingHookMixin}; {@code PlayerXpEvent.PickupXp}: {@code ExperienceOrbMixin};</li>
 *     <li>{@code BlockEvent.BreakEvent} experience: {@code ServerPlayerGameModeMixin} and {@code BlockMixin};</li>
 *     <li>{@code PlayerEvent.BreakSpeed}: {@code PlayerMixin};</li>
 *     <li>{@code LivingDeathEvent}, {@code PlayerInteractEvent.RightClickItem}, {@code ServerTickEvent}: Fabric API
 *     events, registered in {@link #register()}.</li>
 * </ul>
 */
public class CommonEvents {

    /**
     * The player whose block break is dropping loot and experience (set by {@code ServerPlayerGameModeMixin}).
     */
    public static final ThreadLocal<Player> BLOCK_BREAKER = new ThreadLocal<>();

    private CommonEvents() {

    }

    public static void register() {

        ServerLivingEntityEvents.AFTER_DEATH.register(CommonEvents::handleLivingDeathEvent);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            handlePlayerRightClickEvent(player);
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });
        // Forge's RightClickBlock, which upstream also listened to: a click on a block fires before the item is used.
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            handlePlayerRightClickEvent(player);
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> handleTickEndEvent());
        ReachHelper.registerBlockReach(CommonEvents::getReachBonus);
        LivingDropsCallback.EVENT.register(LivingDropsCallback.HIGH, CommonEvents::handleLivingDropsEvent);
    }

    // region LIVING EVENTS

    /**
     * Forge: LivingAttackEvent (HIGHEST). Called at the start of {@code LivingEntity#hurt} on the server.
     */
    public static void handleLivingAttackEvent(LivingEntity entity, DamageSource source) {

        Entity attacker = source.getEntity();
        // MAGIC EDGE
        if (attacker instanceof LivingEntity) {
            int encMagicEdge = getHeldEnchantmentLevel((LivingEntity) attacker, MAGIC_EDGE.get());
            if (encMagicEdge > 0 && !source.isMagic()) {
                source.bypassArmor().setMagic();
            }
        }
    }

    /**
     * Forge: LivingDamageEvent (LOWEST), with the damage left after armor and absorption.
     */
    public static float handleLivingDamageEvent(LivingEntity entity, DamageSource source, float amount) {

        Entity attacker = source.getEntity();

        if (attacker instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) attacker;
            // CURSE OF MERCY
            int encMercy = getHeldEnchantmentLevel(living, CURSE_MERCY.get());
            if (encMercy > 0 && amount > entity.getHealth()) {
                amount = Math.max(0.0F, entity.getHealth() - 1.0F);
            }
        }
        return amount;
    }

    /**
     * Forge: LivingDeathEvent; Fabric's {@code ServerLivingEntityEvents.AFTER_DEATH}.
     */
    public static void handleLivingDeathEvent(LivingEntity entity, DamageSource source) {

        Entity attacker = source.getEntity();

        if (attacker instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) attacker;
            // LEECH
            int encLeech = getHeldEnchantmentLevel(living, LEECH.get());
            if (encLeech > 0) {
                (living).heal(encLeech);
            }
        }
    }

    /**
     * Forge: LivingDropsEvent (HIGH); CoFH's {@link LivingDropsCallback}. The extra drops are added to the event's list.
     */
    public static boolean handleLivingDropsEvent(LivingEntity entity, DamageSource source, Collection<ItemEntity> eventDrops, int lootingLevel, boolean recentlyHit) {

        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player) || !recentlyHit) {
            return false;
        }
        Player player = (Player) attacker;
        List<ItemEntity> drops = new ArrayList<>();
        // HUNTER
        int encHunter = getHeldEnchantmentLevel(player, HUNTER.get());
        if (encHunter > 0 && entity instanceof Animal) {

            LootTable table = entity.level.getServer().getLootTables().get(entity.getLootTable());
            LootContext.Builder contextBuilder = (new LootContext.Builder((ServerLevel) entity.level))
                    .withRandom(entity.level.random)
                    .withParameter(THIS_ENTITY, entity)
                    .withParameter(ORIGIN, entity.position())
                    .withParameter(DAMAGE_SOURCE, source)
                    .withOptionalParameter(KILLER_ENTITY, source.getEntity())
                    .withOptionalParameter(DIRECT_KILLER_ENTITY, source.getDirectEntity());
            contextBuilder = contextBuilder.withParameter(LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck());

            for (int i = 0; i < encHunter; ++i) {
                if (player.getRandom().nextInt(100) < HunterEnchantment.chance) {
                    for (ItemStack stack : table.getRandomItems(contextBuilder.create(LootContextParamSets.ENTITY))) {
                        ItemEntity drop = new ItemEntity(entity.level, entity.getX(), entity.getY(), entity.getZ(), stack);
                        drops.add(drop);
                    }
                }
            }
        }
        // OUTLAW
        int encDamageVillager = getHeldEnchantmentLevel(player, DAMAGE_VILLAGER.get());
        if (encDamageVillager > 0 && DamageVillagerEnchantment.validTarget(entity)) {
            int emeraldDrop = MathHelper.nextInt(0, encDamageVillager);
            if (emeraldDrop > 0) {
                ItemStack stack = new ItemStack(Items.EMERALD, emeraldDrop);
                ItemEntity drop = new ItemEntity(entity.level, entity.getX(), entity.getY(), entity.getZ(), stack);
                drops.add(drop);
            }
        }
        // VORPAL
        int encVorpal = getHeldEnchantmentLevel(player, VORPAL.get());
        if (encVorpal > 0) {
            ItemStack itemSkull = ItemStack.EMPTY;
            if (entity.level.random.nextInt(100) < VorpalEnchantment.headBase + VorpalEnchantment.headLevel * encVorpal) {
                if (entity instanceof ServerPlayer) {
                    Player target = (ServerPlayer) entity;
                    itemSkull = new ItemStack(PLAYER_HEAD);
                    CompoundTag tag = new CompoundTag();
                    tag.putString(NBTTags.TAG_SKULL_OWNER, target.getName().getString());
                    itemSkull.setTag(tag);
                } else if (entity instanceof Skeleton) {
                    itemSkull = new ItemStack(SKELETON_SKULL);
                } else if (entity instanceof WitherSkeleton) {
                    itemSkull = new ItemStack(WITHER_SKELETON_SKULL);
                } else if (entity instanceof Zombie) {
                    itemSkull = new ItemStack(ZOMBIE_HEAD);
                } else if (entity instanceof Creeper) {
                    itemSkull = new ItemStack(CREEPER_HEAD);
                }
            }
            if (!itemSkull.isEmpty()) {
                ItemEntity drop = new ItemEntity(entity.level, entity.getX(), entity.getY(), entity.getZ(), itemSkull);
                drop.setPickUpDelay(10);
                drops.add(drop);
            }
        }
        eventDrops.addAll(drops);
        return false;
    }

    /**
     * Forge: LivingEquipmentChangeEvent. Called when {@code LivingEntity#collectEquipmentChanges} found changes.
     */
    public static void handleLivingEquipmentChangeEvent(LivingEntity entity) {

        // REACH
        // Port: Forge's REACH_DISTANCE is Reach Entity Attributes' reach attribute when that mod is installed (Tekxit 4
        // has it through Create); otherwise cofh.core.reach adds getReachBonus where vanilla checks block reach.
        if (ReachHelper.usesAttributes()) {
            ReachHelper.setBlockReachModifier(entity, UUID_ENCH_REACH_DISTANCE, ID_REACH, getMaxEquippedEnchantmentLevel(entity, REACH.get()));
        }
        // VITALITY
        int encVitality = getMaxEquippedEnchantmentLevel(entity, VITALITY.get());
        AttributeInstance healthAttr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.removeModifier(UUID_ENCH_VITALITY_HEALTH);
            if (encVitality > 0) {
                healthAttr.addTransientModifier(new AttributeModifier(UUID_ENCH_VITALITY_HEALTH, ID_VITALITY, encVitality * VitalityEnchantment.health, ADDITION));
            }
        }
        // Shield must be ACTIVE; see handleLivingUpdateEvent in ShieldEnchEvents.
    }

    /**
     * Forge: LivingExperienceDropEvent, with the experience {@code LivingEntity#dropExperience} is about to award.
     *
     * @return the experience to drop (0 where Forge's event was cancelled).
     */
    public static int handleLivingExperienceDropEvent(LivingEntity entity, @Nullable Player player, int droppedExperience) {

        if (player != null) {
            // CURSE OF FOOLISHNESS
            int encFool = getMaxEquippedEnchantmentLevel(player, CURSE_FOOL.get());
            if (encFool > 0) {
                return 0;
            }
            // EXP BOOST
            int encExpBoost = getMaxEquippedEnchantmentLevel(player, XP_BOOST.get());
            if (encExpBoost > 0) {
                droppedExperience = XpBoostEnchantment.getExp(droppedExperience, encExpBoost, player.level.random);
            }
        }
        return droppedExperience;
    }

    /**
     * Forge: LivingHurtEvent, with the damage before armor (called where Forge called {@code ForgeHooks#onLivingHurt}
     * in {@code actuallyHurt}).
     */
    public static float handleLivingHurtEvent(LivingEntity entity, DamageSource source, float amount) {

        Entity attacker = source.getEntity();

        if (!(attacker instanceof LivingEntity)) {
            return amount;
        }
        LivingEntity living = (LivingEntity) attacker;

        // VOLLEY (Port: from CoFH Core's ArcheryEvents#handleLivingHurtEvent, HIGH priority)
        if (source.msgId.equals(DAMAGE_ARROW)) {
            int encVolley = getHeldEnchantmentLevel(living, VOLLEY.get());
            if (encVolley > 0) {
                entity.invulnerableTime = 0;
            }
        }
        int encDamageEnder = getHeldEnchantmentLevel(living, DAMAGE_ENDER.get());
        if (encDamageEnder > 0 && DamageEnderEnchantment.validTarget(entity)) {
            amount = amount + DamageEnderEnchantment.getExtraDamage(encDamageEnder);
        }
        // TODO: Revisit if Ravagers and Witches are reclassified in future.
        int encDamageIllager = getHeldEnchantmentLevel(living, DAMAGE_ILLAGER.get());
        if (encDamageIllager > 0 && DamageIllagerEnchantment.validTarget(entity)) {
            amount = amount + DamageIllagerEnchantment.getExtraDamage(encDamageIllager);
        }
        int encDamageVillager = getHeldEnchantmentLevel(living, DAMAGE_VILLAGER.get());
        if (encDamageVillager > 0 && DamageVillagerEnchantment.validTarget(entity)) {
            amount = amount + DamageVillagerEnchantment.getExtraDamage(encDamageVillager);
        }
        // CAVALIER
        int encCavalier = getHeldEnchantmentLevel(living, CAVALIER.get());
        if (encCavalier > 0 && living.getVehicle() != null) {
            amount = amount * (1 + CavalierEnchantment.damageMult * MathHelper.nextInt(1, encCavalier));
        }
        // FROST ASPECT
        int encFrostAspect = getHeldEnchantmentLevel(living, FROST_ASPECT.get());
        if (encFrostAspect > 0) {
            FrostAspectEnchantment.onHit(entity, encFrostAspect);
            // Target check is for additional damage, not effect in general.
            if (FrostAspectEnchantment.validTarget(entity)) {
                amount = amount + FrostAspectEnchantment.getExtraDamage(encFrostAspect);
            }
        }
        // MAGIC EDGE
        int encMagicEdge = getHeldEnchantmentLevel(living, MAGIC_EDGE.get());
        if (encMagicEdge > 0 && source.isMagic()) {
            amount = amount + MagicEdgeEnchantment.getExtraDamage(encMagicEdge);
            MagicEdgeEnchantment.onHit(entity, encMagicEdge);
        }
        // VORPAL
        int encVorpal = getHeldEnchantmentLevel(living, VORPAL.get());
        if (encVorpal > 0 && entity.level.random.nextInt(100) < VorpalEnchantment.critBase + VorpalEnchantment.critLevel * encVorpal) {
            amount = amount * VorpalEnchantment.critDamage;
            VorpalEnchantment.onHit(entity, encVorpal);
        }
        // INSTIGATING
        int encInstigating = getHeldEnchantmentLevel(living, INSTIGATING.get());
        if (encInstigating > 0 && entity.getHealth() >= entity.getMaxHealth()) {
            amount = amount * (1 + encInstigating);
        }
        return amount;
    }

    /**
     * Forge: LivingTickEvent. Called at the start of {@code LivingEntity#tick}.
     */
    public static void handleLivingUpdateEvent(LivingEntity entity) {

        // FROST WALKER
        // Port: server only; vanilla Frost Walker also only changes blocks on the server.
        if (entity.level.isClientSide) {
            return;
        }
        int encFrostWalker = getMaxEquippedEnchantmentLevel(entity, FROST_WALKER);
        if (encFrostWalker > 0) {
            FrostWalkerEnchantment.onEntityMoved(entity, entity.level, entity.blockPosition(), encFrostWalker);
            FrostWalkerEnchantmentImp.freezeNearby(entity, entity.level, entity.blockPosition(), encFrostWalker);
        }
    }

    /**
     * Forge: LivingEntityUseItemEvent.Finish, with a copy of the stack before it was used.
     */
    public static void handleItemUseFinish(LivingEntity entity, ItemStack item) {

        if (!(entity instanceof Player) || Utils.isFakePlayer(entity)) {
            return;
        }
        FoodProperties food = item.getItem().getFoodProperties();
        if (food != null) {
            // GOURMAND
            int encGourmand = getMaxEquippedEnchantmentLevel(entity, GOURMAND.get());
            if (encGourmand > 0 && food != null) {
                int foodLevel = food.getNutrition();
                float foodSaturation = food.getSaturationModifier();

                FoodData playerStats = ((Player) entity).getFoodData();
                int playerFood = playerStats.getFoodLevel();

                playerStats.eat(foodLevel + encGourmand, foodSaturation + encGourmand * 0.1F);
                playerStats.setFoodLevel(Math.min(playerFood + encGourmand, MAX_FOOD_LEVEL));
            }
        }
    }

    /**
     * Forge: LivingEntityUseItemEvent.Tick (CoFH Core's ArcheryEvents#handleItemUseTickEvent): Quickdraw.
     *
     * @return the new remaining use duration.
     */
    public static int handleItemUseTick(LivingEntity entity, ItemStack item, int duration) {

        int encQuickDraw = Utils.getItemEnchantmentLevel(QUICK_DRAW.get(), item);
        if (encQuickDraw > 0 && duration > item.getUseDuration() - 20) {
            duration = duration - encQuickDraw;
        }
        return duration;
    }

    /**
     * Forge: ItemFishedEvent (LOW). Called from {@code FishingHook#retrieve} when the rod reels in loot.
     */
    public static void handleItemFishedEvent(FishingHook hook) {

        Entity angler = hook.getOwner();
        if (!(angler instanceof Player)) {
            return;
        }
        Player player = (Player) angler;
        // ANGLER
        int encAngler = getHeldEnchantmentLevel(player, ANGLER.get());
        if (encAngler > 0) {
            ItemStack fishingRod = player.getMainHandItem();

            LootContext.Builder contextBuilder = (new LootContext.Builder((ServerLevel) hook.level))
                    .withParameter(ORIGIN, hook.position())
                    .withParameter(TOOL, fishingRod)
                    .withRandom(hook.level.random)
                    .withLuck((float) hook.luck + player.getLuck());
            contextBuilder.withParameter(KILLER_ENTITY, player).withParameter(THIS_ENTITY, hook);
            LootTable table = hook.level.getServer().getLootTables().get(BuiltInLootTables.FISHING);
            List<ItemStack> list = new ArrayList<>();

            for (int i = 0; i < encAngler; ++i) {
                if (player.getRandom().nextInt(100) < AnglerEnchantment.chance) {
                    list.addAll(table.getRandomItems(contextBuilder.create(LootContextParamSets.FISHING)));
                }
            }
            for (ItemStack stack : list) {
                ItemEntity drop = new ItemEntity(hook.level, hook.getX(), hook.getY(), hook.getZ(), stack);
                double d0 = player.getX() - hook.getX();
                double d1 = player.getY() - hook.getY();
                double d2 = player.getZ() - hook.getZ();
                double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                drop.setDeltaMovement(d0 * 0.1D, d1 * 0.1D + Math.sqrt(d3) * 0.08D, d2 * 0.1D);
                hook.level.addFreshEntity(drop);
                if (stack.is(ItemTags.FISHES)) {
                    player.awardStat(Stats.FISH_CAUGHT, 1);
                }
            }
        }
        // EXP BOOST
        int encExpBoost = getMaxEquippedEnchantmentLevel(player, XP_BOOST.get());
        if (encExpBoost > 0) {
            hook.level.addFreshEntity(new ExperienceOrb(player.level, player.getX(), player.getY() + 0.5D, player.getZ() + 0.5D, XpBoostEnchantment.getExp(0, encExpBoost, player.level.random)));
        }
    }

    /**
     * Forge: PlayerXpEvent.PickupXp (HIGHEST).
     *
     * @return true if the pickup was cancelled.
     */
    public static boolean handlePickupXpEvent(Player player, ExperienceOrb orb) {

        // CURSE OF FOOLISHNESS
        int encFool = getMaxEquippedEnchantmentLevel(player, CURSE_FOOL.get());
        if (encFool > 0) {
            orb.value = 0;
            orb.discard();
            return true;
        }
        return false;
    }
    // endregion

    // region PLAYER INTERACTION

    /**
     * Forge: PlayerInteractEvent.RightClickItem/RightClickBlock/RightClickEmpty; Fabric's {@code UseItemCallback} and
     * {@code UseBlockCallback}, the server-side points where Forge fired RightClickItem and RightClickBlock (a click on
     * a block fires both, as upstream). RightClickEmpty was client-only, where this handler returns at once.
     */
    public static void handlePlayerRightClickEvent(Player player) {

        if (player.fishing == null || Utils.isClientWorld(player.level)) {
            return;
        }
        FishingHook hook = player.fishing;
        Entity entity = hook.getHookedIn();

        if (entity instanceof Player && !PilferingEnchantment.allowPlayerStealing) {
            return;
        }
        int encPilfer = getHeldEnchantmentLevel(player, PILFERING.get());
        if (encPilfer > 0 && entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            ItemStack armor = stealArmor(living);
            if (armor.isEmpty()) {
                return;
            }
            ItemEntity armorEntity = new ItemEntity(living.level, living.getX(), living.getY() + 0.5D, living.getZ(), armor);
            armorEntity.setOwner(player.getUUID());
            armorEntity.setPickUpDelay(5);
            armorEntity.level.addFreshEntity(armorEntity);
            armorEntity.setPos(player.getX(), player.getY(), player.getZ());
        }
    }
    // endregion

    // region BLOCK BREAKING

    /**
     * Forge: BlockEvent.BreakEvent's experience. Called with the experience a block broken by a player drops.
     */
    public static int handleBlockBreakEvent(Player player, int expToDrop) {

        if (player == null) {
            return expToDrop;
        }
        if (expToDrop > 0) {
            // CURSE OF FOOLISHNESS
            int encFool = getMaxEquippedEnchantmentLevel(player, CURSE_FOOL.get());
            if (encFool > 0) {
                return 0;
            }
            // EXP BOOST
            int encExpBoost = getMaxEquippedEnchantmentLevel(player, XP_BOOST.get());
            if (encExpBoost > 0) {
                expToDrop = XpBoostEnchantment.getExp(expToDrop, encExpBoost, player.level.random);
            }
        }
        return expToDrop;
    }

    /**
     * Forge: PlayerEvent.BreakSpeed (LOW), with the break speed the other handlers have produced.
     * <p>
     * Port: upstream returned {@code max(newSpeed, originalSpeed * 5)}, which kept one of the two underwater penalties
     * when Thermal's diving chestplate already removed the other. As with the diving armour fix, Air Affinity here
     * removes the airborne penalty on top of the others.
     */
    public static float handleBreakSpeedEvent(Player player, float speed) {

        // AIR AFFINITY
        int encAirAffinity = getMaxEquippedEnchantmentLevel(player, AIR_AFFINITY.get());
        if (encAirAffinity > 0 && !player.isOnGround()) {
            return speed * 5.0F;
        }
        return speed;
    }
    // endregion

    public static void handleTickEndEvent() {

        FireRebukeEnchantment.setFireToMobs();
    }

    // region REACH

    /**
     * Port: Forge's REACH_DISTANCE attribute, which upstream raised by the Reach level on equipment change. With Reach
     * Entity Attributes installed the same modifier goes on its reach attribute ({@link #handleLivingEquipmentChangeEvent});
     * otherwise {@code cofh.core.reach} reads this bonus where vanilla checks block reach.
     */
    public static int getReachBonus(Player player) {

        return getMaxEquippedEnchantmentLevel(player, REACH.get());
    }

    /**
     * A squared block interaction distance, lengthened by the player's block reach bonus (Reach).
     */
    public static double extendReachSqr(Player player, double distanceSqr) {

        return ReachHelper.extendBlockReachSqr(player, distanceSqr);
    }
    // endregion

    // region ARCHERY

    /**
     * Upstream CoFH Core fired every shot of a valid bow through {@code ArcheryHelper#fireArrow}, which applies Volley and
     * Trueshot; bows with either enchantment are fired there ({@code cofh.ensorcellation.mixin.BowItemMixin}).
     */
    public static boolean firesThroughArcheryHelper(ItemStack bow) {

        return ArcheryHelper.validBow(bow) && (Utils.getItemEnchantmentLevel(VOLLEY.get(), bow) > 0 || Utils.getItemEnchantmentLevel(TRUESHOT.get(), bow) > 0);
    }
    // endregion

    // region HELPERS
    private static ItemStack stealArmor(LivingEntity living) {

        ItemStack stack = ItemStack.EMPTY;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (living.getItemBySlot(slot).isEmpty()) {
                continue;
            }
            stack = living.getItemBySlot(slot);
            living.setItemSlot(slot, ItemStack.EMPTY);
            break;
        }
        return stack;
    }
    // endregion
}
