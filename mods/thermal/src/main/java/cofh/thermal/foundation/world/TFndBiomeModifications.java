package cofh.thermal.foundation.world;

import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalBiomeTags;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.function.Predicate;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.thermal.core.ThermalCore.ENTITIES;
import static cofh.thermal.lib.common.ThermalIDs.ID_BASALZ;
import static cofh.thermal.lib.common.ThermalIDs.ID_BLITZ;
import static cofh.thermal.lib.common.ThermalIDs.ID_BLIZZ;

/**
 * Upstream adds Thermal Foundation's ores, rubberwood trees and elemental mob spawns through Forge biome modifier JSONs
 * ({@code data/thermal/forge/biome_modifier}). Fabric has no data-driven biome modifiers on 1.19.2, so the same
 * entries are registered here with the Fabric Biome API. The placed features themselves stay data-driven
 * ({@code data/thermal/worldgen/placed_feature}) and are still gated by {@code thermal:config} placement filters.
 * <p>
 * Forge's {@code #forge:is_sandy} maps to the conventional desert, beach and badlands tags and {@code #forge:is_snowy}
 * to {@code #c:snowy}.
 */
public final class TFndBiomeModifications {

    private TFndBiomeModifications() {

    }

    private static final String[] ORES = {"apatite_ore", "cinnabar_ore", "niter_ore", "sulfur_ore", "tin_ore", "lead_ore", "silver_ore", "nickel_ore"};

    public static void register() {

        for (String ore : ORES) {
            addFeature(BiomeSelectors.all(), ore, GenerationStep.Decoration.UNDERGROUND_ORES);
        }
        addFeature(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD).and(BiomeSelectors.includeByKey(Biomes.DESERT).or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS))), "oil_sand", GenerationStep.Decoration.UNDERGROUND_ORES);

        Predicate<BiomeSelectionContext> rubberwood = BiomeSelectors.includeByKey(Biomes.FLOWER_FOREST, Biomes.BAMBOO_JUNGLE, Biomes.SPARSE_JUNGLE);
        addFeature(rubberwood, "rubberwood_tree", GenerationStep.Decoration.VEGETAL_DECORATION);
        addFeature(rubberwood, "mega_rubberwood_tree", GenerationStep.Decoration.VEGETAL_DECORATION);

        addSpawn(BiomeSelectors.includeByKey(Biomes.BASALT_DELTAS), ID_BASALZ, 50, 2, 4);
        addSpawn(BiomeSelectors.includeByKey(Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES), ID_BASALZ, 25, 1, 3);
        addSpawn(BiomeSelectors.includeByKey(Biomes.STONY_PEAKS), ID_BASALZ, 35, 1, 3);

        addSpawn(BiomeSelectors.tag(BiomeTags.IS_BADLANDS), ID_BLITZ, 35, 1, 3);
        addSpawn(BiomeSelectors.tag(ConventionalBiomeTags.DESERT).or(BiomeSelectors.tag(ConventionalBiomeTags.BEACH)).or(BiomeSelectors.tag(ConventionalBiomeTags.BADLANDS)), ID_BLITZ, 25, 1, 3);
        addSpawn(BiomeSelectors.tag(BiomeTags.IS_SAVANNA), ID_BLITZ, 50, 2, 4);

        addSpawn(BiomeSelectors.tag(ConventionalBiomeTags.SNOWY), ID_BLIZZ, 50, 1, 4);
    }

    private static void addFeature(Predicate<BiomeSelectionContext> biomes, String name, GenerationStep.Decoration step) {

        ResourceKey<PlacedFeature> key = ResourceKey.create(Registry.PLACED_FEATURE_REGISTRY, new ResourceLocation(ID_THERMAL, name));
        BiomeModifications.addFeature(biomes, step, key);
    }

    private static void addSpawn(Predicate<BiomeSelectionContext> biomes, String entity, int weight, int minCount, int maxCount) {

        BiomeModifications.create(new ResourceLocation(ID_THERMAL, "spawn_" + entity + "_" + weight + "_" + Integer.toHexString(biomes.hashCode())))
                .add(ModificationPhase.ADDITIONS, biomes, (BiomeModificationContext context) -> {
                    EntityType<?> type = ENTITIES.get(entity);
                    if (type != null) {
                        context.getSpawnSettings().addSpawn(MobCategory.MONSTER, new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(type, weight, minCount, maxCount));
                    }
                });
    }

}
