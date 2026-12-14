package cofh.core.init;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.function.Consumer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;

import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;

@Environment (EnvType.CLIENT)
public class CoreShaders {

    public static ShaderInstance PARTICLE_OVER;
    public static ShaderInstance PARTICLE_ADDITIVE_MULTIPLY;
    public static ShaderInstance PARTICLE_ADDITIVE_SCREEN;
    public static ShaderInstance ENTITY_PIXELATE;

    public static void register() {

        CoreShaderRegistrationCallback.EVENT.register(CoreShaders::registerShaders);
    }

    private static void registerShaders(final CoreShaderRegistrationCallback.RegistrationContext event) throws IOException {

        registerShader(event, "particle_over", DefaultVertexFormat.PARTICLE, s -> PARTICLE_OVER = s);
        registerShader(event, "particle_add", DefaultVertexFormat.PARTICLE, s -> PARTICLE_ADDITIVE_MULTIPLY = s);
        registerShader(event, "particle_screen", DefaultVertexFormat.PARTICLE, s -> PARTICLE_ADDITIVE_SCREEN = s);
        registerShader(event, "pixelation", DefaultVertexFormat.NEW_ENTITY, s -> ENTITY_PIXELATE = s);
    }

    private static void registerShader(CoreShaderRegistrationCallback.RegistrationContext event, String id, VertexFormat format, Consumer<ShaderInstance> callback) throws IOException {

        event.register(new ResourceLocation(ID_COFH_CORE, id), format, callback);
    }

}
