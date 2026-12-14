package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.tiles.TileGrid;

import javax.annotation.Nullable;

/**
 * What a duct's baked model needs, captured from the block entity when its chunk section is rebuilt (Fabric render
 * attachment). Holds no client classes, so block entities can build it on either side.
 */
public final class DuctRenderData {

    public final Duct duct;
    public final int[] connections;
    public final int baseVariant;
    public final Attachment[] attachments;
    public final Cover[] covers;

    private DuctRenderData(Duct duct, int[] connections, int baseVariant, Attachment[] attachments, Cover[] covers) {

        this.duct = duct;
        this.connections = connections;
        this.baseVariant = baseVariant;
        this.attachments = attachments;
        this.covers = covers;
    }

    public static DuctRenderData of(TileGrid tile) {

        int[] connections = new int[6];
        for (int i = 0; i < 6; i++) {
            connections[i] = tile.getVisualConnectionType(i).ordinal();
        }
        Attachment[] attachments = new Attachment[6];
        Cover[] covers = new Cover[6];
        if (tile.attachmentData != null) {
            System.arraycopy(tile.attachmentData.attachments, 0, attachments, 0, 6);
            System.arraycopy(tile.attachmentData.covers, 0, covers, 0, 6);
        }
        return new DuctRenderData(tile.getDuctType(), connections, tile.getBaseTextureVariant(), attachments, covers);
    }

    @Nullable
    public static DuctRenderData from(@Nullable Object attachment) {

        return attachment instanceof DuctRenderData data ? data : null;
    }

}
