package cofh.thermalexpansion.init;

import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.simple.BlockAirBarrier;
import cofh.thermalexpansion.block.sponge.BlockSponge;
import cofh.thermalexpansion.block.sponge.ItemBlockSponge;
import cofh.thermalexpansion.block.sponge.TileSponge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;

import java.util.function.Supplier;

import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Thermal Expansion 1.7.10's Sponges (Plain, Magmatic, Creative) and the invisible air barrier they place.
 */
public final class TE1710Sponges {

    public static final RegistryObject<Block> AIR_BARRIER = BLOCKS.register("air_barrier", () -> new BlockAirBarrier(of(Material.STRUCTURAL_AIR).noCollission().noLootTable().air()));

    public static final RegistryObject<Block> SPONGE_BASIC = sponge("sponge_basic", BlockSponge.Type.BASIC);
    public static final RegistryObject<Block> SPONGE_MAGMATIC = sponge("sponge_magmatic", BlockSponge.Type.MAGMATIC);
    public static final RegistryObject<Block> SPONGE_CREATIVE = sponge("sponge_creative", BlockSponge.Type.CREATIVE);

    public static final RegistryObject<Item> SPONGE_BASIC_ITEM = item("sponge_basic", SPONGE_BASIC);
    public static final RegistryObject<Item> SPONGE_MAGMATIC_ITEM = item("sponge_magmatic", SPONGE_MAGMATIC);
    public static final RegistryObject<Item> SPONGE_CREATIVE_ITEM = item("sponge_creative", SPONGE_CREATIVE);

    public static final RegistryObject<BlockEntityType<?>> SPONGE_TILE = TILE_ENTITIES.register("sponge", () -> BlockEntityType.Builder.of(TileSponge::new, SPONGE_BASIC.get(), SPONGE_MAGMATIC.get(), SPONGE_CREATIVE.get()).build(null));

    private TE1710Sponges() {

    }

    private static RegistryObject<Block> sponge(String id, BlockSponge.Type type) {

        return BLOCKS.register(id, () -> new BlockSponge(of(Material.SPONGE).strength(0.6F).sound(SoundType.GRASS), type, () -> SPONGE_TILE.get()));
    }

    private static RegistryObject<Item> item(String id, RegistryObject<Block> block) {

        return ITEMS.register(id, (Supplier<Item>) () -> new ItemBlockSponge(block.get(), new Item.Properties().tab(TELegacyParts.TAB).stacksTo(1)));
    }

    public static void register() {

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            public void commonSetup() {

                FluidStorage.ITEM.registerForItems((stack, context) -> ItemBlockSponge.getFluid(stack) == null ? null : new ItemBlockSponge.Storage(context), SPONGE_BASIC_ITEM.get(), SPONGE_MAGMATIC_ITEM.get());
            }

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                ResourceLocation soaked = new ResourceLocation(MOD_ID, "soaked");
                for (Item item : new Item[]{SPONGE_BASIC_ITEM.get(), SPONGE_MAGMATIC_ITEM.get()}) {
                    net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(item, soaked, (stack, level, entity, seed) -> ItemBlockSponge.getFluid(stack) == null ? 0.0F : 1.0F);
                }
            }
        });
    }

}
