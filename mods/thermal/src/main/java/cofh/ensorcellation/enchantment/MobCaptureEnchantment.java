package cofh.ensorcellation.enchantment;

import cofh.lib.enchantment.EnchantmentCoFH;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

import static cofh.lib.util.constants.ModIds.ID_ENSORCELLATION;

/**
 * Mob Capture: reeling in a mob hooked by the rod can catch it in a spawn egg.
 * <p>
 * Port (finished by the port): upstream's {@code nyi.MobCaptureEnchantment} is a commented-out 1.16 stub with its costs,
 * fishing rods, max level 2, treasure status and two unused fields, {@code captureBase = 10} and
 * {@code captureLevel = 5}. The port's design reads those as percentages: when the rod reels in a hooked mob, the
 * capture chance is {@code captureBase + captureLevel * level} (15% at I, 20% at II). A captured mob is removed and its
 * spawn egg flies to the angler like a fished item, carrying the mob's data (name, health, equipment, age, variant;
 * not its position, motion, UUID, passengers or leash) in the egg's {@code EntityTag}, which vanilla applies when the
 * egg is used. Only mobs with a spawn egg can be caught; not players, bosses ({@code #c:bosses}), mobs in
 * {@link #BLACKLIST}, or pets owned by someone else. Applied by {@code cofh.ensorcellation.mixin.FishingHookMixin}
 * instead of the pull.
 */
public class MobCaptureEnchantment extends EnchantmentCoFH {

    public static final TagKey<EntityType<?>> BLACKLIST = TagKey.create(Registry.ENTITY_TYPE_REGISTRY, new ResourceLocation(ID_ENSORCELLATION, "mob_capture_blacklist"));
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registry.ENTITY_TYPE_REGISTRY, new ResourceLocation("c", "bosses"));

    /**
     * Entity data that must not travel in the egg (vanilla's spawn egg merges the tag into the new mob).
     */
    private static final List<String> STRIPPED_TAGS = List.of("UUID", "Pos", "Motion", "Rotation", "FallDistance", "Fire", "Air", "OnGround",
            "PortalCooldown", "Passengers", "Leash", "Brain", "HurtTime", "HurtByTimestamp", "DeathTime", "FallFlying", "SleepingX", "SleepingY", "SleepingZ");

    public static int captureBase = 10;
    public static int captureLevel = 5;

    public MobCaptureEnchantment() {

        super(Rarity.VERY_RARE, EnchantmentCategory.FISHING_ROD, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        maxLevel = 2;
        treasureEnchantment = true;
    }

    @Override
    public int getMinCost(int level) {

        return 10 + (level - 1) * 9;
    }

    @Override
    protected int maxDelegate(int level) {

        return getMinCost(level) + 15;
    }

    // region CAPTURE
    public static int captureChance(int level) {

        return level <= 0 ? 0 : captureBase + captureLevel * level;
    }

    /**
     * The spawn egg a mob can be caught in by {@code angler}, or null if it cannot be caught.
     */
    @Nullable
    public static SpawnEggItem eggFor(Entity entity, @Nullable Player angler) {

        if (!(entity instanceof Mob mob) || !mob.isAlive() || mob.getType().is(BOSSES) || mob.getType().is(BLACKLIST)) {
            return null;
        }
        if (mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null && (angler == null || !ownable.getOwnerUUID().equals(angler.getUUID()))) {
            return null;
        }
        return SpawnEggItem.byId(mob.getType());
    }

    /**
     * The spawn egg for {@code mob}, with the mob's data in {@code EntityTag}.
     */
    public static ItemStack createEgg(Mob mob, SpawnEggItem eggItem) {

        ItemStack egg = new ItemStack(eggItem);
        CompoundTag data = mob.saveWithoutId(new CompoundTag());
        STRIPPED_TAGS.forEach(data::remove);
        data.putString("id", Registry.ENTITY_TYPE.getKey(mob.getType()).toString());
        egg.getOrCreateTag().put("EntityTag", data);
        return egg;
    }

    /**
     * Tries to catch the hooked mob for {@code angler}; on success the mob is gone and its egg is on its way.
     *
     * @return true if the mob was caught (the rod then does not pull it).
     */
    public static boolean tryCapture(Entity hooked, Player angler, int encLevel) {

        if (encLevel <= 0 || !(hooked.level instanceof ServerLevel world) || !(hooked instanceof Mob mob)) {
            return false;
        }
        SpawnEggItem eggItem = eggFor(mob, angler);
        if (eggItem == null || world.random.nextInt(100) >= captureChance(encLevel)) {
            return false;
        }
        ItemStack egg = createEgg(mob, eggItem);
        mob.ejectPassengers();
        mob.stopRiding();
        mob.dropLeash(true, true);

        // Like a fished item (FishingHook#retrieve): thrown from the mob towards the angler.
        ItemEntity item = new ItemEntity(world, mob.getX(), mob.getY(0.5D), mob.getZ(), egg);
        Vec3 toAngler = angler.position().subtract(item.position());
        item.setDeltaMovement(toAngler.x * 0.1D, toAngler.y * 0.1D + Math.sqrt(Math.sqrt(toAngler.lengthSqr())) * 0.08D, toAngler.z * 0.1D);
        world.addFreshEntity(item);

        world.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5D), mob.getZ(), 12, mob.getBbWidth() * 0.5D, mob.getBbHeight() * 0.5D, mob.getBbWidth() * 0.5D, 0.02D);
        world.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1.0F, 0.8F + world.random.nextFloat() * 0.4F);
        mob.discard();
        return true;
    }
    // endregion

}
