package cofh.core.client.renderer;

import cofh.core.item.ArmorItemCoFH;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * Draws CoFH armor with its own models and namespaced material textures
 * ("ns:name" materials use {@code ns:textures/models/armor/name_layer_N.png}).
 */
@Environment (EnvType.CLIENT)
public final class ArmorRenderers {

    private static HumanoidModel<LivingEntity> innerModel;
    private static HumanoidModel<LivingEntity> outerModel;

    private ArmorRenderers() {

    }

    /**
     * Registers the renderer for every registered CoFH armor item; call after items are registered.
     */
    public static void register() {

        for (Item item : Registry.ITEM) {
            if (item instanceof ArmorItemCoFH) {
                ArmorRenderer.register(ArmorRenderers::render, item);
            }
        }
    }

    @SuppressWarnings ("unchecked")
    private static void render(com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource buffers, net.minecraft.world.item.ItemStack stack, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<LivingEntity> contextModel) {

        ArmorItemCoFH armor = (ArmorItemCoFH) stack.getItem();
        if (armor.getSlot() != slot) {
            return;
        }
        boolean inner = slot == EquipmentSlot.LEGS;
        HumanoidModel<LivingEntity> defaultModel = inner ? inner() : outer();
        HumanoidModel<LivingEntity> model = (HumanoidModel<LivingEntity>) armor.getHumanoidArmorModel(entity, stack, slot, defaultModel);
        if (model == null) {
            model = defaultModel;
        }
        contextModel.copyPropertiesTo(model);
        setPartVisibility(model, slot);
        ArmorRenderer.renderPart(matrices, buffers, light, stack, model, texture(armor, inner));
    }

    private static HumanoidModel<LivingEntity> inner() {

        if (innerModel == null) {
            innerModel = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        }
        return innerModel;
    }

    private static HumanoidModel<LivingEntity> outer() {

        if (outerModel == null) {
            outerModel = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        }
        return outerModel;
    }

    private static ResourceLocation texture(ArmorItem armor, boolean inner) {

        String name = armor.getMaterial().getName();
        String namespace = "minecraft";
        int split = name.indexOf(':');
        if (split >= 0) {
            namespace = name.substring(0, split);
            name = name.substring(split + 1);
        }
        return new ResourceLocation(namespace, "textures/models/armor/" + name + "_layer_" + (inner ? 2 : 1) + ".png");
    }

    private static void setPartVisibility(HumanoidModel<?> model, EquipmentSlot slot) {

        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }

}
