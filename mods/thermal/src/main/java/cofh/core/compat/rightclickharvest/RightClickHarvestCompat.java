package cofh.core.compat.rightclickharvest;

import cofh.lib.api.block.IHarvestable;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.lang.reflect.Field;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

/**
 * Right-click harvesting of CoFH crops ({@link IHarvestable}) next to Jamalam's <i>Right Click Harvest</i>
 * ({@code rightclickharvest}, the right-click harvest mod Tekxit 4 ships instead of Team CoFH's Right Click Get Crops).
 * <p>
 * Right Click Get Crops asked an {@code IHarvestable} block to harvest itself ({@code harvest(level, pos, state,
 * player, replant)}), so perennials go back to their post-harvest age and the two-block crops (corn, amaranth, flax)
 * replant as one plant. Right Click Harvest knows only vanilla {@code CropBlock}s: it sets the clicked block to
 * {@code getStateForAge(0)} and drops its loot, which resets perennials and splits tall crops. This handler runs in a
 * {@link UseBlockCallback} phase ordered before the default phase Right Click Harvest uses and, for a harvestable CoFH
 * crop, does what Right Click Get Crops did (with replanting, its default), so Right Click Harvest never sees the
 * block. Vanilla crops and other mods' crops are left to Right Click Harvest.
 * <p>
 * Right Click Harvest's own rules are kept, read from its config class at use time: {@code requireHoe} (a hoe from its
 * hoe tag in the main hand unless the block is tagged {@code rightclickharvest:hoe_never_required}), and
 * {@code hungerLevel} (no harvesting on an empty food bar; {@code 0.008 * modifier} exhaustion per harvest). As in
 * Right Click Harvest, a required hoe loses 1 durability. Its radius harvesting does not extend from a CoFH crop;
 * CoFH crops it would mishandle are in {@code rightclickharvest:radius_harvest_blacklist} so its radius harvesting
 * around a vanilla crop skips them.
 * <p>
 * Only registered when Right Click Harvest is loaded; nothing here references its classes directly.
 */
public final class RightClickHarvestCompat {

    public static final String ID_RIGHT_CLICK_HARVEST = "rightclickharvest";

    public static final ResourceLocation PHASE = new ResourceLocation(ID_COFH_CORE, "harvestable_before_rightclickharvest");

    public static final TagKey<Block> HOE_NEVER_REQUIRED = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation(ID_RIGHT_CLICK_HARVEST, "hoe_never_required"));

    private static final float EXHAUSTION_PER_HARVEST = 0.008F;

    private static boolean registered;

    private RightClickHarvestCompat() {

    }

    /**
     * Called once from {@code CoFHCore#commonSetup}.
     */
    public static void register() {

        if (registered || !FabricLoader.getInstance().isModLoaded(ID_RIGHT_CLICK_HARVEST)) {
            return;
        }
        registered = true;
        UseBlockCallback.EVENT.addPhaseOrdering(PHASE, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(PHASE, (player, level, hand, hit) -> onUseBlock(player, level, hand, hit, Settings.read()));
    }

    public static boolean isRegistered() {

        return registered;
    }

    /**
     * The harvest itself, with Right Click Harvest's settings passed in (GameTests call this without the mod).
     */
    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit, Settings settings) {

        if (player.isSpectator() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IHarvestable harvestable) || !harvestable.canHarvest(state)) {
            return InteractionResult.PASS;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (settings.hungerModifier() > 0.0F && !player.getAbilities().instabuild && player.getFoodData().getFoodLevel() <= 0) {
            return InteractionResult.PASS;
        }
        if (settings.requireHoe() && !state.is(HOE_NEVER_REQUIRED) && !held.is(settings.hoes())) {
            return InteractionResult.PASS;
        }
        if (!harvestable.harvest(level, pos, state, player, true)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (settings.requireHoe()) {
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            player.causeFoodExhaustion(EXHAUSTION_PER_HARVEST * settings.hungerModifier());
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Right Click Harvest's settings that apply to a harvest.
     *
     * @param requireHoe     {@code Config.requireHoe} (default {@code true}).
     * @param hungerModifier {@code Config.hungerLevel.modifier} (NONE 0, LOW 0.5, NORMAL 1, HIGH 2; default NORMAL).
     * @param hoes           {@code VersionUtils.HOES}, the item tag it accepts as hoes ({@code c:hoes} on 1.19.2).
     */
    public record Settings(boolean requireHoe, float hungerModifier, TagKey<Item> hoes) {

        public static final Settings DEFAULTS = new Settings(true, 1.0F, ConventionalItemTags.HOES);

        private static final String CONFIG = "io.github.jamalam360.rightclickharvest.config.Config";
        private static final String VERSION_UTILS = "io.github.jamalam360.rightclickharvest.VersionUtils";

        private static Field requireHoeField;
        private static Field hungerLevelField;
        private static Field hoesField;
        private static boolean lookedUp;

        /**
         * The live values from Right Click Harvest's config class; {@link #DEFAULTS} for anything that cannot be read.
         */
        @SuppressWarnings ("unchecked")
        public static Settings read() {

            lookUp();
            boolean requireHoe = DEFAULTS.requireHoe();
            float hungerModifier = DEFAULTS.hungerModifier();
            TagKey<Item> hoes = DEFAULTS.hoes();
            try {
                if (requireHoeField != null) {
                    requireHoe = requireHoeField.getBoolean(null);
                }
                if (hungerLevelField != null) {
                    Object level = hungerLevelField.get(null);
                    if (level != null) {
                        hungerModifier = level.getClass().getField("modifier").getFloat(level);
                    }
                }
                if (hoesField != null && hoesField.get(null) instanceof TagKey<?> tag) {
                    hoes = (TagKey<Item>) tag;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Keep the defaults.
            }
            return new Settings(requireHoe, hungerModifier, hoes);
        }

        private static synchronized void lookUp() {

            if (lookedUp) {
                return;
            }
            lookedUp = true;
            ClassLoader loader = RightClickHarvestCompat.class.getClassLoader();
            try {
                Class<?> config = Class.forName(CONFIG, false, loader);
                requireHoeField = config.getField("requireHoe");
                hungerLevelField = config.getField("hungerLevel");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Not installed, or a version with other names.
            }
            try {
                hoesField = Class.forName(VERSION_UTILS, false, loader).getField("HOES");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Fall back to c:hoes.
            }
        }

    }

}
