package cofh.thermaldynamics.render;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.render.model.CCModel;
import cofh.thermaldynamics.util.vec.Cuboid6;
import cofh.thermaldynamics.util.vec.Scale;
import cofh.thermaldynamics.util.vec.Translation;
import cofh.thermaldynamics.util.vec.Vector3;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * The duct geometry and static rendering of Thermal Dynamics 1.12's {@code RenderDuct}, drawing into a
 * {@link QuadSink} instead of CCL's render state. Positions are relative to the block centre (offset by ox, oy, oz).
 */
@Environment (EnvType.CLIENT)
public class RenderDuct {

    public static final RenderDuct INSTANCE = new RenderDuct();

    public static final int[] INV_CONNECTIONS = {BlockDuct.ConnectionType.DUCT.ordinal(), BlockDuct.ConnectionType.DUCT.ordinal(), 0, 0, 0, 0};

    public static CCModel[][] modelConnection = new CCModel[3][6];
    public static CCModel[] modelOpaqueTubes;
    public static CCModel[] modelTransTubes;

    static CCModel[][] modelFluid = new CCModel[6][7];
    static CCModel modelCenter;
    static CCModel[] modelLine = new CCModel[6];
    static CCModel modelLineCenter;
    static CCModel[] modelFrameConnection;
    static CCModel[] modelFrame;
    static CCModel[] modelTransportConnection;
    static CCModel[] modelTransport;
    public static CCModel[] modelFluidTubes;
    static CCModel[] modelLargeTubes;

    static {
        generateModels();
        generateFluidModels();
    }

    private static void generateFluidModels() {

        for (int i = 1; i < 7; i++) {
            double d1 = 0.47 - 0.025 * i;
            double d2 = 0.53 + 0.025 * i;
            double d3 = 0.32 + 0.06 * i;
            double c1 = 0.32;
            double c2 = 0.68;
            double[][] boxes = new double[][]{{d1, 0, d1, d2, c1, d2}, {d1, d3, d1, d2, 1, d2}, {c1, c1, 0, c2, d3, c1}, {c1, c1, c2, c2, d3, 1}, {0, c1, c1, c1, d3, c2}, {c2, c1, c1, 1, d3, c2}, {c1, c1, c1, c2, d3, c2}};

            for (int s = 0; s < 7; s++) {
                modelFluid[i - 1][s] = CCModel.quadModel(24).generateBlock(0, boxes[s][0], boxes[s][1], boxes[s][2], boxes[s][3], boxes[s][4], boxes[s][5]).computeNormals();
            }
        }
    }

    private static void generateModels() {

        modelCenter = CCModel.quadModel(48).generateBox(0, -3, -3, -3, 6, 6, 6, 0, 0, 32, 32, 16);
        modelConnection[0][1] = CCModel.quadModel(48).generateBlock(0, new Cuboid6(0.3125, 0.6875, 0.3125, 0.6875, 1, 0.6875).expand(-1.0D / 1024.0D));
        modelConnection[1][1] = CCModel.quadModel(24).generateBox(0, -4, 4, -4, 8, 4 - CCModel.RENDER_OFFSET, 8, 0, 0, 32, 32, 16).computeNormals();
        modelConnection[2][1] = CCModel.quadModel(24).generateBox(0, -4, 4, -4, 8, 4 - CCModel.RENDER_OFFSET, 8, 0, 16, 32, 32, 16).computeNormals();

        double h = 0.4;
        modelLineCenter = CCModel.quadModel(24).generateBlock(0, h, h, h, 1 - h, 1 - h, 1 - h).computeNormals();
        modelLine[1] = CCModel.quadModel(16).generateBlock(0, h, 1 - h, h, 1 - h, 1.0, 1 - h, 3).computeNormals();
        CCModel.generateSidedModels(modelLine, 1, Vector3.CENTER);

        modelOpaqueTubes = ModelHelper.StandardTubes.genModels(0.1875F, true);
        modelTransTubes = ModelHelper.StandardTubes.genModels(0.1875F, false);
        modelFluidTubes = ModelHelper.StandardTubes.genModels(0.1875F * TDProps.smallInnerModelScaling, false, false);
        modelLargeTubes = ModelHelper.StandardTubes.genModels(0.21875f, true);

        modelFrameConnection = new ModelHelper.OctagonalTubeGen(0.375, 0.1812, true).generateModels();
        modelFrame = new ModelHelper.OctagonalTubeGen(0.375 * TDProps.largeInnerModelScaling, 0.1812, false).generateModels();
        modelTransportConnection = new ModelHelper.OctagonalTubeGen(0.5 * TDProps.largeInnerModelScaling, 0.1812, true).generateModels();
        modelTransport = new ModelHelper.OctagonalTubeGen(0.5 * TDProps.largeInnerModelScaling * TDProps.largeInnerModelScaling, 0.1812, false).generateModels();

        CCModel.generateBackface(modelCenter, 0, modelCenter, 24, 24);
        CCModel.generateBackface(modelConnection[0][1], 0, modelConnection[0][1], 24, 24);

        modelConnection[0][1].apply(new Translation(-0.5, -0.5, -0.5));

        for (CCModel[] aModelConnection1 : modelConnection) {
            CCModel.generateSidedModels(aModelConnection1, 1, Vector3.ZERO);
        }
        Scale[] mirrors = new Scale[]{new Scale(1, -1, 1), new Scale(1, 1, -1), new Scale(-1, 1, 1)};
        for (CCModel[] sideModels : modelConnection) {
            for (int s = 2; s < 6; s += 2) {
                sideModels[s] = sideModels[0].sidedCopy(0, s, Vector3.ZERO);
            }
            for (int s = 1; s < 6; s += 2) {
                sideModels[s] = sideModels[s - 1].backfacedCopy().apply(mirrors[s / 2]);
            }
        }
        modelCenter.computeNormals().computeLighting().shrinkUVs(CCModel.RENDER_OFFSET);
        for (CCModel[] aModelConnection : modelConnection) {
            for (CCModel anAModelConnection : aModelConnection) {
                anAModelConnection.computeNormals().computeLighting().shrinkUVs(CCModel.RENDER_OFFSET);
            }
        }
    }

    static boolean isNonStructureDuct(int connection) {

        return BlockDuct.ConnectionType.VALUES[connection].renderDuct() && connection != BlockDuct.ConnectionType.STRUCTURE_CONNECTION.ordinal() && connection != BlockDuct.ConnectionType.STRUCTURE_CLEAN.ordinal();
    }

    public boolean renderBase(QuadSink sink, boolean invRender, Duct ductType, int[] connection, double x, double y, double z, TextureAtlasSprite iconBaseTexture) {

        int c = 0;
        for (int s = 0; s < 6; s++) {
            if (BlockDuct.ConnectionType.VALUES[connection[s]].renderDuct()) {
                TextureAtlasSprite icon;
                if (connection[s] == BlockDuct.ConnectionType.STRUCTURE_CONNECTION.ordinal()) {
                    icon = DuctSprites.get(TDDucts.structure.getBaseTextureLocation(0));
                    sink.render(modelConnection[0][s], 8, 24, x, y, z, icon);
                    sink.render(modelConnection[0][s], 32, 48, x, y, z, icon);
                    if (ductType.getConnectionTextureLocation() != null) {
                        sink.render(modelConnection[1][s], x, y, z, DuctSprites.get(ductType.getConnectionTextureLocation()));
                    }
                } else if (connection[s] == BlockDuct.ConnectionType.STRUCTURE_CLEAN.ordinal()) {
                    icon = DuctSprites.get(TDDucts.structure.getBaseTextureLocation(0));
                    sink.render(modelConnection[0][s], 8, 24, x, y, z, icon);
                    sink.render(modelConnection[0][s], 32, 48, x, y, z, icon);
                } else {
                    c = c | (1 << s);
                    if (invRender && iconBaseTexture != null) {
                        icon = DuctSprites.get(DuctSprites.STRUCTURE_INVIS);
                        sink.render(modelConnection[0][s], 4, 8, x, y, z, icon);
                    }
                    if (connection[s] == BlockDuct.ConnectionType.TILE_CONNECTION.ordinal() && ductType.getConnectionTextureLocation() != null) {
                        sink.render(modelConnection[1][s], x, y, z, DuctSprites.get(ductType.getConnectionTextureLocation()));
                    }
                }
            }
        }
        if (iconBaseTexture != null) {
            sink.render((ductType.opaque ? modelOpaqueTubes[c] : modelTransTubes[c]), x, y, z, iconBaseTexture);
        }
        if (ductType.getFluidTextureLocation() != null && ductType.fluidTransparency == (byte) 255) {
            sink.render(modelFluidTubes[c], x, y, z, DuctSprites.get(ductType.getFluidTextureLocation()));
        }
        if (ductType.frameType == 1) {
            renderSideTubes(sink, 0, connection, x, y, z, DuctSprites.get(DuctSprites.SIDE_DUCTS), QuadSink.WHITE, false);
        } else if (ductType.frameType == 2 && ductType.getFrameTextureLocation() != null) {
            TextureAtlasSprite frame = DuctSprites.get(ductType.getFrameTextureLocation());
            TextureAtlasSprite band = DuctSprites.get(ductType.getFrameBandTextureLocation());
            c = 0;
            for (int s = 0; s < 6; s++) {
                if (isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                    if (invRender || connection[s] != BlockDuct.ConnectionType.DUCT.ordinal()) {
                        sink.render(modelFrameConnection[64 + s], x, y, z, band);
                        sink.render(modelFrame[70 + s], x, y, z, frame);
                    }
                }
            }
            if (modelFrameConnection[c].verts.length != 0) {
                sink.render(modelFrameConnection[c], x, y, z, frame);
            }
        } else if (ductType.frameType == 3 && ductType.getFrameTextureLocation() != null) {
            c = 0;
            if (!invRender) {
                for (int s = 0; s < 6; s++) {
                    if (BlockDuct.ConnectionType.VALUES[connection[s]] == BlockDuct.ConnectionType.CLEAN_DUCT) {
                        c = c | (1 << s);
                    }
                }
            }
            sink.render(modelLargeTubes[c], x, y, z, DuctSprites.get(ductType.getFrameTextureLocation()));
        } else if (ductType.frameType == 4 && ductType.getFrameTextureLocation() != null) {
            TextureAtlasSprite frame = DuctSprites.get(ductType.getFrameTextureLocation());
            TextureAtlasSprite band = DuctSprites.get(ductType.getFrameBandTextureLocation());
            c = 0;
            for (int s = 0; s < 6; s++) {
                if (isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                    if (invRender || connection[s] != BlockDuct.ConnectionType.DUCT.ordinal()) {
                        sink.render(modelTransportConnection[64 + s], x, y, z, band);
                    }
                }
            }
            if (modelTransportConnection[c].verts.length != 0) {
                sink.render(modelTransportConnection[c], x, y, z, frame);
            }
        }
        return true;
    }

    public boolean renderSideTubes(QuadSink sink, int pass, int[] connections, double x, double y, double z, TextureAtlasSprite icon, int color, boolean translucent) {

        CCModel[] models = pass == 0 ? ModelHelper.SideTubeGen.standardTubes : ModelHelper.SideTubeGen.standardTubesInner;
        int c = 0;
        for (int i = 0; i < 6; i++) {
            if (BlockDuct.ConnectionType.VALUES[connections[i]].renderDuct() && connections[i] != BlockDuct.ConnectionType.CLEAN_DUCT.ordinal()) {
                c = c | (1 << i);
                if (connections[i] != BlockDuct.ConnectionType.DUCT.ordinal()) {
                    sink.render(models[64 + i], x, y, z, icon, color, translucent);
                }
            }
        }
        if (models[c].verts.length == 0) {
            return false;
        }
        sink.render(models[c], x, y, z, icon, color, translucent);
        return true;
    }

    /**
     * 1.12's translucent pass: the see-through fills (redstone, glowstone, cryotheum, Viaduct glass), drawn with the
     * duct's transparency as vertex alpha where 1.12 generated pre-faded sprites.
     */
    public boolean renderWorldExtra(QuadSink sink, boolean invRender, Duct ductType, int[] connection, double x, double y, double z) {

        boolean flag = false;

        if (ductType.getFluidTextureLocation() != null && ductType.fluidTransparency != (byte) 255) {
            int c = 0;
            for (int s = 0; s < 6; s++) {
                if (isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                }
            }
            sink.render(modelFluidTubes[c], x, y, z, DuctSprites.get(ductType.getFluidTextureLocation()), alpha(ductType.fluidTransparency), true);
            flag = true;
        }
        TextureAtlasSprite frameFluid = DuctSprites.get(ductType.getFrameFluidTextureLocation());
        int frameColor = alpha(ductType.frameFluidTransparency);
        boolean frameTranslucent = ductType.frameFluidTransparency != (byte) 255;

        if (ductType.frameType == 1 && frameFluid != null) {
            flag = renderSideTubes(sink, 1, connection, x, y, z, frameFluid, frameColor, frameTranslucent) || flag;
        }
        if (ductType.frameType == 2 && frameFluid != null) {
            int c = 0;
            for (int s = 0; s < 6; s++) {
                if (isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                    if (invRender || connection[s] != BlockDuct.ConnectionType.DUCT.ordinal()) {
                        sink.render(modelFrame[70 + s], x, y, z, frameFluid, frameColor, frameTranslucent);
                    }
                }
            }
            if (modelFrame[c].verts.length != 0) {
                sink.render(modelFrame[c], x, y, z, frameFluid, frameColor, frameTranslucent);
                flag = true;
            }
        }
        if (ductType.frameType == 4 && frameFluid != null) {
            int c = 0;
            for (int s = 0; s < 6; s++) {
                if (isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                }
            }
            if (modelTransport[c].verts.length != 0) {
                sink.render(modelTransport[c], x, y, z, frameFluid, frameColor, frameTranslucent);
                flag = true;
            }
        }
        return flag;
    }

    static int alpha(byte transparency) {

        return ((transparency & 0xFF) << 24) | 0x00FFFFFF;
    }

}
