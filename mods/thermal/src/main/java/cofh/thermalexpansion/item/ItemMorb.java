package cofh.thermalexpansion.item;

import cofh.core.item.ItemCoFH;
import cofh.thermalexpansion.entity.projectile.EntityMorb;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static net.minecraft.ChatFormatting.GRAY;
import static net.minecraft.ChatFormatting.YELLOW;

/**
 * Thermal Expansion 1.12's {@code ItemMorb}: a throwable that captures the mob it hits, keeping the mob's data in the
 * item (1.12 layout: the entity's NBT with its {@code id} at the top of the item tag; position, motion, UUID and similar
 * keys are removed), and releases it where it lands. The Standard Morb (1.12 meta 0) comes back 25% of the time after
 * a release, the Reusable Morb (meta 1) always. Only mobs with spawn eggs can be caught (1.12 rule), minus a
 * configurable blacklist. The Morbs creative tab holds a generic Morb (a fresh mob of the type) for every such mob.
 * <p>
 * The Stasis Morb (meta 2) is finished by the port: 1.12 shipped its model variant and texture but no item. It works
 * like the Reusable Morb, and the mob it releases is held in stasis (no AI, never despawns).
 */
public class ItemMorb extends ItemCoFH {

    public static final String GENERIC = "Generic";
    public static final int REUSE_CHANCE = 25;

    public static List<String> blacklist = new ArrayList<>();

    public static final int TYPE_STANDARD = 0;
    public static final int TYPE_REUSABLE = 1;
    /** Finished by the port: 1.12 had a "stasis" model variant and texture but no item. */
    public static final int TYPE_STASIS = 2;
    public static final String[] TYPES = {"standard", "reusable", "stasis"};

    protected final int type;
    protected final Supplier<List<ItemMorb>> morbs;

    public ItemMorb(Properties builder, int type, Supplier<List<ItemMorb>> morbs) {

        super(builder);
        this.type = type;
        this.morbs = morbs;
    }

    public int getMorbType() {

        return type;
    }

    @Override
    public String getDescriptionId() {

        return "item.thermalexpansion.morb." + TYPES[type] + ".name";
    }

    public static boolean hasEntity(ItemStack stack) {

        return stack.getTag() != null && stack.getTag().contains("id");
    }

    @Nullable
    public static EntityType<?> getEntityType(ItemStack stack) {

        if (!hasEntity(stack)) {
            return null;
        }
        return EntityType.byString(stack.getTag().getString("id")).orElse(null);
    }

    @Override
    public Component getName(ItemStack stack) {

        Component entityName = Component.translatable("info.cofh.empty");
        EntityType<?> entityType = getEntityType(stack);
        if (entityType != null) {
            entityName = entityType.getDescription();
        }
        return Component.translatable(getDescriptionId(stack)).append(" (").append(entityName).append(")");
    }

    @Override
    protected void tooltipDelegate(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {

        tooltip.add(Component.translatable("info.thermalexpansion.morb.a.0").withStyle(GRAY));
        if (type > 0) {
            tooltip.add(Component.translatable("info.thermalexpansion.morb.a.1").withStyle(YELLOW));
        }
        if (type == TYPE_STASIS) {
            tooltip.add(Component.translatable("info.thermalexpansion.morb.a.2").withStyle(YELLOW));
        }
        if (!hasEntity(stack)) {
            tooltip.add(Component.translatable("info.thermalexpansion.morb.b.0").withStyle(GRAY));
        } else {
            if (stack.getTag().contains(GENERIC)) {
                tooltip.add(Component.translatable("info.thermalexpansion.morb.b.2").withStyle(YELLOW));
            }
            tooltip.add(Component.translatable("info.thermalexpansion.morb.b.1").withStyle(GRAY));
        }
    }

    @Override
    public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {

        if (!allowedIn(group)) {
            return;
        }
        if (type == TYPE_STANDARD) {
            for (ItemMorb morb : morbs.get()) {
                items.add(new ItemStack(morb));
            }
            for (String id : validMobs()) {
                items.add(setTag(new ItemStack(this), id, true));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        CompoundTag nbt = stack.getTag() == null ? new CompoundTag() : stack.getTag().copy();
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1.0F, 1.0F / (world.random.nextFloat() * 0.4F + 0.8F));
        if (!world.isClientSide) {
            EntityMorb morb = new EntityMorb(world, player, (byte) type, nbt);
            morb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
            world.addFreshEntity(morb);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    // region HELPERS
    public static ItemStack setTag(ItemStack container, String entityId, boolean genericTag) {

        if (entityId != null && !entityId.isEmpty()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", entityId);
            if (genericTag) {
                tag.putBoolean(GENERIC, true);
            }
            container.setTag(tag);
        }
        return container;
    }

    /** 1.12 {@code validMobs}: every mob with a spawn egg, minus the blacklist. */
    public static Set<String> validMobs() {

        Set<String> mobs = new LinkedHashSet<>();
        for (SpawnEggItem egg : SpawnEggItem.eggs()) {
            EntityType<?> entityType = egg.getType(null);
            ResourceLocation id = Registry.ENTITY_TYPE.getKey(entityType);
            if (!blacklist.contains(id.toString())) {
                mobs.add(id.toString());
            }
        }
        return mobs;
    }

    public static boolean isValidMob(Entity entity) {

        return entity instanceof Mob && entity.isAlive() && validMobs().contains(Registry.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    /** 1.12 {@code getMorb}: a Morb of the given type holding the given entity data (generic data is kept generic). */
    public static ItemStack getMorb(ItemMorb item, @Nullable CompoundTag nbt) {

        ItemStack stack = new ItemStack(item);
        if (nbt != null && validMobs().contains(nbt.getString("id"))) {
            if (nbt.contains(GENERIC)) {
                setTag(stack, nbt.getString("id"), true);
            } else {
                CompoundTag tag = nbt.copy();
                for (String key : new String[]{"Pos", "Motion", "Rotation", "FallDistance", "Fire", "Air", "OnGround", "Dimension", "PortalCooldown", "UUID", "UUIDMost", "UUIDLeast", "Leash", "Leashed"}) {
                    tag.remove(key);
                }
                stack.setTag(tag);
            }
        }
        return stack;
    }

    /** The entity's data as a Morb holds it (1.12 {@code serializeNBT}: the id plus the entity's save data). */
    public static CompoundTag serializeEntity(Entity entity) {

        CompoundTag tag = new CompoundTag();
        tag.putString("id", Registry.ENTITY_TYPE.getKey(entity.getType()).toString());
        entity.saveWithoutId(tag);
        return tag;
    }

    /** The Morb item of a type (0 standard, 1 reusable, 2 stasis). */
    public ItemMorb ofType(int morbType) {

        return morbs.get().get(Math.max(0, Math.min(morbType, morbs.get().size() - 1)));
    }
    // endregion

}
