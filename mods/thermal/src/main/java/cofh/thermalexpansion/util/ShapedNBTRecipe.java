package cofh.thermalexpansion.util;

import cofh.lib.util.crafting.CraftingHelper;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code thermalexpansion:crafting_shaped_nbt}: a vanilla shaped recipe whose result may carry an {@code "nbt"} tag
 * (Forge read it, vanilla Fabric does not) and which may copy the tag of one ingredient onto the result
 * ({@code "copy_nbt": "<key>"}, as 1.7.10's {@code RecipeUpgrade} kept a Machinist's Workbench's contents when it
 * was upgraded). Used by the Thermal Expansion 1.7.10 recipes; EMI shows it as a normal shaped recipe.
 * <p>
 * Optional limits on the copied ingredient (1.7.10's {@code RecipeUpgrade(7, ...)} moved a Basic Strongbox's contents
 * into a new Machinist's Workbench): {@code "copy_max_level"} (its {@code Level} at most this, never Creative),
 * {@code "copy_max_items"} (at most this many stacks in its block entity's {@code Items} list, so nothing is lost) and
 * {@code "copy_strip"} (top-level tags not copied, e.g. the Strongbox's level and Holding enchantments).
 */
public class ShapedNBTRecipe extends ShapedRecipe {

    @Nullable
    protected final Ingredient copyFrom;
    protected final int copyMaxLevel;
    protected final int copyMaxItems;
    protected final List<String> copyStrip;

    public ShapedNBTRecipe(ShapedRecipe base, ItemStack result, @Nullable Ingredient copyFrom) {

        this(base, result, copyFrom, -1, -1, List.of());
    }

    public ShapedNBTRecipe(ShapedRecipe base, ItemStack result, @Nullable Ingredient copyFrom, int copyMaxLevel, int copyMaxItems, List<String> copyStrip) {

        super(base.getId(), base.getGroup(), base.getWidth(), base.getHeight(), base.getIngredients(), result);
        this.copyFrom = copyFrom;
        this.copyMaxLevel = copyMaxLevel;
        this.copyMaxItems = copyMaxItems;
        this.copyStrip = copyStrip;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {

        if (!super.matches(container, level)) {
            return false;
        }
        if (copyFrom == null || copyMaxLevel < 0 && copyMaxItems < 0) {
            return true;
        }
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && copyFrom.test(stack)) {
                CompoundTag tag = stack.getTag();
                if (tag == null) {
                    return true;
                }
                if (copyMaxLevel >= 0 && (tag.getBoolean("Creative") || tag.getInt("Level") > copyMaxLevel)) {
                    return false;
                }
                if (copyMaxItems >= 0) {
                    ListTag items = tag.getCompound("BlockEntityTag").getList("Items", Tag.TAG_COMPOUND);
                    return items.size() <= copyMaxItems;
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer container) {

        ItemStack result = super.assemble(container);
        if (copyFrom != null) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty() && copyFrom.test(stack) && stack.getTag() != null) {
                    CompoundTag tag = stack.getTag().copy();
                    copyStrip.forEach(tag::remove);
                    if (result.getTag() != null) {
                        tag.merge(result.getTag());
                    }
                    result.setTag(tag);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {

        return Serializer.INSTANCE;
    }

    public static class Serializer implements RecipeSerializer<ShapedNBTRecipe> {

        public static final Serializer INSTANCE = new Serializer();

        @Override
        public ShapedNBTRecipe fromJson(ResourceLocation id, JsonObject json) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true);
            Ingredient copy = null;
            if (json.has("copy_nbt")) {
                String key = GsonHelper.getAsString(json, "copy_nbt");
                copy = Ingredient.fromJson(GsonHelper.getAsJsonObject(GsonHelper.getAsJsonObject(json, "key"), key));
            }
            List<String> strip = new ArrayList<>();
            if (json.has("copy_strip")) {
                GsonHelper.getAsJsonArray(json, "copy_strip").forEach(e -> strip.add(e.getAsString()));
            }
            return new ShapedNBTRecipe(base, result, copy, GsonHelper.getAsInt(json, "copy_max_level", -1), GsonHelper.getAsInt(json, "copy_max_items", -1), strip);
        }

        @Override
        public ShapedNBTRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {

            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer);
            Ingredient copy = buffer.readBoolean() ? Ingredient.fromNetwork(buffer) : null;
            int maxLevel = buffer.readVarInt() - 1;
            int maxItems = buffer.readVarInt() - 1;
            List<String> strip = buffer.readList(FriendlyByteBuf::readUtf);
            return new ShapedNBTRecipe(base, base.getResultItem(), copy, maxLevel, maxItems, strip);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ShapedNBTRecipe recipe) {

            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
            buffer.writeBoolean(recipe.copyFrom != null);
            if (recipe.copyFrom != null) {
                recipe.copyFrom.toNetwork(buffer);
            }
            buffer.writeVarInt(recipe.copyMaxLevel + 1);
            buffer.writeVarInt(recipe.copyMaxItems + 1);
            buffer.writeCollection(recipe.copyStrip, FriendlyByteBuf::writeUtf);
        }

    }

}
