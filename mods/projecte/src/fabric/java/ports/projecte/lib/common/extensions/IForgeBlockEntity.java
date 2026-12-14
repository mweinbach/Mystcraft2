/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric implementation of the Forge API shapes Mekanism uses.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.lib.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import ports.projecte.lib.common.util.INBTSerializable;

/**
 * Methods Forge adds to {@link BlockEntity}, injected into it on Fabric. Mixins call {@link #projecte$onLoad} and
 * {@link #onChunkUnloaded} at the points Forge does, and the client networking mixin hands update packets and tags to
 * {@link #onDataPacket} and {@link #handleUpdateTag}. The model data reaches Fabric's renderer as the block entity's
 * render attachment.
 */
public interface IForgeBlockEntity extends INBTSerializable<CompoundTag> {

    AABB INFINITE_EXTENT_AABB = new AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
          Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    private BlockEntity self() {
        return (BlockEntity) this;
    }

    @Override
    default void projecte$deserializeNBT(CompoundTag nbt) {
        self().load(nbt);
    }

    @Override
    default CompoundTag projecte$serializeNBT() {
        return self().saveWithFullMetadata();
    }

    default void projecte$onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            self().load(tag);
        }
    }

    default void projecte$handleUpdateTag(CompoundTag tag) {
        self().load(tag);
    }

    default void projecte$onChunkUnloaded() {
    }

    default void projecte$onLoad() {
        projecte$requestModelDataUpdate();
    }

    /**
     * The box the level renderer tests against the frustum. Matches Forge: the block's collision shape, except the
     * vanilla blocks whose renderer draws outside that shape.
     */
    default AABB projecte$getRenderBoundingBox() {
        BlockEntity blockEntity = self();
        BlockPos pos = blockEntity.getBlockPos();
        BlockState state = blockEntity.getBlockState();
        Block block = state.getBlock();
        if (block == Blocks.ENCHANTING_TABLE) {
            return new AABB(pos, pos.offset(1, 1, 1));
        } else if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) {
            return new AABB(pos.offset(-1, 0, -1), pos.offset(2, 2, 2));
        } else if (block == Blocks.STRUCTURE_BLOCK || block == Blocks.BEACON) {
            return INFINITE_EXTENT_AABB;
        }
        try {
            VoxelShape collisionShape = state.getCollisionShape(blockEntity.getLevel(), pos);
            if (!collisionShape.isEmpty()) {
                return collisionShape.bounds().move(pos);
            }
        } catch (Exception ignored) {
            // A block entity can arrive before its chunk. Forge uses a one-block box rather than failing the render.
            return new AABB(pos.offset(-1, 0, -1), pos.offset(1, 1, 1));
        }
        return INFINITE_EXTENT_AABB;
    }

    /**
     * ProjectE's block models have no model data, so there is nothing to refresh.
     */
    default void projecte$requestModelDataUpdate() {
    }

}
