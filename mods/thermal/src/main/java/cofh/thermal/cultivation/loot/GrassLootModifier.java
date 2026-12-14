package cofh.thermal.cultivation.loot;

import cofh.thermal.cultivation.config.ThermalCropConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

/**
 * Port: upstream's "thermal:seeds_from_grass" Forge global loot modifier, as a loot function of the same id. Fabric adds
 * it to the grass, tall grass, fern and large fern block tables (the blocks upstream's modifier JSON matched), where it
 * re-rolls dropped wheat seeds into Thermal seeds (wheat 160, each Thermal seed 20).
 */
public class GrassLootModifier extends LootItemConditionalFunction {

    public static final List<String> DEFAULT_SEEDS = List.of(
            "thermal:amaranth_seeds", "thermal:barley_seeds", "thermal:bell_pepper_seeds", "thermal:corn_seeds",
            "thermal:eggplant_seeds", "thermal:flax_seeds", "thermal:green_bean_seeds", "thermal:onion_seeds",
            "thermal:peanut_seeds", "thermal:radish_seeds", "thermal:rice_seeds", "thermal:sadiroot_seeds",
            "thermal:spinach_seeds", "thermal:strawberry_seeds", "thermal:tomato_seeds");

    private static final Set<ResourceLocation> GRASS_TABLES = Set.of(
            new ResourceLocation("blocks/grass"), new ResourceLocation("blocks/tall_grass"),
            new ResourceLocation("blocks/fern"), new ResourceLocation("blocks/large_fern"));

    private static LootItemFunctionType TYPE;

    public static void setup() {

        if (TYPE != null) {
            return;
        }
        TYPE = Registry.register(Registry.LOOT_FUNCTION_TYPE, new ResourceLocation(ID_THERMAL, "seeds_from_grass"), new LootItemFunctionType(new Serializer()));
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            if (source.isBuiltin() && GRASS_TABLES.contains(id)) {
                tableBuilder.apply(simpleBuilder(conditions -> new GrassLootModifier(conditions, DEFAULT_SEEDS)));
            }
        });
    }

    private final List<String> seeds;
    private final List<WeightedEntry.Wrapper<Item>> seedDrops = new ArrayList<>();

    public GrassLootModifier(LootItemCondition[] conditionsIn, List<String> seeds) {

        super(conditionsIn);
        this.seeds = List.copyOf(seeds);

        seedDrops.add(WeightedEntry.wrap(Items.WHEAT_SEEDS, 160));
        for (String seed : this.seeds) {
            Registry.ITEM.getOptional(new ResourceLocation(seed)).ifPresent(item -> seedDrops.add(WeightedEntry.wrap(item, 20)));
        }
    }

    @Override
    public LootItemFunctionType getType() {

        return TYPE;
    }

    /**
     * if minecraft:wheat_seeds drop from grass, re-roll what kind of seeds they really are.
     */
    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {

        if (!ThermalCropConfig.dropSeedsFromGrass.get() || !stack.is(Items.WHEAT_SEEDS)) {
            return stack;
        }
        return WeightedRandom.getRandomItem(context.getRandom(), seedDrops)
                .map(e -> new ItemStack(e.getData(), stack.getCount()))
                .orElse(stack);
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<GrassLootModifier> {

        @Override
        public void serialize(JsonObject json, GrassLootModifier function, JsonSerializationContext context) {

            super.serialize(json, function, context);
            JsonArray array = new JsonArray();
            function.seeds.forEach(array::add);
            json.add("seeds", array);
        }

        @Override
        public GrassLootModifier deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {

            List<String> seeds = new ArrayList<>();
            if (json.has("seeds")) {
                for (var element : GsonHelper.getAsJsonArray(json, "seeds")) {
                    seeds.add(element.getAsString());
                }
            } else {
                seeds.addAll(DEFAULT_SEEDS);
            }
            return new GrassLootModifier(conditions, seeds);
        }

    }

}
