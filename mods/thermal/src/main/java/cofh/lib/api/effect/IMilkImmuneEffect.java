package cofh.lib.api.effect;

/**
 * A mob effect that milk does not remove.
 * <p>
 * Port: Forge mob effects listed the items that cure them ({@code IForgeMobEffect#getCurativeItems}, milk by default)
 * and {@code MilkBucketItem} only removed effects curable by milk. Vanilla milk removes every effect, so
 * {@code MilkBucketItemMixin} keeps effects implementing this interface (upstream: an empty curative item list).
 */
public interface IMilkImmuneEffect {

}
