package cofh.thermal.foundation.data;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.AcaciaFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.MegaJungleFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.MegaJungleTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.thermal.core.ThermalCore.BLOCKS;
import static cofh.thermal.foundation.init.TFndIDs.*;

public final class TFndFeatures {

    public static void setup() {


        RUBBERWOOD_TREE = FeatureUtils.register(new ResourceLocation(ID_THERMAL, ID_RUBBERWOOD_TREE).toString(), Feature.TREE, new TreeConfiguration.TreeConfigurationBuilder(
                BlockStateProvider.simple(BLOCKS.get(ID_RUBBERWOOD_LOG)),
                new StraightTrunkPlacer(4, 2, 2),
                BlockStateProvider.simple(BLOCKS.get(ID_RUBBERWOOD_LEAVES)),
                new AcaciaFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0)),
                new TwoLayersFeatureSize(1, 1, 2))
                .ignoreVines()
                .build());

        MEGA_RUBBERWOOD_TREE = FeatureUtils.register(new ResourceLocation(ID_THERMAL, ID_MEGA_RUBBERWOOD_TREE).toString(), Feature.TREE, new TreeConfiguration.TreeConfigurationBuilder(
                BlockStateProvider.simple(BLOCKS.get(ID_RUBBERWOOD_LOG)),
                new MegaJungleTrunkPlacer(7, 2, 4),
                BlockStateProvider.simple(BLOCKS.get(ID_RUBBERWOOD_LEAVES)),
                new MegaJungleFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 2),
                new TwoLayersFeatureSize(1, 1, 2))
                .ignoreVines()
                .build());
    }

    public static Holder<ConfiguredFeature<TreeConfiguration, ?>> RUBBERWOOD_TREE;
    public static Holder<ConfiguredFeature<TreeConfiguration, ?>> MEGA_RUBBERWOOD_TREE;

}
