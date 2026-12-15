package cofh.thermalexpansion.init;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.util.RegistryObject;
import cofh.lib.util.helpers.MenuHelper;
import cofh.thermal.core.util.managers.machine.BottlerRecipeManager;
import cofh.thermal.lib.common.ThermalRecipeManagers;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import cofh.thermalexpansion.block.device.BlockDevice;
import cofh.thermalexpansion.block.device.ItemBlockDevice;
import cofh.thermalexpansion.block.device.TileDeviceBase;
import cofh.thermalexpansion.block.device.TileFactorizer;
import cofh.thermalexpansion.block.device.TileFluidBuffer;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.block.device.TileItemBuffer;
import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.block.device.TileMobCatcher;
import cofh.thermalexpansion.entity.projectile.EntityFlorb;
import cofh.thermalexpansion.entity.projectile.EntityMorb;
import cofh.thermalexpansion.gui.container.device.ContainerFactorizer;
import cofh.thermalexpansion.gui.container.device.ContainerFluidBuffer;
import cofh.thermalexpansion.gui.container.device.ContainerHeatSink;
import cofh.thermalexpansion.gui.container.device.ContainerItemBuffer;
import cofh.thermalexpansion.gui.container.device.ContainerLexicon;
import cofh.thermalexpansion.gui.container.device.ContainerMobCatcher;
import cofh.thermalexpansion.item.ItemFlorb;
import cofh.thermalexpansion.item.ItemMorb;
import cofh.thermalexpansion.util.managers.device.FactorizerManager;
import cofh.lib.fluid.FluidStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static cofh.core.util.ProxyUtils.getClientPlayer;
import static cofh.core.util.ProxyUtils.getClientWorld;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.helpers.BlockHelper.lightValue;
import static cofh.thermalexpansion.ThermalExpansionLegacy.*;
import static net.minecraft.world.level.block.state.BlockBehaviour.Properties.of;

/**
 * Thermal Expansion 1.12's devices that modern Thermal lacks (Item and Fluid Allocators, Lexical Transmuter, Factorizer,
 * Creature Encaptulator, Thermal Mediator) as {@code thermalexpansion:device_<type>} blocks, the Device Frame, and the
 * Florbs and Morbs with their thrown entities and creative tabs.
 */
public final class TEDevices {

    public static final CreativeModeTab TAB_FLORBS = FabricItemGroupBuilder.create(new ResourceLocation(MOD_ID, "florbs"))
            .icon(() -> ItemFlorb.setTag(new ItemStack(TEDevices.FLORB.get()), net.minecraft.world.level.material.Fluids.WATER))
            .build();
    public static final CreativeModeTab TAB_MORBS = FabricItemGroupBuilder.create(new ResourceLocation(MOD_ID, "morbs"))
            .icon(() -> ItemMorb.setTag(new ItemStack(TEDevices.MORB.get()), "minecraft:pig", true))
            .build();

    // region DEVICES
    public static final RegistryObject<Block> HEAT_SINK = device(TileHeatSink.TYPE, 3, TileHeatSink.class, () -> TEDevices.HEAT_SINK_TILE.get());
    public static final RegistryObject<Block> ITEM_BUFFER = device(TileItemBuffer.TYPE, 5, TileItemBuffer.class, () -> TEDevices.ITEM_BUFFER_TILE.get());
    public static final RegistryObject<Block> FLUID_BUFFER = device(TileFluidBuffer.TYPE, 5, TileFluidBuffer.class, () -> TEDevices.FLUID_BUFFER_TILE.get());
    public static final RegistryObject<Block> LEXICON = device(TileLexicon.TYPE, 12, TileLexicon.class, () -> TEDevices.LEXICON_TILE.get());
    public static final RegistryObject<Block> FACTORIZER = device(TileFactorizer.TYPE, 4, TileFactorizer.class, () -> TEDevices.FACTORIZER_TILE.get());
    public static final RegistryObject<Block> MOB_CATCHER = device(TileMobCatcher.TYPE, 0, TileMobCatcher.class, () -> TEDevices.MOB_CATCHER_TILE.get());

    public static final RegistryObject<BlockEntityType<?>> HEAT_SINK_TILE = TILE_ENTITIES.register(id(TileHeatSink.TYPE), () -> BlockEntityType.Builder.of(TileHeatSink::new, HEAT_SINK.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> ITEM_BUFFER_TILE = TILE_ENTITIES.register(id(TileItemBuffer.TYPE), () -> BlockEntityType.Builder.of(TileItemBuffer::new, ITEM_BUFFER.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> FLUID_BUFFER_TILE = TILE_ENTITIES.register(id(TileFluidBuffer.TYPE), () -> BlockEntityType.Builder.of(TileFluidBuffer::new, FLUID_BUFFER.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> LEXICON_TILE = TILE_ENTITIES.register(id(TileLexicon.TYPE), () -> BlockEntityType.Builder.of(TileLexicon::new, LEXICON.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> FACTORIZER_TILE = TILE_ENTITIES.register(id(TileFactorizer.TYPE), () -> BlockEntityType.Builder.of(TileFactorizer::new, FACTORIZER.get()).build(null));
    public static final RegistryObject<BlockEntityType<?>> MOB_CATCHER_TILE = TILE_ENTITIES.register(id(TileMobCatcher.TYPE), () -> BlockEntityType.Builder.of(TileMobCatcher::new, MOB_CATCHER.get()).build(null));

    public static final RegistryObject<MenuType<ContainerHeatSink>> HEAT_SINK_CONTAINER = CONTAINERS.register(id(TileHeatSink.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerHeatSink(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerItemBuffer>> ITEM_BUFFER_CONTAINER = CONTAINERS.register(id(TileItemBuffer.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerItemBuffer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerFluidBuffer>> FLUID_BUFFER_CONTAINER = CONTAINERS.register(id(TileFluidBuffer.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerFluidBuffer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerLexicon>> LEXICON_CONTAINER = CONTAINERS.register(id(TileLexicon.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerLexicon(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerFactorizer>> FACTORIZER_CONTAINER = CONTAINERS.register(id(TileFactorizer.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerFactorizer(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));
    public static final RegistryObject<MenuType<ContainerMobCatcher>> MOB_CATCHER_CONTAINER = CONTAINERS.register(id(TileMobCatcher.TYPE), () -> MenuHelper.create((windowId, inv, data) -> new ContainerMobCatcher(windowId, getClientWorld(), data.readBlockPos(), inv, getClientPlayer())));

    public static final RegistryObject<Item> FRAME_DEVICE = ITEMS.register("frame_device", (Supplier<Item>) () -> new Item(new Item.Properties().tab(TELegacyParts.TAB)) {

        @Override
        public String getDescriptionId() {

            return "item.thermalexpansion.frame.frameDevice.name";
        }
    });
    // endregion

    // region FLORBS AND MORBS
    public static final RegistryObject<Item> FLORB = ITEMS.register("florb", (Supplier<Item>) () -> new ItemFlorb(new Item.Properties().tab(TAB_FLORBS), false));
    public static final RegistryObject<Item> FLORB_MAGMATIC = ITEMS.register("florb_magmatic", (Supplier<Item>) () -> new ItemFlorb(new Item.Properties().tab(TAB_FLORBS), true));
    public static final RegistryObject<Item> MORB = ITEMS.register("morb", (Supplier<Item>) () -> new ItemMorb(new Item.Properties().tab(TAB_MORBS), ItemMorb.TYPE_STANDARD, TEDevices::morbs));
    public static final RegistryObject<Item> MORB_REUSABLE = ITEMS.register("morb_reusable", (Supplier<Item>) () -> new ItemMorb(new Item.Properties().tab(TAB_MORBS).rarity(Rarity.UNCOMMON), ItemMorb.TYPE_REUSABLE, TEDevices::morbs));
    public static final RegistryObject<Item> MORB_STASIS = ITEMS.register("morb_stasis", (Supplier<Item>) () -> new ItemMorb(new Item.Properties().tab(TAB_MORBS).rarity(Rarity.RARE), ItemMorb.TYPE_STASIS, TEDevices::morbs));

    public static final RegistryObject<EntityType<EntityFlorb>> FLORB_ENTITY = ENTITIES.register("florb", () -> EntityType.Builder.<EntityFlorb>of(EntityFlorb::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("florb"));
    public static final RegistryObject<EntityType<EntityMorb>> MORB_ENTITY = ENTITIES.register("morb", () -> EntityType.Builder.<EntityMorb>of(EntityMorb::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("morb"));
    // endregion

    public static boolean enableFlorbRecipes = true;
    public static boolean enableMorbRecipes = true;

    private TEDevices() {

    }

    static String id(String type) {

        return "device_" + type;
    }

    static List<ItemMorb> morbs() {

        return List.of((ItemMorb) MORB.get(), (ItemMorb) MORB_REUSABLE.get(), (ItemMorb) MORB_STASIS.get());
    }

    private static RegistryObject<Block> device(String type, int light, Class<?> tileClass, Supplier<BlockEntityType<?>> tile) {

        RegistryObject<Block> block = BLOCKS.register(id(type), () -> new BlockDevice(of(Material.METAL).sound(SoundType.METAL).strength(15.0F, 25.0F).lightLevel(lightValue(ACTIVE, light)), type, tileClass, tile));
        ITEMS.register(id(type), (Supplier<Item>) () -> new ItemBlockDevice((BlockDevice) block.get(), new Item.Properties().tab(TELegacyParts.TAB)));
        return block;
    }

    public static List<RegistryObject<Block>> devices() {

        return List.of(HEAT_SINK, ITEM_BUFFER, FLUID_BUFFER, LEXICON, FACTORIZER, MOB_CATCHER);
    }

    public static void register() {

        TEConfig.addServer(TileDeviceBase.CONFIG);
        TEConfig.addServer(TileMobCatcher.CONFIG);
        TEConfig.addServer(CONFIG);
        TEConfig.addCondition("FlorbRecipes", () -> enableFlorbRecipes);
        TEConfig.addCondition("MorbRecipes", () -> enableMorbRecipes);

        cofh.thermalexpansion.compat.emi.TELegacyEmiInfo.add(cofh.thermalexpansion.compat.emi.TEDevicesEmiInfo::pages);
        ThermalRecipeManagers.registerManager(FactorizerManager.instance());
        // 1.12 ItemFlorb#parseFlorbs: a Fluid Transposer (here Fluid Encapsulator) fill for every placeable fluid.
        BottlerRecipeManager.DEFAULT_RECIPE_HOOKS.add(manager -> {
            for (Fluid fluid : ItemFlorb.florbFluids()) {
                Item florb = ItemFlorb.isHot(fluid) ? FLORB_MAGMATIC.get() : FLORB.get();
                manager.addDefaultFillRecipe(1600, new ItemStack(florb), new FluidStack(fluid, 1000), ItemFlorb.setTag(new ItemStack(florb), fluid));
            }
        });

        ThermalExpansionLegacy.addPart(new ThermalExpansionLegacy.Part() {

            @Override
            public void commonSetup() {

                DispenserBlock.registerBehavior(FLORB.get(), FLORB_DISPENSE);
                DispenserBlock.registerBehavior(FLORB_MAGMATIC.get(), FLORB_DISPENSE);
                DispenserBlock.registerBehavior(MORB.get(), MORB_DISPENSE);
                DispenserBlock.registerBehavior(MORB_REUSABLE.get(), MORB_DISPENSE);
                DispenserBlock.registerBehavior(MORB_STASIS.get(), MORB_DISPENSE);
            }

            @Override
            @Environment (EnvType.CLIENT)
            public void clientSetup() {

                cofh.thermalexpansion.client.TEDevicesClient.setup();
            }
        });
    }

    // region DISPENSING
    /** 1.12 {@code BehaviorFlorbDispense}: a Florb with a fluid is thrown (velocity 1.1, inaccuracy 6), an empty one dropped. */
    static final AbstractProjectileDispenseBehavior FLORB_DISPENSE = new AbstractProjectileDispenseBehavior() {

        @Override
        public ItemStack execute(net.minecraft.core.BlockSource source, ItemStack stack) {

            if (ItemFlorb.getFluidType(stack) == null) {
                return new net.minecraft.core.dispenser.DefaultDispenseItemBehavior().dispense(source, stack);
            }
            return super.execute(source, stack);
        }

        @Override
        protected Projectile getProjectile(Level level, Position position, ItemStack stack) {

            ItemStack thrown = stack.copy();
            thrown.setCount(1);
            return new EntityFlorb(level, position.x(), position.y(), position.z(), thrown);
        }
    };

    /** 1.12 {@code BehaviorMorbDispense}: Morbs are thrown (velocity 1.1, inaccuracy 6). */
    static final AbstractProjectileDispenseBehavior MORB_DISPENSE = new AbstractProjectileDispenseBehavior() {

        @Override
        protected Projectile getProjectile(Level level, Position position, ItemStack stack) {

            int type = stack.getItem() instanceof ItemMorb morb ? morb.getMorbType() : 0;
            return new EntityMorb(level, position.x(), position.y(), position.z(), (byte) type, stack.getTag() == null ? null : stack.getTag().copy());
        }
    };
    // endregion

    // region CONFIG
    /** 1.12 {@code florbs.cfg} and {@code morbs.cfg}. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> florbRecipes;
        private Supplier<List<String>> florbBlacklist;
        private Supplier<Boolean> morbRecipes;
        private Supplier<List<String>> morbBlacklist;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Florbs");
            florbRecipes = builder.comment("If TRUE, the recipes for Florbs are enabled. Setting this to FALSE means that you actively dislike fun things.").define("EnableRecipe", true);
            florbBlacklist = builder.comment("List of fluids (ids) that are not allowed to be placed in Florbs.").define("Blacklist", new ArrayList<>());
            builder.pop();
            builder.push("Morbs");
            morbRecipes = builder.comment("If TRUE, the recipes for Morbs are enabled. Setting this to FALSE means that you actively dislike fun things and/or Pokemon tributes.").define("EnableRecipe", true);
            morbBlacklist = builder.comment("List of entities (ids) that are not allowed to be placed in Morbs. Mobs without spawn eggs are automatically disallowed.").define("Blacklist", new ArrayList<>());
            builder.pop();
        }

        @Override
        public void refresh() {

            enableFlorbRecipes = florbRecipes.get();
            ItemFlorb.blacklist = new ArrayList<>(florbBlacklist.get());
            enableMorbRecipes = morbRecipes.get();
            ItemMorb.blacklist = new ArrayList<>(morbBlacklist.get());
        }
    };
    // endregion

}
