package cofh.lib.api.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;

import javax.annotation.Nullable;

/**
 * A block whose light level depends on its position (usually its block entity), not only its state. Fabric replacement
 * for Forge's position-aware {@code getLightEmission}; {@code BlockLightEngineMixin} applies it. Block entities whose light
 * changes must call {@code level.getLightEngine().checkBlock(pos)}.
 * <p>
 * The light engine calls this on its own worker thread with the chunk as the {@link BlockGetter}. Implementations must
 * read their block entity through {@link #blockEntityForLight} and never through {@code getBlockEntity}: on a
 * {@link LevelChunk} that promotes pending block entities (loading them and running their load hooks) off the server
 * thread, which can corrupt the chunk while the server thread writes to it.
 */
public interface ILightEmissionBlock {

    int getLightEmission(BlockState state, BlockGetter level, BlockPos pos);

    /**
     * The block entity at {@code pos} if it is already loaded, without creating, promoting or removing anything.
     * Returns {@code null} for chunks still being generated and on any concurrent-access failure; the block entity
     * re-checks its light once it has loaded.
     */
    @Nullable
    static BlockEntity blockEntityForLight(BlockGetter level, BlockPos pos) {

        try {
            if (level instanceof LevelChunk chunk) {
                return chunk.getBlockEntities().get(pos);
            }
            if (level instanceof ImposterProtoChunk imposter) {
                return imposter.getWrapped().getBlockEntities().get(pos);
            }
            if (level instanceof ChunkAccess) {
                return null;
            }
            if (level instanceof Level world && !world.isClientSide && world.getServer() != null && !world.getServer().isSameThread()) {
                return null;
            }
            return level.getBlockEntity(pos);
        } catch (RuntimeException e) {
            return null;
        }
    }

}
