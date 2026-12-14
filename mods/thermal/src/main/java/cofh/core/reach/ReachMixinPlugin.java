package cofh.core.reach;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Mixin plugin of {@code cofh_reach.mixins.json}: the port's own reach mixins apply only when Reach Entity Attributes is
 * not installed. That mod {@code @Redirect}s the same distance fields and {@code @ModifyConstant}s the same constants
 * (which Mixin does not let two mods share), and CoFH then raises its attributes instead ({@link ReachHelper}).
 * <p>
 * Runs while Mixin bootstraps, so it may only touch Fabric Loader, never Minecraft classes.
 */
public class ReachMixinPlugin implements IMixinConfigPlugin {

    static final boolean REA_LOADED = FabricLoader.getInstance().isModLoaded(ReachHelper.REA_ID);

    @Override
    public void onLoad(String mixinPackage) {

    }

    @Override
    public String getRefMapperConfig() {

        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {

        return !REA_LOADED;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {

    }

    @Override
    public List<String> getMixins() {

        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }

}
