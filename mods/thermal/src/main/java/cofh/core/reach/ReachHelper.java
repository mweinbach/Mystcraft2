package cofh.core.reach;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToDoubleFunction;

/**
 * Port: Forge's {@code REACH_DISTANCE} (block reach) and {@code ATTACK_RANGE} (entity reach) attributes, which
 * Ensorcellation's Reach and Redstone Arsenal's Flux Trident raise.
 * <p>
 * Fabric has no reach attribute of its own. Two cases:
 * <ul>
 *     <li><b>Reach Entity Attributes</b> ({@value #REA_ID}, nested in Create Fabric and other mods, so present in Tekxit 4)
 *     adds {@code reach-entity-attributes:reach} and {@code :attack_range} and rewrites vanilla's reach checks with
 *     {@code @Redirect}/{@code @ModifyConstant}. CoFH then raises those attributes with modifiers, exactly as
 *     upstream raised Forge's ({@link #setBlockReachModifier}, {@link #attackRangeAttribute}), and the port's own reach
 *     mixins ({@code cofh_reach.mixins.json}) are not applied ({@link ReachMixinPlugin}). Pehkui, when installed,
 *     scales the attribute values.</li>
 *     <li>Otherwise the port's own mixins add the bonuses from the providers registered here
 *     ({@link #registerBlockReach}, {@link #registerEntityReach}) to the client pick ranges and the server distance
 *     checks. They are MixinExtras injectors ({@code @ModifyExpressionValue}, {@code @ModifyReturnValue},
 *     {@code @ModifyVariable}), which chain with Pehkui's own reach injectors, so both apply.</li>
 * </ul>
 */
public final class ReachHelper {

    public static final String REA_ID = "reach-entity-attributes";
    public static final ResourceLocation REA_REACH = new ResourceLocation(REA_ID, "reach");
    public static final ResourceLocation REA_ATTACK_RANGE = new ResourceLocation(REA_ID, "attack_range");

    /** Vanilla's survival entity reach (GameRenderer#pick); the server allows 6 blocks from the eyes. */
    public static final double BASE_ENTITY_REACH = 3.0D;

    private static final List<ToDoubleFunction<Player>> BLOCK_REACH = new CopyOnWriteArrayList<>();
    private static final List<ToDoubleFunction<Player>> ENTITY_REACH = new CopyOnWriteArrayList<>();

    private ReachHelper() {

    }

    /**
     * Whether reach is carried by Reach Entity Attributes' attributes (the port's own reach mixins are then off).
     */
    public static boolean usesAttributes() {

        return ReachMixinPlugin.REA_LOADED;
    }

    @Nullable
    public static Attribute blockReachAttribute() {

        return usesAttributes() ? Registry.ATTRIBUTE.get(REA_REACH) : null;
    }

    @Nullable
    public static Attribute attackRangeAttribute() {

        return usesAttributes() ? Registry.ATTRIBUTE.get(REA_ATTACK_RANGE) : null;
    }

    // region PROVIDERS (own mixins)

    /**
     * Adds a block reach bonus (blocks) read by the port's own reach mixins, when Reach Entity Attributes is absent.
     */
    public static void registerBlockReach(ToDoubleFunction<Player> provider) {

        BLOCK_REACH.add(provider);
    }

    /**
     * Adds an entity (attack) reach bonus (blocks) read by the port's own reach mixins, when Reach Entity Attributes is
     * absent.
     */
    public static void registerEntityReach(ToDoubleFunction<Player> provider) {

        ENTITY_REACH.add(provider);
    }

    public static double getBlockReachBonus(@Nullable Player player) {

        return sum(BLOCK_REACH, player);
    }

    public static double getEntityReachBonus(@Nullable Player player) {

        return sum(ENTITY_REACH, player);
    }

    private static double sum(List<ToDoubleFunction<Player>> providers, @Nullable Player player) {

        if (player == null) {
            return 0.0D;
        }
        double bonus = 0.0D;
        for (ToDoubleFunction<Player> provider : providers) {
            bonus += provider.applyAsDouble(player);
        }
        return bonus;
    }

    /**
     * A squared distance limit lengthened by {@code bonus} blocks.
     */
    public static double extendSqr(double distanceSqr, double bonus) {

        if (bonus == 0.0D) {
            return distanceSqr;
        }
        double distance = Math.max(0.0D, Math.sqrt(distanceSqr) + bonus);
        return distance * distance;
    }

    public static double extendBlockReachSqr(@Nullable Player player, double distanceSqr) {

        return extendSqr(distanceSqr, getBlockReachBonus(player));
    }

    public static double extendEntityReachSqr(@Nullable Player player, double distanceSqr) {

        return extendSqr(distanceSqr, getEntityReachBonus(player));
    }
    // endregion

    // region ATTRIBUTES (Reach Entity Attributes)

    /**
     * Sets (or removes, for 0) a transient addition to the Reach Entity Attributes block reach attribute, as upstream did
     * with Forge's REACH_DISTANCE. Does nothing when that mod is absent.
     */
    public static void setBlockReachModifier(LivingEntity entity, UUID id, String name, double amount) {

        Attribute attribute = blockReachAttribute();
        AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (amount != 0.0D) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
    // endregion

}
