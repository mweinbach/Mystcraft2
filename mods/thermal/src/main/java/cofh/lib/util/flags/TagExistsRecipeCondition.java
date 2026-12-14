package cofh.lib.util.flags;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

/**
 * The "cofh_core:tag_exists" resource condition: true when the item tag has at least one entry. Delegates to Fabric's
 * "fabric:item_tags_populated", which sees the tags loaded in the same reload.
 */
public final class TagExistsRecipeCondition {

    public static final ResourceLocation NAME = new ResourceLocation(ID_COFH_CORE, "tag_exists");
    private static final ResourceLocation ITEM_TAGS_POPULATED = new ResourceLocation("fabric", "item_tags_populated");

    private TagExistsRecipeCondition() {

    }

    public static void register() {

        ResourceConditions.register(NAME, json -> {
            JsonObject query = new JsonObject();
            JsonArray values = new JsonArray();
            values.add(GsonHelper.getAsString(json, "tag"));
            query.add("values", values);
            return ResourceConditions.get(ITEM_TAGS_POPULATED).test(query);
        });
    }

}
