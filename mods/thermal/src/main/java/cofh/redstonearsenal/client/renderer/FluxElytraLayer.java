package cofh.redstonearsenal.client.renderer;

import cofh.redstonearsenal.item.FluxElytraItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import static cofh.lib.util.constants.ModIds.ID_REDSTONE_ARSENAL;

/**
 * Port: upstream extended vanilla's {@code ElytraLayer} and overrode Forge's {@code shouldRender} and
 * {@code getElytraTexture}; vanilla's layer only draws the vanilla elytra, so this layer draws the elytra model itself
 * the way vanilla's does.
 */
@Environment (EnvType.CLIENT)
public class FluxElytraLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    protected static final ResourceLocation UNCHARGED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_elytra.png");
    //protected static final ResourceLocation CHARGED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_elytra.png");
    //protected static final ResourceLocation EMPOWERED = new ResourceLocation(ID_REDSTONE_ARSENAL + ":textures/entity/flux_elytra.png");

    private final ElytraModel<T> elytraModel;

    public FluxElytraLayer(RenderLayerParent<T, M> parent, EntityModelSet set) {

        super(parent);
        this.elytraModel = new ElytraModel<>(set.bakeLayer(ModelLayers.ELYTRA));
    }

    public boolean shouldRender(ItemStack stack, T entity) {

        return stack.getItem() instanceof FluxElytraItem;
    }

    public ResourceLocation getElytraTexture(ItemStack stack, T entity) {

        //FluxElytraItem elytra = (FluxElytraItem) stack.getItem();
        //if (elytra.getEnergyStored(stack) > 0) {
        //    return elytra.isEmpowered(stack) ? EMPOWERED : CHARGED;
        //}
        return UNCHARGED;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {

        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!shouldRender(stack, entity)) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, 0.125D);
        this.getParentModel().copyPropertiesTo(this.elytraModel);
        this.elytraModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffer, RenderType.armorCutoutNoCull(getElytraTexture(stack, entity)), false, stack.hasFoil());
        this.elytraModel.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

}
