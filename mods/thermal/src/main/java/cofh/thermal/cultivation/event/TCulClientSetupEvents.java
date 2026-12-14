package cofh.thermal.cultivation.event;

import cofh.core.util.ProxyUtils;
import cofh.thermal.cultivation.tileentity.PotionCakeTile;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;

import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.cultivation.init.TCulIDs.*;

@Environment (EnvType.CLIENT)
public class TCulClientSetupEvents {

    private TCulClientSetupEvents() {

    }

    // Port: Forge RegisterColorHandlersEvent.Block -> Fabric ColorProviderRegistry.BLOCK.
    public static void register() {

        ColorProviderRegistry<net.minecraft.world.level.block.Block, net.minecraft.client.color.block.BlockColor> colors = ColorProviderRegistry.BLOCK;

        colors.register((state, reader, pos, tintIndex) -> 0x96DCF8, BLOCKS.get(ID_FROST_MELON_STEM_ATTACHED));
        colors.register((state, reader, pos, tintIndex) -> {
            int age = state.getValue(StemBlock.AGE);
            int r = 80 + age * 10;
            int g = 255 - age * 5;
            int b = 80 + age * 24;
            return r << 16 | g << 8 | b;
        }, BLOCKS.get(ID_FROST_MELON_STEM));

        colors.register((state, reader, pos, tintIndex) -> {
            if (pos != null) {
                BlockEntity tile = ProxyUtils.getClientWorld().getBlockEntity(pos);
                if (tile instanceof PotionCakeTile) {
                    return ((PotionCakeTile) tile).getColor();
                }
            }
            return 0xF800F8;
        }, BLOCKS.get(ID_POTION_CAKE));
    }

}
