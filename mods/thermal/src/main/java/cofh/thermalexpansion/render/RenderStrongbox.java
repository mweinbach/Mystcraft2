package cofh.thermalexpansion.render;

import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.TileStrongbox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Thermal Expansion 1.12's {@code RenderStrongbox} and {@code ModelStrongbox}: a 14x10x14 base and a 14x5x14 lid hinged
 * at the back (opening with the block entity's lid angle), and the access knob on the front in the colour of the box's
 * security setting (public, friends, team, private), textured with the level's 64x64 {@code strongbox_<level>} sheet.
 * The item form is the closed box facing north.
 */
@Environment (EnvType.CLIENT)
public class RenderStrongbox implements BlockEntityRenderer<TileStrongbox> {

    private static final String[] TIERS = {"0", "1", "2", "3", "4", "c"};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[6];
    /** 1.12 {@code RenderUtils.facingAngle} by direction. */
    private static final ModelPart MODEL = createModel();

    static {
        for (int i = 0; i < 6; i++) {
            TEXTURES[i] = new ResourceLocation("thermalexpansion:textures/block/storage/strongbox_" + TIERS[i] + ".png");
        }
    }

    public RenderStrongbox(BlockEntityRendererProvider.Context context) {

    }

    private static ModelPart createModel() {

        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -5F, -14F, 14, 5, 14), PartPose.offset(1.0F, 7F, 15F));
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 19).addBox(0.0F, 0.0F, 0.0F, 14, 10, 14), PartPose.offset(1.0F, 6F, 1.0F));
        int[][] knobs = {{0, 0}, {6, 0}, {6, 5}, {0, 5}};
        String[] names = {"public", "friends", "team", "private"};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild(names[i], CubeListBuilder.create().texOffs(knobs[i][0], knobs[i][1]).addBox(-1F, -2F, -15F, 2, 4, 1), PartPose.offset(8F, 7F, 15F));
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    /** 1.12 {@code ISecurable.AccessMode} order: public, private, friends, team; the model's knobs: public, friends, team, private. */
    private static String knob(int access) {

        return switch (access) {
            case 1 -> "private";
            case 2 -> "friends";
            case 3 -> "team";
            default -> "public";
        };
    }

    static float facingAngle(Direction facing) {

        return switch (facing) {
            case NORTH -> 180;
            case WEST -> 90;
            case EAST -> -90;
            default -> 0;
        };
    }

    public static void render(int type, int access, Direction facing, float lidAngle, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(TEXTURES[type]));
        poseStack.pushPose();
        poseStack.translate(0, 1.0, 1.0);
        poseStack.scale(1.0F, -1F, -1F);
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Vector3f.YP.rotationDegrees(facingAngle(facing)));
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        ModelPart lid = MODEL.getChild("lid");
        lid.xRot = lidAngle;
        lid.render(poseStack, consumer, light, overlay);
        MODEL.getChild("base").render(poseStack, consumer, light, overlay);
        ModelPart knob = MODEL.getChild(knob(access));
        knob.xRot = lidAngle;
        knob.render(poseStack, consumer, light, overlay);
        poseStack.popPose();
    }

    @Override
    public void render(TileStrongbox tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        render(tile.isCreativeTier() ? 5 : tile.getTier(), tile.getAccess().ordinal(), tile.getFacing(), (float) tile.getRadianLidAngle(partialTicks), poseStack, buffers, light, overlay);
    }

    /** The item: the closed box facing north (1.12 {@code renderItem}). */
    public static void registerItemRenderer(net.minecraft.world.item.Item item) {

        BuiltinItemRendererRegistry.INSTANCE.register(item, (ItemStack stack, ItemTransforms.TransformType mode, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) -> {
            int access = 0;
            CompoundTag security = stack.getTagElement("BlockEntityTag");
            if (security != null && security.contains("Security")) {
                access = security.getCompound("Security").getByte("SecAccess");
            }
            int type = Levels.isCreative(stack) ? 5 : Levels.getLevel(stack);
            render(type, access, Direction.NORTH, 0, poseStack, buffers, light, overlay);
        });
    }

}
