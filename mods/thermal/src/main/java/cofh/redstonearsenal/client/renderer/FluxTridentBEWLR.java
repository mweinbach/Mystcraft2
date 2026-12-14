package cofh.redstonearsenal.client.renderer;

import cofh.redstonearsenal.item.FluxTridentItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

import static cofh.lib.util.constants.ModIds.ID_REDSTONE_ARSENAL;

/**
 * Port: upstream's {@code BlockEntityWithoutLevelRenderer} handed out through {@code IClientItemExtensions}; here a
 * Fabric {@link BuiltinItemRendererRegistry.DynamicItemRenderer} with its own trident model, rebuilt on resource
 * reload (upstream registered the renderer as a reload listener too).
 */
@Environment (EnvType.CLIENT)
public class FluxTridentBEWLR implements BuiltinItemRendererRegistry.DynamicItemRenderer, SimpleSynchronousResourceReloadListener {

    public static final FluxTridentBEWLR INSTANCE = new FluxTridentBEWLR();
    private static final ResourceLocation ID = new ResourceLocation(ID_REDSTONE_ARSENAL, "flux_trident_renderer");
    private static final ResourceLocation UNCHARGED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_trident.png");
    private static final ResourceLocation CHARGED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_trident.png");
    private static final ResourceLocation EMPOWERED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_trident.png");

    private TridentModel tridentModel;

    private TridentModel model() {

        if (tridentModel == null) {
            tridentModel = new TridentModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.TRIDENT));
        }
        return tridentModel;
    }

    @Override
    public ResourceLocation getFabricId() {

        return ID;
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {

        tridentModel = null;
    }

    @Override
    public void render(ItemStack stack, ItemTransforms.TransformType transformType, PoseStack matrixStack, MultiBufferSource buffer, int packedLight, int overlayCoord) {

        if (stack.getItem() instanceof FluxTridentItem) {
            TridentModel tridentModel = model();
            matrixStack.pushPose();
            matrixStack.scale(1.0F, -1.0F, -1.0F);
            VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, tridentModel.renderType(getTextureLocation(stack)), false, stack.hasFoil());
            tridentModel.renderToBuffer(matrixStack, consumer, packedLight, overlayCoord, 1.0F, 1.0F, 1.0F, 1.0F);
            matrixStack.popPose();
        }
    }

    public ResourceLocation getTextureLocation(ItemStack stack) {

        FluxTridentItem trident = (FluxTridentItem) stack.getItem();
        if (trident.getEnergyStored(stack) > 0) {
            return trident.isEmpowered(stack) ? EMPOWERED : CHARGED;
        }
        return UNCHARGED;
    }

}
