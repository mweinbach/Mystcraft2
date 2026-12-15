package cofh.thermalfoundation.util;

import cofh.core.config.IBaseConfig;
import cofh.lib.api.IPersistentDataHolder;
import cofh.lib.config.ConfigBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Thermal Foundation 1.12's {@code LexiconManager}, on item tags: the Forge Lexicon and the Lexical Transmuter treat the
 * items of one {@code forge:<kind>/<material>} tag as equivalent, where the kind is one of 1.12's ore dictionary
 * prefixes (block, ore, dust, ingot, nugget, gem, plate: {@code storage_blocks}, {@code ores}, {@code dusts},
 * {@code ingots}, {@code nuggets}, {@code gems}, {@code plates}). An item's "ore name" is the first such tag it is in
 * (by id). 1.12's whitelist/blacklist files of ore names become the {@code [Lexicon]} options {@code Kinds} and
 * {@code Blacklist} (tag ids). Players' preferred items are kept in their persistent data as in 1.12 (and survive
 * respawning).
 */
public final class LexiconManager {

    public static final String LEXICON_TIMER = "thermalfoundation.lexicon_timer";
    public static final String LEXICON_DATA = "thermalfoundation.lexicon_data";

    public static List<String> kinds = new ArrayList<>(List.of("storage_blocks", "ores", "dusts", "ingots", "nuggets", "gems", "plates"));
    public static List<String> blacklist = new ArrayList<>();

    private LexiconManager() {

    }

    public static boolean validTag(TagKey<Item> tag) {

        ResourceLocation id = tag.location();
        if (!"forge".equals(id.getNamespace())) {
            return false;
        }
        int slash = id.getPath().indexOf('/');
        if (slash <= 0 || id.getPath().indexOf('/', slash + 1) >= 0) {
            return false;
        }
        return kinds.contains(id.getPath().substring(0, slash)) && !blacklist.contains(id.toString());
    }

    /** Every valid tag with at least one item, sorted by id (1.12 {@code getSortedOreNames}). */
    public static List<TagKey<Item>> getSortedOreNames() {

        List<TagKey<Item>> names = new ArrayList<>();
        Registry.ITEM.getTags().forEach(pair -> {
            if (validTag(pair.getFirst()) && pair.getSecond().size() > 0) {
                names.add(pair.getFirst());
            }
        });
        names.sort(Comparator.comparing(t -> t.location().toString()));
        return names;
    }

    /** The valid tags of an item, sorted by id (1.12 {@code getAllOreNames}). */
    public static List<TagKey<Item>> getAllOreNames(ItemStack stack) {

        List<TagKey<Item>> names = new ArrayList<>();
        if (stack.isEmpty()) {
            return names;
        }
        stack.getItem().builtInRegistryHolder().tags().filter(LexiconManager::validTag).forEach(names::add);
        names.sort(Comparator.comparing(t -> t.location().toString()));
        return names;
    }

    /** 1.12 {@code OreDictionaryArbiter.getOreName}: the item's first valid tag, or null. */
    @Nullable
    public static TagKey<Item> getOreName(ItemStack stack) {

        List<TagKey<Item>> names = getAllOreNames(stack);
        return names.isEmpty() ? null : names.get(0);
    }

    /** The items of a tag, in tag order (1.12 {@code getOres}). */
    public static List<ItemStack> getOres(TagKey<Item> tag) {

        List<ItemStack> ores = new ArrayList<>();
        for (Holder<Item> holder : Registry.ITEM.getTagOrEmpty(tag)) {
            ores.add(new ItemStack(holder.value()));
        }
        return ores;
    }

    public static boolean validOre(ItemStack stack) {

        return getOreName(stack) != null;
    }

    public static boolean isOreNameEqual(ItemStack stack, TagKey<Item> tag) {

        return !stack.isEmpty() && stack.is(tag);
    }

    @Nullable
    public static TagKey<Item> tag(String id) {

        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? null : TagKey.create(Registry.ITEM_REGISTRY, location);
    }

    // region PLAYER INTERACTION
    private static CompoundTag data(Player player) {

        return IPersistentDataHolder.of(player);
    }

    /** The player's preferred form of the stack (or the tag's first item), with the stack's count. */
    public static ItemStack getPreferredStack(Player player, ItemStack stack) {

        TagKey<Item> oreName = getOreName(stack);
        if (oreName == null) {
            return stack;
        }
        CompoundTag tag = data(player);
        if (tag.contains(LEXICON_DATA)) {
            CompoundTag lexicon = tag.getCompound(LEXICON_DATA);
            String key = oreName.location().toString();
            if (lexicon.contains(key)) {
                ItemStack retStack = ItemStack.of(lexicon.getCompound(key));
                if (isOreNameEqual(retStack, oreName)) {
                    retStack.setCount(stack.getCount());
                    return retStack;
                }
            }
        }
        List<ItemStack> ores = getOres(oreName);
        if (ores.isEmpty()) {
            return stack;
        }
        ItemStack defaultStack = ores.get(0).copy();
        defaultStack.setCount(stack.getCount());
        return defaultStack;
    }

    public static ItemStack getPreferredStack(Player player, TagKey<Item> oreName) {

        CompoundTag lexicon = data(player).getCompound(LEXICON_DATA);
        String key = oreName.location().toString();
        if (lexicon.contains(key)) {
            ItemStack retStack = ItemStack.of(lexicon.getCompound(key));
            if (isOreNameEqual(retStack, oreName)) {
                retStack.setCount(1);
                return retStack;
            }
        }
        List<ItemStack> ores = getOres(oreName);
        return ores.isEmpty() ? ItemStack.EMPTY : ores.get(0).copy();
    }

    public static void setPreferredStack(Player player, ItemStack stack) {

        TagKey<Item> oreName = getOreName(stack);
        if (oreName == null) {
            return;
        }
        CompoundTag tag = data(player);
        CompoundTag lexicon = tag.getCompound(LEXICON_DATA);
        ItemStack copy = stack.copy();
        copy.setCount(1);
        lexicon.put(oreName.location().toString(), copy.save(new CompoundTag()));
        tag.put(LEXICON_DATA, lexicon);
    }

    public static void clearPreferredStack(Player player, ItemStack stack) {

        TagKey<Item> oreName = getOreName(stack);
        if (oreName == null) {
            return;
        }
        CompoundTag tag = data(player);
        CompoundTag lexicon = tag.getCompound(LEXICON_DATA);
        lexicon.remove(oreName.location().toString());
        tag.put(LEXICON_DATA, lexicon);
    }

    public static boolean hasPreferredStack(Player player, TagKey<Item> oreName) {

        return data(player).getCompound(LEXICON_DATA).contains(oreName.location().toString());
    }

    /** 1.12 {@code handlePlayerCloneEvent}: preferences survive death. */
    public static void copyData(Player oldPlayer, Player newPlayer) {

        CompoundTag oldTag = data(oldPlayer);
        if (oldTag.contains(LEXICON_DATA)) {
            data(newPlayer).put(LEXICON_DATA, oldTag.getCompound(LEXICON_DATA).copy());
        }
    }
    // endregion

    /** 1.12 {@code [Lexicon]} options. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<List<String>> kindsValue;
        private Supplier<List<String>> blacklistValue;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Lexicon");
            kindsValue = builder.comment("Item tag kinds (forge:<kind>/<material>) whose items the Forge Lexicon and Lexical Transmuter treat as equivalent. 1.12 used the ore dictionary prefixes block, ore, dust, ingot, nugget, gem and plate.")
                    .define("Kinds", new ArrayList<>(kinds));
            blacklistValue = builder.comment("Item tags (for example \"forge:ingots/iron\") the Forge Lexicon and Lexical Transmuter will not convert.")
                    .define("Blacklist", new ArrayList<>(blacklist));
            builder.pop();
        }

        @Override
        public void refresh() {

            kinds = new ArrayList<>(kindsValue.get());
            blacklist = new ArrayList<>(blacklistValue.get());
        }
    };

}
