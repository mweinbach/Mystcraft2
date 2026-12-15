package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.lib.util.recipes.SerializableRecipeType;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.block.DynamoBlock;
import cofh.thermal.lib.common.ThermalRecipeManagers;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermal.lib.util.recipes.DynamoFuelSerializer;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.dynamo.TileDynamoEnervation;
import cofh.thermalexpansion.block.dynamo.TileDynamoReactant;
import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoEnervation;
import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoReactant;
import cofh.thermalexpansion.util.managers.dynamo.EnervationFuelManager;
import cofh.thermalexpansion.util.managers.dynamo.ReactantFuelManager;
import cofh.thermalexpansion.util.recipes.dynamo.EnervationFuel;
import cofh.thermalexpansion.util.recipes.dynamo.ReactantFuel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.helpers.BlockHelper.lightValue;
import static cofh.thermal.lib.common.ThermalAugmentRules.DYNAMO_NO_FLUID_VALIDATOR;
import static cofh.thermal.lib.common.ThermalAugmentRules.DYNAMO_VALIDATOR;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Thermal Expansion 1.12's Reactant and Enervation Dynamos ({@code thermalexpansion:dynamo_reactant},
 * {@code thermalexpansion:dynamo_enervation}), which modern Thermal lacks: modern dynamo blocks with 1.12 levels, fuels
 * as recipes ({@code thermalexpansion:reactant_fuel}, {@code thermalexpansion:enervation_fuel}).
 */
public final class TEDynamos {

    public static final String ID_DYNAMO_REACTANT = "dynamo_reactant";
    public static final String ID_DYNAMO_ENERVATION = "dynamo_enervation";

    public static final SerializableRecipeType<ReactantFuel> REACTANT_FUEL = new SerializableRecipeType<>(ThermalExpansionLegacy.MOD_ID, "reactant_fuel");
    public static final SerializableRecipeType<EnervationFuel> ENERVATION_FUEL = new SerializableRecipeType<>(ThermalExpansionLegacy.MOD_ID, "enervation_fuel");
    public static final DynamoFuelSerializer<ReactantFuel> REACTANT_FUEL_SERIALIZER = new DynamoFuelSerializer<>(ReactantFuel::new, ReactantFuelManager.DEFAULT_ENERGY, ReactantFuelManager.MIN_ENERGY, ReactantFuelManager.MAX_ENERGY);
    public static final DynamoFuelSerializer<EnervationFuel> ENERVATION_FUEL_SERIALIZER = new DynamoFuelSerializer<>(EnervationFuel::new, EnervationFuelManager.DEFAULT_ENERGY, EnervationFuelManager.MIN_ENERGY, EnervationFuelManager.MAX_ENERGY);

    public static final RegistryObject<Block> DYNAMO_REACTANT = BLOCKS.register(ID_DYNAMO_REACTANT, () -> new DynamoBlock(of(Material.METAL).sound(SoundType.NETHERITE_BLOCK).strength(2.0F).lightLevel(lightValue(ACTIVE, 7)), TileDynamoReactant.class, () -> TEDynamos.DYNAMO_REACTANT_TILE.get()) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.dynamo.reactant.name";
        }
    });
    public static final RegistryObject<Block> DYNAMO_ENERVATION = BLOCKS.register(ID_DYNAMO_ENERVATION, () -> new DynamoBlock(of(Material.METAL).sound(SoundType.NETHERITE_BLOCK).strength(2.0F).lightLevel(lightValue(ACTIVE, 7)), TileDynamoEnervation.class, () -> TEDynamos.DYNAMO_ENERVATION_TILE.get()) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.dynamo.enervation.name";
        }
    });

    public static final RegistryObject<Item> DYNAMO_REACTANT_ITEM = ITEMS.register(ID_DYNAMO_REACTANT, (Supplier<Item>) () -> new BlockItemAugmentable(DYNAMO_REACTANT.get(), new Item.Properties().tab(TELegacyParts.TAB).rarity(Rarity.COMMON))
            .setNumSlots(() -> ThermalCoreConfig.dynamoAugments).setAugValidator(DYNAMO_VALIDATOR).setTierProfile(ThermalTiers.DYNAMO));
    public static final RegistryObject<Item> DYNAMO_ENERVATION_ITEM = ITEMS.register(ID_DYNAMO_ENERVATION, (Supplier<Item>) () -> new BlockItemAugmentable(DYNAMO_ENERVATION.get(), new Item.Properties().tab(TELegacyParts.TAB).rarity(Rarity.COMMON))
            .setNumSlots(() -> ThermalCoreConfig.dynamoAugments).setAugValidator(DYNAMO_NO_FLUID_VALIDATOR).setTierProfile(ThermalTiers.DYNAMO));

    public static final RegistryObject<BlockEntityType<?>> DYNAMO_REACTANT_TILE = TILE_ENTITIES.register(ID_DYNAMO_REACTANT, () -> BlockEntityType.Builder.of(TileDynamoReactant::new, DYNAMO_REACTANT.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> DYNAMO_ENERVATION_TILE = TILE_ENTITIES.register(ID_DYNAMO_ENERVATION, () -> BlockEntityType.Builder.of(TileDynamoEnervation::new, DYNAMO_ENERVATION.get()).build(null));

    public static final RegistryObject<MenuType<ContainerDynamoReactant>> DYNAMO_REACTANT_CONTAINER = CONTAINERS.register(ID_DYNAMO_REACTANT, () -> MenuHelper.create((windowId, inv, data) -> new ContainerDynamoReactant(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerDynamoEnervation>> DYNAMO_ENERVATION_CONTAINER = CONTAINERS.register(ID_DYNAMO_ENERVATION, () -> MenuHelper.create((windowId, inv, data) -> new ContainerDynamoEnervation(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TEDynamos() {

    }

    public static void register() {

        Registry.register(Registry.RECIPE_TYPE, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "reactant_fuel"), REACTANT_FUEL);
        Registry.register(Registry.RECIPE_TYPE, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enervation_fuel"), ENERVATION_FUEL);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "reactant_fuel"), REACTANT_FUEL_SERIALIZER);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enervation_fuel"), ENERVATION_FUEL_SERIALIZER);
        ThermalRecipeManagers.registerManager(ReactantFuelManager.instance());
        ThermalRecipeManagers.registerManager(EnervationFuelManager.instance());

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(DYNAMO_REACTANT_CONTAINER.get(), cofh.thermalexpansion.gui.client.dynamo.GuiDynamoReactant::new);
                net.minecraft.client.gui.screens.MenuScreens.register(DYNAMO_ENERVATION_CONTAINER.get(), cofh.thermalexpansion.gui.client.dynamo.GuiDynamoEnervation::new);
            }
        });
    }

}
