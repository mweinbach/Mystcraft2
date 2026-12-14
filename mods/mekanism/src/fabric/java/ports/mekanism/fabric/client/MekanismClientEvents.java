/*
 * Mekanism 1.19.2 port - Fabric client hooks.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.FogType;
import org.jetbrains.annotations.Nullable;
import ports.mekanism.fabric.client.model.ModelEvent;

/**
 * Client hooks Mekanism needs where Fabric API has no callback. Each is fired by one of the port's client mixins, at the
 * point upstream's Forge event fired. The names are Mekanism's own, so they cannot clash with Forge or Porting Lib.
 */
public final class MekanismClientEvents {

    /**
     * In-game mouse wheel, before the hotbar scrolls. Returning {@code true} consumes the scroll.
     */
    public static final Event<MouseScroll> MOUSE_SCROLL = EventFactory.createArrayBacked(MouseScroll.class, listeners -> delta -> {
        for (MouseScroll listener : listeners) {
            if (listener.onScroll(delta)) {
                return true;
            }
        }
        return false;
    });

    /**
     * After vanilla computed the fog color, before it is applied.
     */
    public static final Event<FogColor> FOG_COLOR = EventFactory.createArrayBacked(FogColor.class, listeners -> context -> {
        for (FogColor listener : listeners) {
            listener.onFogColor(context);
        }
    });

    /**
     * After vanilla set up fog distances. A listener's distances apply if it calls {@link FogContext#setCanceled}.
     */
    public static final Event<RenderFog> RENDER_FOG = EventFactory.createArrayBacked(RenderFog.class, listeners -> context -> {
        for (RenderFog listener : listeners) {
            listener.onRenderFog(context);
        }
    });

    /**
     * After the client replaced its recipes with the ones the server sent.
     */
    public static final Event<RecipesUpdated> RECIPES_UPDATED = EventFactory.createArrayBacked(RecipesUpdated.class, listeners -> recipes -> {
        for (RecipesUpdated listener : listeners) {
            listener.onRecipesUpdated(recipes);
        }
    });

    /**
     * Before and after a living entity renders.
     */
    public static final Event<RenderLiving> RENDER_LIVING_PRE = createRenderLiving();
    public static final Event<RenderLiving> RENDER_LIVING_POST = createRenderLiving();

    /**
     * Before a first person arm renders. Returning {@code true} skips vanilla's arm.
     */
    public static final Event<RenderArm> RENDER_ARM = EventFactory.createArrayBacked(RenderArm.class,
          listeners -> (poseStack, buffers, packedLight, player, arm) -> {
              for (RenderArm listener : listeners) {
                  if (listener.onRenderArm(poseStack, buffers, packedLight, player, arm)) {
                      return true;
                  }
              }
              return false;
          });

    /**
     * Before the sound engine plays a sound. A listener returns the sound to play: the one it was given, another one,
     * or {@code null} for nothing.
     */
    public static final Event<PlaySound> PLAY_SOUND = EventFactory.createArrayBacked(PlaySound.class, listeners -> (original, sound) -> {
        SoundInstance result = sound;
        for (PlaySound listener : listeners) {
            if (result == null) {
                return null;
            }
            result = listener.onPlaySound(original, result);
        }
        return result;
    });

    /**
     * Once the sound engine has loaded its library.
     */
    public static final Event<SoundEngineLoaded> SOUND_ENGINE_LOADED = EventFactory.createArrayBacked(SoundEngineLoaded.class, listeners -> engine -> {
        for (SoundEngineLoaded listener : listeners) {
            listener.onLoaded(engine);
        }
    });

    /**
     * At the start of {@code Minecraft.setScreen}, while the current screen is still set.
     */
    public static final Event<ScreenOpening> SCREEN_OPENING = EventFactory.createArrayBacked(ScreenOpening.class, listeners -> (current, next) -> {
        for (ScreenOpening listener : listeners) {
            listener.onOpening(current, next);
        }
    });

    /**
     * Before the HUD crosshair draws. Returning {@code true} hides it.
     */
    public static final Event<HideCrosshair> HIDE_CROSSHAIR = EventFactory.createArrayBacked(HideCrosshair.class, listeners -> () -> {
        for (HideCrosshair listener : listeners) {
            if (listener.shouldHide()) {
                return true;
            }
        }
        return false;
    });

    /**
     * After a texture atlas finished stitching, so its sprites can be looked up.
     */
    public static final Event<AtlasStitched> ATLAS_STITCHED = EventFactory.createArrayBacked(AtlasStitched.class, listeners -> atlas -> {
        for (AtlasStitched listener : listeners) {
            listener.onStitched(atlas);
        }
    });

    /**
     * Right after particles render in the level, where upstream drew its bolts.
     */
    public static final Event<AfterParticles> AFTER_PARTICLES = EventFactory.createArrayBacked(AfterParticles.class,
          listeners -> (poseStack, camera, renderTick, partialTick) -> {
              for (AfterParticles listener : listeners) {
                  listener.afterParticles(poseStack, camera, renderTick, partialTick);
              }
          });

    /**
     * After a frame rendered (the level, the GUI and the toasts), with that frame's partial tick. Upstream used the end
     * phase of Forge's render tick event.
     */
    public static final Event<RenderTickEnd> RENDER_TICK_END = EventFactory.createArrayBacked(RenderTickEnd.class, listeners -> partialTick -> {
        for (RenderTickEnd listener : listeners) {
            listener.onRenderTickEnd(partialTick);
        }
    });

    /**
     * While the model bakery loads models, to request models that no block state or item references.
     */
    public static final Event<RegisterAdditionalModels> REGISTER_ADDITIONAL_MODELS = EventFactory.createArrayBacked(RegisterAdditionalModels.class,
          listeners -> event -> {
              for (RegisterAdditionalModels listener : listeners) {
                  listener.registerModels(event);
              }
          });

    /**
     * After all models are baked and before the block and item model shapers cache them. The model map may be modified.
     */
    public static final Event<ModelsBaked> MODELS_BAKED = EventFactory.createArrayBacked(ModelsBaked.class, listeners -> event -> {
        for (ModelsBaked listener : listeners) {
            listener.onModelsBaked(event);
        }
    });

    private MekanismClientEvents() {
    }

    private static Event<RenderLiving> createRenderLiving() {
        return EventFactory.createArrayBacked(RenderLiving.class, listeners -> (entity, renderer) -> {
            for (RenderLiving listener : listeners) {
                listener.onRenderLiving(entity, renderer);
            }
        });
    }

    @FunctionalInterface
    public interface MouseScroll {

        boolean onScroll(double delta);
    }

    @FunctionalInterface
    public interface FogColor {

        void onFogColor(FogColorContext context);
    }

    @FunctionalInterface
    public interface RenderFog {

        void onRenderFog(FogContext context);
    }

    @FunctionalInterface
    public interface RecipesUpdated {

        void onRecipesUpdated(RecipeManager recipes);
    }

    @FunctionalInterface
    public interface RenderLiving {

        void onRenderLiving(LivingEntity entity, LivingEntityRenderer<?, ?> renderer);
    }

    @FunctionalInterface
    public interface RenderArm {

        boolean onRenderArm(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, HumanoidArm arm);
    }

    @FunctionalInterface
    public interface PlaySound {

        @Nullable
        SoundInstance onPlaySound(SoundInstance original, SoundInstance sound);
    }

    @FunctionalInterface
    public interface SoundEngineLoaded {

        void onLoaded(SoundEngine engine);
    }

    @FunctionalInterface
    public interface ScreenOpening {

        void onOpening(@Nullable Screen current, @Nullable Screen next);
    }

    @FunctionalInterface
    public interface HideCrosshair {

        boolean shouldHide();
    }

    @FunctionalInterface
    public interface AtlasStitched {

        void onStitched(TextureAtlas atlas);
    }

    @FunctionalInterface
    public interface RenderTickEnd {

        void onRenderTickEnd(float partialTick);
    }

    @FunctionalInterface
    public interface RegisterAdditionalModels {

        void registerModels(ModelEvent.RegisterAdditional event);
    }

    @FunctionalInterface
    public interface ModelsBaked {

        void onModelsBaked(ModelEvent.BakingCompleted event);
    }

    @FunctionalInterface
    public interface AfterParticles {

        void afterParticles(PoseStack poseStack, Camera camera, int renderTick, float partialTick);
    }

    /**
     * The fog color vanilla computed, which listeners may change.
     */
    public static final class FogColorContext {

        private final Camera camera;
        private float red;
        private float green;
        private float blue;

        public FogColorContext(Camera camera, float red, float green, float blue) {
            this.camera = camera;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public Camera getCamera() {
            return camera;
        }

        public float getRed() {
            return red;
        }

        public void setRed(float red) {
            this.red = red;
        }

        public float getGreen() {
            return green;
        }

        public void setGreen(float green) {
            this.green = green;
        }

        public float getBlue() {
            return blue;
        }

        public void setBlue(float blue) {
            this.blue = blue;
        }
    }

    /**
     * The fog distances vanilla set up. Changes apply only once a listener calls {@link #setCanceled}, as with Forge.
     */
    public static final class FogContext {

        private final FogRenderer.FogMode mode;
        private final FogType type;
        private final Camera camera;
        private float nearPlaneDistance;
        private float farPlaneDistance;
        private FogShape fogShape;
        private boolean canceled;

        public FogContext(FogRenderer.FogMode mode, FogType type, Camera camera, float nearPlaneDistance, float farPlaneDistance, FogShape fogShape) {
            this.mode = mode;
            this.type = type;
            this.camera = camera;
            this.nearPlaneDistance = nearPlaneDistance;
            this.farPlaneDistance = farPlaneDistance;
            this.fogShape = fogShape;
        }

        public FogRenderer.FogMode getMode() {
            return mode;
        }

        public FogType getType() {
            return type;
        }

        public Camera getCamera() {
            return camera;
        }

        public float getNearPlaneDistance() {
            return nearPlaneDistance;
        }

        public void setNearPlaneDistance(float distance) {
            nearPlaneDistance = distance;
        }

        public float getFarPlaneDistance() {
            return farPlaneDistance;
        }

        public void setFarPlaneDistance(float distance) {
            farPlaneDistance = distance;
        }

        public void scaleFarPlaneDistance(float factor) {
            farPlaneDistance *= factor;
        }

        public FogShape getFogShape() {
            return fogShape;
        }

        public void setFogShape(FogShape shape) {
            fogShape = shape;
        }

        public boolean isCanceled() {
            return canceled;
        }

        public void setCanceled(boolean canceled) {
            this.canceled = canceled;
        }
    }
}
