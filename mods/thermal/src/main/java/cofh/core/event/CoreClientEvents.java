package cofh.core.event;

import cofh.core.client.particle.CoFHParticle;
import cofh.core.config.CoreClientConfig;
import cofh.lib.client.renderer.entity.ITranslucentRenderer;
import cofh.lib.util.Utils;
import cofh.lib.util.constants.ModIds;
import cofh.lib.util.raytracer.VoxelShapeBlockHitResult;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Registry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.world.item.TooltipFlag;

import java.util.*;
import java.util.stream.Collectors;

import static cofh.core.init.CoreMobEffects.TRUE_INVISIBILITY;
import static cofh.lib.util.Constants.INVIS_STYLE;
import static cofh.lib.util.constants.NBTTags.TAG_STORED_ENCHANTMENTS;
import static cofh.lib.util.helpers.StringHelper.*;
import static net.minecraft.ChatFormatting.DARK_GRAY;
import static net.minecraft.ChatFormatting.GRAY;
import static net.minecraft.nbt.Tag.TAG_COMPOUND;

@Environment (EnvType.CLIENT)
public class CoreClientEvents {

    public static int renderTime;
    public static float renderFrame;
    public static final Map<ParticleRenderType, Deque<CoFHParticle>> delayedRenderParticles = new Object2ObjectOpenHashMap<>();

    private static final Set<String> NAMESPACES = new ObjectOpenHashSet<>();

    public static boolean addNamespace(String namespace) {

        return NAMESPACES.add(namespace);
    }

    private CoreClientEvents() {

    }

    public static void register() {

        // Forge: BlockEntity#onLoad.
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof cofh.core.block.entity.TileCoFH tile) {
                tile.onLoad();
            }
        });

        ItemTooltipCallback.EVENT.register(CoreClientEvents::handleItemTooltipEvent);
        ClientTickEvents.END_CLIENT_TICK.register(client -> renderTime++);
        WorldRenderEvents.START.register(context -> renderFrame = context.tickDelta());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(CoreClientEvents::renderTranslucent);
        WorldRenderEvents.BLOCK_OUTLINE.register(CoreClientEvents::renderSubHitboxes);
    }

    public static void handleItemTooltipEvent(ItemStack stack, TooltipFlag flags, List<Component> tooltip) {

        if (tooltip.isEmpty()) {
            return;
        }

        if (CoreClientConfig.enableKeywords.get() && NAMESPACES.contains(Utils.getModId(stack.getItem()))) {
            String keywordKey = stack.getDescriptionId() + ".keyword";
            if (canLocalize(keywordKey)) {
                if (tooltip.get(0) instanceof MutableComponent mutable) {
                    mutable.append(getKeywordTextComponent(keywordKey));
                }
            }
        }
        if (CoreClientConfig.enableItemDescriptions.get() && NAMESPACES.contains(Utils.getModId(stack.getItem()))) {
            String infoKey = stack.getDescriptionId() + ".desc";
            if (canLocalize(infoKey)) {
                tooltip.add(1, getInfoTextComponent(infoKey));
            }
        }
        if (CoreClientConfig.enableEnchantmentDescriptions.get()) {
            if (stack.getTag() != null) {
                ListTag list = stack.getTag().getList(TAG_STORED_ENCHANTMENTS, TAG_COMPOUND);
                if (list.size() == 1) {
                    Enchantment ench = Registry.ENCHANTMENT.get(ResourceLocation.tryParse(list.getCompound(0).getString("id")));
                    if (ench != null && Registry.ENCHANTMENT.getKey(ench) != null) {
                        String enchKey = ench.getDescriptionId() + ".desc";
                        if (canLocalize(enchKey)) {
                            tooltip.add(getInfoTextComponent(enchKey));
                        }
                    }
                }
            }
        }
        //        if (CoreConfig.enableFoodDescriptions) {
        //            if (stack.isEdible()) {
        //
        //            }
        //        }
        if (CoreClientConfig.enableItemTags.get() && flags.isAdvanced()) {
            Item item = stack.getItem();
            Block block = Block.byItem(item);

            Set<ResourceLocation> blockTags = block == Blocks.AIR ? Collections.emptySet() : Block.byItem(item).builtInRegistryHolder().tags().map(TagKey::location).collect(Collectors.toSet());
            Set<ResourceLocation> itemTags = item.builtInRegistryHolder().tags().map(TagKey::location).collect(Collectors.toSet());

            if (!blockTags.isEmpty() || !itemTags.isEmpty()) {
                if (Screen.hasControlDown()) {
                    if (!blockTags.isEmpty()) {
                        tooltip.add(getTextComponent("info.cofh.block_tags").withStyle(GRAY));
                        blockTags.stream()
                                .map(Object::toString)
                                .map(s -> "  " + s)
                                .map(t -> getTextComponent(t).withStyle(DARK_GRAY))
                                .forEach(tooltip::add);
                    }

                    if (!itemTags.isEmpty()) {
                        tooltip.add(getTextComponent("info.cofh.item_tags").withStyle(GRAY));
                        itemTags.stream()
                                .map(Object::toString)
                                .map(s -> "  " + s)
                                .map(t -> getTextComponent(t).withStyle(DARK_GRAY))
                                .forEach(tooltip::add);
                    }
                } else {
                    tooltip.add(getTextComponent("info.cofh.hold_ctrl_for_tags").withStyle(GRAY));
                }
            }
        }
    }

    /**
     * Called from ScreenMixin: strips the invisible keyword markers from the first tooltip line before rendering.
     */
    public static List<Component> stripInvisibleKeywords(List<Component> tooltip) {

        if (!tooltip.isEmpty() && tooltip.get(0) instanceof MutableComponent mutable) {
            mutable.getSiblings().removeIf(string -> string.getStyle().equals(INVIS_STYLE));
        }
        return tooltip;
    }

    public static void renderTranslucent(WorldRenderContext event) {

        PoseStack stack = event.matrixStack();
        float partialTick = event.tickDelta();
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource buffer = minecraft.renderBuffers().bufferSource();
        TextureManager manager = minecraft.getTextureManager();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder consumer = tesselator.getBuilder();
        LightTexture light = minecraft.gameRenderer.lightTexture();

        light.turnOnLightLayer();

        stack.pushPose();
        Vec3 pos = event.camera().getPosition();
        stack.translate(-pos.x, -pos.y, -pos.z);
        for (ParticleRenderType renderType : delayedRenderParticles.keySet()) {
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            Deque<CoFHParticle> particles = delayedRenderParticles.get(renderType);

            renderType.begin(consumer, manager);
            while (!particles.isEmpty()) {
                particles.poll().render(stack, buffer, consumer, partialTick);
            }
            renderType.end(tesselator);
        }
        stack.popPose();
        light.turnOffLightLayer();
        ITranslucentRenderer.renderTranslucent(stack, partialTick, event.worldRenderer(), event.projectionMatrix());
    }

    /**
     * Called from LivingEntityRendererMixin and ItemInHandRendererMixin.
     */
    public static boolean isTrulyInvisible(LivingEntity entity) {

        return entity != null && entity.hasEffect(TRUE_INVISIBILITY.get()) && entity.isInvisible();
    }

    public static boolean renderSubHitboxes(WorldRenderContext context, WorldRenderContext.BlockOutlineContext outline) {

        if (Minecraft.getInstance().hitResult instanceof VoxelShapeBlockHitResult voxelHit && voxelHit.getBlockPos().equals(outline.blockPos())) {
            PoseStack stack = context.matrixStack();
            BlockPos pos = voxelHit.getBlockPos();
            MultiBufferSource buffers = context.consumers();
            if (buffers == null) {
                return true;
            }
            stack.pushPose();
            stack.translate(pos.getX(), pos.getY(), pos.getZ());

            bufferShapeHitBox(stack, buffers, context.camera(), voxelHit.shape);

            stack.popPose();
            return false;
        }
        return true;
    }

    // region HELPERS
    private static void bufferShapeHitBox(PoseStack pStack, MultiBufferSource buffers, Camera renderInfo, VoxelShape shape) {

        Vec3 eye = renderInfo.getPosition();
        pStack.translate((float) -eye.x, (float) -eye.y, (float) -eye.z);
        bufferShapeOutline(buffers.getBuffer(RenderType.lines()), pStack.last().pose(), shape, 0.0F, 0.0F, 0.0F, 0.4F);
    }

    private static void bufferShapeOutline(VertexConsumer builder, Matrix4f mat, VoxelShape shape, float r, float g, float b, float a) {

        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            double xn = x1 - x2;
            double yn = y1 - y2;
            double zn = z1 - z2;
            double d = Math.sqrt(xn * xn + yn * yn + zn * zn);
            xn /= d;
            yn /= d;
            zn /= d;

            builder.vertex(mat, (float) x1, (float) y1, (float) z1).color(r, g, b, a).normal((float) xn, (float) yn, (float) zn).endVertex();
            builder.vertex(mat, (float) x2, (float) y2, (float) z2).color(r, g, b, a).normal((float) xn, (float) yn, (float) zn).endVertex();
        });
    }
    // endregion
}
