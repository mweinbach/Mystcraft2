package cofh.lib.util.flags;

import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.util.GsonHelper;

/**
 * The "&lt;modid&gt;:flag" resource condition: true when the named config flag is set.
 * With thanks to Vazkii. :)
 */
public final class FlagRecipeCondition {

    private FlagRecipeCondition() {

    }

    public static void register(FlagManager manager) {

        ResourceConditions.register(manager.id, json -> manager.getFlag(GsonHelper.getAsString(json, "flag")).get());
    }

}
