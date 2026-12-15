package cofh.thermalexpansion.init;

import cofh.core.block.TileBlockActive4Way;
import cofh.core.util.helpers.AugmentDataHelper;
import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.lib.util.recipes.SerializableRecipeType;
import cofh.thermal.core.config.ThermalCoreConfig;
import cofh.thermal.lib.common.ThermalRecipeManagers;
import cofh.thermal.lib.item.AugmentItem;
import cofh.thermal.lib.item.BlockItemAugmentable;
import cofh.thermal.lib.util.ThermalTiers;
import cofh.thermal.lib.util.recipes.MachineRecipeSerializer;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.machine.TileEnchanter;
import cofh.thermalexpansion.gui.container.machine.ContainerEnchanter;
import cofh.thermalexpansion.util.managers.machine.EnchanterManager;
import cofh.thermalexpansion.util.recipes.machine.EnchanterRecipe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.constants.NBTTags.TAG_AUGMENT_TYPE_MACHINE;
import static cofh.lib.util.helpers.BlockHelper.lightValue;
import static cofh.thermal.lib.common.ThermalAugmentRules.MACHINE_VALIDATOR;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Thermal Expansion 1.12's Arcane Ensorcellator ({@code thermalexpansion:machine_enchanter}), which modern Thermal lacks:
 * a modern machine block with 1.12 levels, recipes {@code thermalexpansion:enchanter} and
 * {@code thermalexpansion:enchanter_empowered}, and the Recombinant Focus augment
 * ({@code thermalexpansion:machine_enchanter_empowered_augment}).
 */
public final class TEEnchanter {

    public static final String ID_MACHINE_ENCHANTER = "machine_enchanter";
    public static final String ID_EMPOWERED_AUGMENT = "machine_enchanter_empowered_augment";

    public static final SerializableRecipeType<EnchanterRecipe> ENCHANTER = new SerializableRecipeType<>(ThermalExpansionLegacy.MOD_ID, "enchanter");
    public static final SerializableRecipeType<EnchanterRecipe> ENCHANTER_EMPOWERED = new SerializableRecipeType<>(ThermalExpansionLegacy.MOD_ID, "enchanter_empowered");
    public static final MachineRecipeSerializer<EnchanterRecipe> ENCHANTER_SERIALIZER = new MachineRecipeSerializer<>(EnchanterRecipe::standard, EnchanterManager.DEFAULT_ENERGY);
    public static final MachineRecipeSerializer<EnchanterRecipe> ENCHANTER_EMPOWERED_SERIALIZER = new MachineRecipeSerializer<>(EnchanterRecipe::empowered, EnchanterManager.DEFAULT_ENERGY);

    public static final RegistryObject<Block> MACHINE_ENCHANTER = BLOCKS.register(ID_MACHINE_ENCHANTER, () -> new TileBlockActive4Way(of(Material.METAL).sound(SoundType.NETHERITE_BLOCK).strength(2.0F).lightLevel(lightValue(ACTIVE, 12)), TileEnchanter.class, () -> TEEnchanter.MACHINE_ENCHANTER_TILE.get()) {

        @Override
        public String getDescriptionId() {

            return "tile.thermalexpansion.machine.enchanter.name";
        }
    });
    public static final RegistryObject<Item> MACHINE_ENCHANTER_ITEM = ITEMS.register(ID_MACHINE_ENCHANTER, (Supplier<Item>) () -> new BlockItemAugmentable(MACHINE_ENCHANTER.get(), new Item.Properties().tab(TELegacyParts.TAB))
            .setNumSlots(() -> ThermalCoreConfig.machineAugments).setAugValidator(MACHINE_VALIDATOR).setTierProfile(ThermalTiers.MACHINE));
    public static final RegistryObject<Item> EMPOWERED_AUGMENT = ITEMS.register(ID_EMPOWERED_AUGMENT, (Supplier<Item>) () -> new AugmentItem(new Item.Properties().tab(TELegacyParts.TAB),
            AugmentDataHelper.builder().type(TAG_AUGMENT_TYPE_MACHINE).mod(TileEnchanter.TAG_AUGMENT_EMPOWERED, 1.0F).build()) {

        @Override
        public String getDescriptionId() {

            return "item.thermalexpansion.augment.machineEnchanterEmpowered.name";
        }

        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, @javax.annotation.Nullable net.minecraft.world.level.Level level, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {

            // 1.12 ItemAugment#addInformation: the specialization line, its benefit and its cost.
            String key = "info.thermalexpansion.augment.machineEnchanterEmpowered";
            tooltip.add(net.minecraft.network.chat.Component.translatable(key + ".0").withStyle(net.minecraft.ChatFormatting.YELLOW));
            tooltip.add(net.minecraft.network.chat.Component.translatable(key + ".a.0").withStyle(net.minecraft.ChatFormatting.GREEN));
            tooltip.add(net.minecraft.network.chat.Component.translatable(key + ".b.0").withStyle(net.minecraft.ChatFormatting.RED));
            super.appendHoverText(stack, level, tooltip, flag);
        }
    });

    public static final RegistryObject<BlockEntityType<?>> MACHINE_ENCHANTER_TILE = TILE_ENTITIES.register(ID_MACHINE_ENCHANTER, () -> BlockEntityType.Builder.of(TileEnchanter::new, MACHINE_ENCHANTER.get()).build(null));
    public static final RegistryObject<MenuType<ContainerEnchanter>> MACHINE_ENCHANTER_CONTAINER = CONTAINERS.register(ID_MACHINE_ENCHANTER, () -> MenuHelper.create((windowId, inv, data) -> new ContainerEnchanter(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    private TEEnchanter() {

    }

    public static void register() {

        Registry.register(Registry.RECIPE_TYPE, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enchanter"), ENCHANTER);
        Registry.register(Registry.RECIPE_TYPE, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enchanter_empowered"), ENCHANTER_EMPOWERED);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enchanter"), ENCHANTER_SERIALIZER);
        Registry.register(Registry.RECIPE_SERIALIZER, new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "enchanter_empowered"), ENCHANTER_EMPOWERED_SERIALIZER);
        ThermalRecipeManagers.registerManager(EnchanterManager.instance());

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                net.minecraft.client.gui.screens.MenuScreens.register(MACHINE_ENCHANTER_CONTAINER.get(), cofh.thermalexpansion.gui.client.machine.GuiEnchanter::new);
            }
        });
    }

}
