package cofh.lib.util.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.serialization.JsonOps;

/**
 * Reads item stacks from recipe JSON: "item", optional "count" and optional "nbt" (an SNBT string or a JSON object).
 */
public final class CraftingHelper {

    private CraftingHelper() {

    }

    public static ItemStack getItemStack(JsonObject json, boolean readNBT) {

        String itemName = GsonHelper.getAsString(json, "item");
        Item item = Registry.ITEM.getOptional(new ResourceLocation(itemName)).orElseThrow(() -> new JsonSyntaxException("Unknown item '" + itemName + "'"));
        ItemStack stack = new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
        if (readNBT && json.has("nbt")) {
            stack.setTag(getNBT(json.get("nbt")));
        }
        return stack;
    }

    public static CompoundTag getNBT(JsonElement element) {

        try {
            if (element.isJsonObject()) {
                Tag tag = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, element);
                if (tag instanceof CompoundTag compound) {
                    return compound;
                }
                throw new JsonSyntaxException("Invalid NBT entry: " + element);
            }
            return TagParser.parseTag(GsonHelper.convertToString(element, "nbt"));
        } catch (CommandSyntaxException e) {
            throw new JsonSyntaxException("Invalid NBT entry: " + e);
        }
    }

}
