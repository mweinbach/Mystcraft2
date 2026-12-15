package cofh.thermal.innovation.item;

import cofh.core.util.helpers.AreaEffectHelper;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The Fluxbore's and Fluxsaw's mode cycle: modern Thermal's square areas (mode {@code 0..radius}: single block, 3x3,
 * 5x5, ... from Area augments), followed by Thermal Innovation 1.12's extra modes, kept as additional entries so the
 * modern modes keep their numbers:
 * <ul>
 *     <li>Tunnel (mode {@code radius + 1}): 1x2 for the Fluxbore, 1x3 for the Fluxsaw
 *     ({@link AreaEffectHelper#getBreakableBlocksTunnel}).</li>
 *     <li>Cube 3x3x3 (mode {@code radius + 2}, once the tool has at least one Area augment level, as 3x3 needs):
 *     3x3 on the hit face, three blocks deep ({@link AreaEffectHelper#getBreakableBlocksDepth} radius 1, depth 2).</li>
 * </ul>
 */
public final class AreaToolModes {

    public enum Kind {
        AREA,
        TUNNEL,
        CUBE
    }

    private AreaToolModes() {

    }

    public static int getNumModes(int radius) {

        return 1 + radius + 1 + (radius >= 1 ? 1 : 0);
    }

    public static Kind getKind(int mode, int radius) {

        if (mode <= radius) {
            return Kind.AREA;
        }
        return mode == radius + 1 ? Kind.TUNNEL : Kind.CUBE;
    }

    /**
     * @param tall the Fluxsaw's 1x3 tunnel instead of the Fluxbore's 1x2.
     */
    public static MutableComponent describe(int mode, int radius, boolean tall) {

        return switch (getKind(mode, radius)) {
            case TUNNEL -> Component.translatable("info.thermal.tunnel").append(tall ? ": 1x3" : ": 1x2");
            case CUBE -> Component.translatable("info.cofh.area").append(": 3x3x3");
            default -> {
                int size = mode * 2 + 1;
                yield size <= 1 ? Component.translatable("info.cofh.single_block") : Component.translatable("info.cofh.area").append(": " + size + "x" + size);
            }
        };
    }

    public static ImmutableList<BlockPos> getAreaEffectBlocks(ItemStack stack, BlockPos pos, Player player, int mode, int radius, boolean tall) {

        return switch (getKind(mode, radius)) {
            case TUNNEL -> AreaEffectHelper.getBreakableBlocksTunnel(stack, pos, player, tall);
            case CUBE -> AreaEffectHelper.getBreakableBlocksDepth(stack, pos, player, 1, 2);
            default -> AreaEffectHelper.getBreakableBlocksRadius(stack, pos, player, mode);
        };
    }

}
