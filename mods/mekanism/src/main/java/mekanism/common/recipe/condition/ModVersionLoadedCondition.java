package mekanism.common.recipe.condition;

import com.google.gson.JsonObject;
import mekanism.common.Mekanism;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import ports.mekanism.fabric.common.crafting.conditions.ICondition;
import ports.mekanism.fabric.common.crafting.conditions.IConditionSerializer;
import org.apache.maven.artifact.versioning.ComparableVersion;

public class ModVersionLoadedCondition implements ICondition {

    private static final ResourceLocation NAME = Mekanism.rl("mod_version_loaded");
    private final String minVersion;
    private final String modid;

    public ModVersionLoadedCondition(String modid, String version) {
        this.modid = modid;
        this.minVersion = version;
    }

    @Override
    public ResourceLocation getID() {
        return NAME;
    }

    @Override
    public boolean test(IContext context) {
        //They match or we are ahead of the min version
        return FabricLoader.getInstance().getModContainer(modid).filter(modContainer -> new ComparableVersion(minVersion).compareTo(
              new ComparableVersion(modContainer.getMetadata().getVersion().getFriendlyString())) <= 0).isPresent();
    }

    @Override
    public String toString() {
        return "mod_version_loaded(\"" + modid + "\", \"" + minVersion + "\")";
    }

    public static class Serializer implements IConditionSerializer<ModVersionLoadedCondition> {

        public static final Serializer INSTANCE = new Serializer();

        private Serializer() {
        }

        @Override
        public void write(JsonObject json, ModVersionLoadedCondition value) {
            json.addProperty("modid", value.modid);
            json.addProperty("minVersion", value.minVersion);
        }

        @Override
        public ModVersionLoadedCondition read(JsonObject json) {
            return new ModVersionLoadedCondition(GsonHelper.getAsString(json, "modid"), GsonHelper.getAsString(json, "minVersion"));
        }

        @Override
        public ResourceLocation getID() {
            return ModVersionLoadedCondition.NAME;
        }
    }
}