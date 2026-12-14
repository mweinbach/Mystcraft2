package cofh.gametest.client;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.ControlMode;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.gui.TDMenus;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.item.ItemAttachment;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development-only in-game check of Thermal Dynamics 1.12 rendering, enabled with {@code -Dthermaldynamics.autotest=true}
 * (the {@code runDynamicsAutotestClient} task). It creates a superflat creative world, builds rows of every duct, attachments,
 * covers, fluids and moving items, then screenshots each row, the attachment menus and a Viaduct ride into
 * {@code autotest/} in the run directory. The screenshots are for a person to look at; the report lists steps and
 * errors. Never part of the production jar.
 */
public final class ThermalDynamicsAutotest implements ClientModInitializer {

    static final Logger LOG = LoggerFactory.getLogger("thermaldynamics-autotest");
    static final int Y = 200;
    static final int SETTLE_TICKS = 30;

    record Step(String name, Consumer<ServerLevel> server, Consumer<Minecraft> client, double x, double y, double z, float yaw, float pitch, int delay, boolean gui) {

    }

    private final Path outDir = Path.of("autotest");
    private final List<String> report = new ArrayList<>();
    private final List<Step> steps = new ArrayList<>();
    private boolean started;
    private boolean built;
    private int step = -1;
    private int waited;
    private int stable;
    private int ticks;
    private int createTicks;
    private boolean done;

    @Override
    public void onInitializeClient() {

        if (Boolean.getBoolean("thermaldynamics.autotest")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
            defineSteps();
        }
    }

    // region SCENE
    static ResourceLocation td(String path) {

        return new ResourceLocation("thermaldynamics", path);
    }

    static Block block(String name) {

        return Registry.BLOCK.get(td(name));
    }

    static void set(ServerLevel level, int x, int y, int z, Block block) {

        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
    }

    static TileGrid tile(ServerLevel level, int x, int y, int z) {

        return level.getBlockEntity(new BlockPos(x, y, z)) instanceof TileGrid grid ? grid : null;
    }

    static Attachment attach(ServerLevel level, int x, int y, int z, Direction side, Item item) {

        TileGrid tile = tile(level, x, y, z);
        if (tile == null) {
            throw new IllegalStateException("no duct at " + x + "," + y + "," + z);
        }
        Attachment attachment = ((ItemAttachment) item).getAttachment(side.getOpposite(), coverOr(item), tile);
        if (attachment == null || !attachment.addToTile()) {
            throw new IllegalStateException(item + " did not attach at " + x + "," + y + "," + z);
        }
        if (attachment instanceof ConnectionBase connection) {
            connection.setControl(ControlMode.DISABLED);
            connection.checkSignal();
        }
        return attachment;
    }

    static ItemStack coverOr(Item item) {

        return new ItemStack(item);
    }

    static void cover(ServerLevel level, int x, int y, int z, Direction side, Block block) {

        TileGrid tile = tile(level, x, y, z);
        Attachment cover = ((ItemAttachment) TDItems.itemCover).getAttachment(side.getOpposite(), cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(block), tile);
        if (cover == null || !cover.addToTile()) {
            throw new IllegalStateException("cover " + block + " did not attach");
        }
    }

    static ChestBlockEntity chest(ServerLevel level, int x, int y, int z, Item fill, int stacks) {

        set(level, x, y, z, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(new BlockPos(x, y, z));
        for (int i = 0; i < stacks; i++) {
            chest.setItem(i, new ItemStack(fill, 64));
        }
        return chest;
    }

    /** Row z=0: every Fluxduct and crafting stage as a T (a 3-long run along x with an arm north and one up). */
    static void energyRow(ServerLevel level) {

        String[] names = {"energy_duct_leadstone", "energy_duct_hardened", "energy_duct_reinforced", "energy_duct_signalum", "energy_duct_resonant", "energy_duct_super",
                "energy_duct_reinforced_empty", "energy_duct_signalum_empty", "energy_duct_resonant_empty", "energy_duct_super_empty", "structure_duct"};
        shapes(level, names, 0);
    }

    static void shapes(ServerLevel level, String[] names, int z) {

        for (int i = 0; i < names.length; i++) {
            Block b = block(names[i]);
            int x = i * 4;
            set(level, x, Y, z, b);
            set(level, x + 1, Y, z, b);
            set(level, x + 2, Y, z, b);
            set(level, x + 1, Y, z - 1, b);
            set(level, x + 1, Y + 1, z, b);
        }
    }

    /** Row z=10: Fluiducts, windowed and opaque, filled with water or lava after their grids form. */
    static void fluidRow(ServerLevel level) {

        shapes(level, new String[]{"fluid_duct_basic", "fluid_duct_basic_opaque", "fluid_duct_hardened", "fluid_duct_hardened_opaque", "fluid_duct_energy", "fluid_duct_energy_opaque", "fluid_duct_super", "fluid_duct_super_opaque"}, 10);
    }

    static void fillFluids(ServerLevel level) {

        for (int i = 0; i < 8; i++) {
            TileGrid tile = tile(level, i * 4 + 1, Y, 10);
            DuctUnitFluid unit = tile == null ? null : tile.getDuct(DuctToken.FLUID);
            if (unit != null && unit.getGrid() != null) {
                boolean lava = i == 2 || i == 3;
                int amount = i % 4 == 0 ? 1200 : 4000;
                unit.getGrid().myTank.fill(new cofh.lib.fluid.FluidStack(lava ? Fluids.LAVA : Fluids.WATER, amount), true);
            }
        }
    }

    /** Row z=20..25: each Itemduct kind carries cobblestone from a chest (z=20) through a servo to a chest (z=25). */
    static void itemRow(ServerLevel level) {

        String[] names = {"item_duct_basic", "item_duct_basic_opaque", "item_duct_fast", "item_duct_fast_opaque", "item_duct_energy", "item_duct_energy_opaque", "item_duct_energy_fast", "item_duct_energy_fast_opaque"};
        for (int i = 0; i < names.length; i++) {
            int x = i * 3;
            chest(level, x, Y, 20, i % 2 == 0 ? Items.COBBLESTONE : Items.DIAMOND, 27);
            for (int z = 21; z <= 24; z++) {
                set(level, x, Y, z, block(names[i]));
            }
            set(level, x, Y, 25, Blocks.CHEST);
        }
        // Dense and vacuum variants beside the first column.
        set(level, 25, Y, 22, block("item_duct_basic"));
        set(level, 26, Y, 22, block("item_duct_basic"));
        tile(level, 25, Y, 22).getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_DENSE;
        tile(level, 26, Y, 22).getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_VACUUM;
        tile(level, 25, Y, 22).callBlockUpdate();
        tile(level, 26, Y, 22).callBlockUpdate();
    }

    static void startServos(ServerLevel level) {

        for (int i = 0; i < 8; i++) {
            attach(level, i * 3, Y, 21, Direction.NORTH, TDItems.itemServo[4]);
        }
    }

    /** Row z=30..34: Warp Itemducts and Omniducts (windowed, opaque) between chests, and two Luxduct lines (one by a redstone block). */
    static void extraRow(ServerLevel level) {

        String[] names = {"item_duct_ender", "item_duct_ender_opaque", "item_duct_omni", "item_duct_omni_opaque"};
        for (int i = 0; i < names.length; i++) {
            int x = i * 3;
            chest(level, x, Y, 30, i % 2 == 0 ? Items.DIAMOND : Items.COBBLESTONE, 27);
            for (int z = 31; z <= 33; z++) {
                set(level, x, Y, z, block(names[i]));
            }
            set(level, x, Y, 34, Blocks.CHEST);
            // A Leadstone Fluxduct over the middle duct: the energy input that makes the duct an energy node.
            set(level, x, Y + 1, 32, block("energy_duct_leadstone"));
        }
        // Dense and vacuum Warp Itemducts.
        set(level, 26, Y, 31, block("item_duct_ender"));
        set(level, 27, Y, 31, block("item_duct_ender"));
        tile(level, 26, Y, 31).getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_DENSE;
        tile(level, 27, Y, 31).getDuct(DuctToken.ITEMS).pathWeightType = DuctItem.PATHWEIGHT_VACUUM;
        tile(level, 26, Y, 31).callBlockUpdate();
        tile(level, 27, Y, 31).callBlockUpdate();
        set(level, 26, Y + 1, 31, block("energy_duct_leadstone"));
        set(level, 13, Y, 31, Blocks.REDSTONE_BLOCK);
        for (int x = 14; x <= 18; x++) {
            set(level, x, Y, 31, block("light_duct"));
            set(level, x, Y, 33, block("light_duct"));
        }
        set(level, 16, Y + 1, 33, block("light_duct"));
    }

    /** Servos on the Warp and Omni lines, energy in the Warp grids, water and energy in the Omni grids. */
    static void startExtras(ServerLevel level) {

        for (int i = 0; i < 4; i++) {
            attach(level, i * 3, Y, 31, Direction.NORTH, TDItems.itemServo[4]);
        }
        chargeExtras(level);
        for (int i = 2; i < 4; i++) {
            TileGrid tile = tile(level, i * 3, Y, 32);
            DuctUnitFluid unit = tile == null ? null : tile.getDuct(DuctToken.FLUID);
            if (unit != null && unit.getGrid() != null) {
                unit.getGrid().myTank.fill(new cofh.lib.fluid.FluidStack(i == 2 ? Fluids.WATER : Fluids.LAVA, 3000), true);
            }
        }
    }

    static void diagnoseWarp(net.minecraft.world.level.Level level, String side) {

        int[][] at = {{0, 32}, {26, 31}};
        for (int[] p : at) {
            TileGrid tile = level.getBlockEntity(new BlockPos(p[0], Y, p[1])) instanceof TileGrid t ? t : null;
            Object unit = tile == null ? null : tile.getDuct(DuctToken.ITEMS);
            if (unit instanceof cofh.thermaldynamics.duct.item.DuctUnitItemWarp warp) {
                DIAG.add(side + " warp " + p[0] + "," + p[1] + ": powered=" + warp.powered + " isPowered=" + warp.isPowered()
                        + " energy=" + ((Object) tile.getDuct(DuctToken.ENERGY) instanceof cofh.thermaldynamics.duct.energy.DuctUnitEnergy e && e.getGrid() != null ? e.getGrid().myStorage.getEnergyStored() + "/" + e.getGrid().myStorage.getMaxEnergyStored() : "-")
                        + " renderer=" + net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(tile));
            } else {
                DIAG.add(side + " warp " + p[0] + "," + p[1] + ": " + unit);
            }
        }
    }

    static void chargeExtras(ServerLevel level) {

        int[][] at = {{0, 32}, {3, 32}, {6, 32}, {9, 32}, {26, 31}};
        for (int[] p : at) {
            TileGrid tile = tile(level, p[0], Y, p[1]);
            cofh.thermaldynamics.duct.energy.DuctUnitEnergy unit = tile == null ? null : tile.getDuct(DuctToken.ENERGY);
            if (unit != null && unit.getGrid() != null) {
                unit.getGrid().myStorage.setEnergyStored(unit.getGrid().myStorage.getMaxEnergyStored());
            } else {
                DIAG.add("no energy grid at " + p[0] + "," + p[1]);
            }
        }
    }

    /** Row z=40: per tier a servo (facing a chest north), a filter (chest west) and a retriever (chest east); a relay pair and a fluid servo. */
    static void attachmentRow(ServerLevel level) {

        for (int t = 0; t < 5; t++) {
            int x = t * 4;
            set(level, x, Y, 39, Blocks.CHEST);
            set(level, x - 1, Y, 41, Blocks.CHEST);
            set(level, x + 1, Y, 42, Blocks.CHEST);
            for (int z = 40; z <= 43; z++) {
                set(level, x, Y, z, block("item_duct_basic"));
            }
            attach(level, x, Y, 40, Direction.NORTH, TDItems.itemServo[t]);
            attach(level, x, Y, 41, Direction.WEST, TDItems.itemFilter[t]);
            attach(level, x, Y, 42, Direction.EAST, TDItems.itemRetriever[t]);
        }
        // Relays on a Structuralduct and a fluid servo on a Fluiduct.
        for (int x = 20; x <= 22; x++) {
            set(level, x, Y, 41, block("structure_duct"));
        }
        set(level, 19, Y, 41, Blocks.REDSTONE_BLOCK);
        attach(level, 20, Y, 41, Direction.WEST, TDItems.itemRelay);
        Relay out = (Relay) attach(level, 22, Y, 41, Direction.EAST, TDItems.itemRelay);
        out.type = 1;
        out.onNeighborChange();
        set(level, 23, Y, 41, Blocks.REDSTONE_LAMP);
        set(level, 25, Y, 40, Registry.BLOCK.get(new ResourceLocation("thermal", "fluid_cell")));
        set(level, 25, Y, 41, block("fluid_duct_hardened"));
        set(level, 25, Y, 42, block("fluid_duct_hardened"));
        attach(level, 25, Y, 41, Direction.NORTH, TDItems.itemServo[2]);
    }

    /** Row z=50: Structuralducts with covers of several blocks, some over a connection (hole). */
    static void coverRow(ServerLevel level) {

        Block[] blocks = {Blocks.STONE, Blocks.GLASS, Blocks.OAK_PLANKS, Blocks.GRASS_BLOCK, Blocks.BRICKS, Blocks.WHITE_WOOL, Blocks.OAK_LEAVES};
        for (int i = 0; i < blocks.length; i++) {
            int x = i * 3;
            set(level, x, Y, 50, block("structure_duct"));
            set(level, x, Y + 1, 50, block("structure_duct"));
            cover(level, x, Y, 50, Direction.SOUTH, blocks[i]);
            cover(level, x, Y, 50, Direction.UP, blocks[i]);   // over the connection to the duct above: hole
            cover(level, x, Y + 1, 50, Direction.EAST, blocks[i]);
        }
    }

    /** Row z=56: single Structuralducts with one cover each (south, up, east, west, north, down) and one over a connection. */
    static void coverTestRow(ServerLevel level) {

        Direction[] sides = {Direction.SOUTH, Direction.UP, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.DOWN};
        for (int i = 0; i < sides.length; i++) {
            set(level, i * 3, Y + 1, 56, block("structure_duct"));
            cover(level, i * 3, Y + 1, 56, sides[i], Blocks.BRICKS);
        }
        set(level, 18, Y + 1, 56, block("structure_duct"));
        set(level, 18, Y + 1, 57, block("structure_duct"));
        cover(level, 18, Y + 1, 56, Direction.SOUTH, Blocks.BRICKS);
    }

    /** Row z=60: Viaducts (basic run with end points, long range, linking, frame). */
    static void viaductRow(ServerLevel level) {

        for (int x = 0; x <= 30; x++) {
            set(level, x, Y + 1, 60, block("transport_duct_basic"));
        }
        set(level, 3, Y + 2, 60, block("transport_duct_basic"));
        for (int x = 9; x <= 12; x++) {
            set(level, x, Y + 1, 64, block("transport_duct_long_range"));
        }
        set(level, 14, Y + 1, 64, block("transport_duct_linking"));
        set(level, 16, Y + 1, 64, block("transport_duct_frame"));
    }

    static void viaductEndPoints(ServerLevel level) {

        for (int x : new int[]{0, 30}) {
            TileGrid tile = tile(level, x, Y + 1, 60);
            DuctUnit<?, ?, ?> unit = tile.getDuct((DuctToken) DuctToken.TRANSPORT);
            if (unit instanceof DuctUnitTransport transport) {
                transport.onWrench(null, Direction.DOWN.ordinal());
                if (transport.getGrid() != null) {
                    transport.getGrid().destroyAndRecreate();
                }
                tile.callBlockUpdate();
            }
        }
    }

    static DuctUnitTransport transport(ServerLevel level, int x, int y, int z) {

        TileGrid tile = tile(level, x, y, z);
        return tile != null && tile.getDuct((DuctToken) DuctToken.TRANSPORT) instanceof DuctUnitTransport t ? t : null;
    }

    static final List<String> DIAG = java.util.Collections.synchronizedList(new ArrayList<>());

    static void diagnoseFluidsServer(ServerLevel level) {

        for (int i = 0; i < 8; i++) {
            TileGrid tile = tile(level, i * 4 + 1, Y, 10);
            DuctUnitFluid unit = tile == null ? null : tile.getDuct(DuctToken.FLUID);
            DIAG.add("server fluid " + i + ": " + (unit == null ? "no unit" : unit.getClass().getSimpleName() + " grid=" + unit.getGrid()
                    + " tank=" + (unit.getGrid() == null ? null : unit.getGrid().myTank.getFluid()) + " renderLevel=" + unit.getRenderFluidLevel() + " renderFluid=" + unit.myRenderFluid));
        }
    }

    static void diagnoseFluidsClient(Minecraft mc) {

        for (int i = 0; i < 8; i++) {
            DuctUnitFluid unit = mc.level.getBlockEntity(new BlockPos(i * 4 + 1, Y, 10)) instanceof TileGrid tile ? tile.getDuct(DuctToken.FLUID) : null;
            DIAG.add("client fluid " + i + ": " + (unit == null ? "no unit" : "opaque=" + unit.isOpaque() + " renderLevel=" + unit.getRenderFluidLevel() + " renderFluid=" + unit.myRenderFluid));
        }
    }

    static void buildScene(ServerLevel level) {

        level.setDayTime(6000);
        level.getServer().getPlayerList().getPlayers().forEach(p -> p.setGameMode(GameType.CREATIVE));
        for (int x = -6; x <= 50; x++) {
            for (int z = -6; z <= 70; z++) {
                level.setBlock(new BlockPos(x, Y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = Y; y < Y + 6; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        energyRow(level);
        fluidRow(level);
        itemRow(level);
        extraRow(level);
        attachmentRow(level);
        coverRow(level);
        coverTestRow(level);
        viaductRow(level);
    }
    // endregion

    static ServerPlayer serverPlayer(ServerLevel level) {

        return level.getServer().getPlayerList().getPlayers().get(0);
    }

    static void open(ServerLevel level, int x, int y, int z, Direction side) {

        Attachment attachment = tile(level, x, y, z).getAttachment(side.ordinal());
        ServerPlayer player = serverPlayer(level);
        if (attachment instanceof ConnectionBase connection) {
            TDMenus.open(player, connection);
        } else if (attachment instanceof Relay relay) {
            TDMenus.open(player, relay);
        }
    }

    static void close(ServerLevel level) {

        serverPlayer(level).closeContainer();
    }

    /** A world shot from (cx, cy, cz) looking at (tx, ty, tz), with the HUD hidden. */
    void cam(String name, Consumer<ServerLevel> server, double cx, double cy, double cz, double tx, double ty, double tz, int delay) {

        double dx = tx - cx, dy = ty - cy, dz = tz - cz;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        steps.add(new Step(name, server, mc -> {
        }, cx, cy - 1.62, cz, yaw, pitch, delay, false));
    }

    void defineSteps() {

        Consumer<ServerLevel> none = l -> {
        };
        Consumer<Minecraft> noClient = mc -> {
        };
        Consumer<Minecraft> thirdPersonOff = mc -> mc.options.setCameraType(CameraType.FIRST_PERSON);
        cam("energy_overview", none, 21, Y + 4, 9, 21, Y, 0, 80);
        cam("energy_close_leadstone_hardened_reinforced", none, 5, Y + 2.2, 4, 5, Y + 0.3, 0, 10);
        cam("energy_close_signalum_resonant_cryo", none, 17, Y + 2.2, 4.5, 17, Y + 0.3, 0, 10);
        cam("energy_close_empty_stages", none, 29, Y + 2.2, 4, 29, Y + 0.3, 0, 10);
        cam("energy_close_super_empty_structure", none, 39, Y + 2.2, 4, 39, Y + 0.3, 0, 10);
        cam("fluid_overview", ThermalDynamicsAutotest::fillFluids, 15, Y + 4, 19, 15, Y, 10, 60);
        cam("fluid_close_basic_hardened", none, 5, Y + 2.2, 14, 5, Y + 0.3, 10, 10);
        cam("fluid_close_energy", none, 17, Y + 2.2, 14, 17, Y + 0.3, 10, 10);
        cam("fluid_close_superlaminar", none, 27, Y + 2.2, 14.5, 27, Y + 0.3, 10, 10);
        cam("item_side", ThermalDynamicsAutotest::startServos, -5, Y + 3, 22.5, 10, Y, 22.5, 40);
        cam("item_close_basic", none, 1.9, Y + 1.2, 21.2, 0, Y + 0.5, 22.6, 15);
        cam("item_close_fast", none, 7.9, Y + 1.2, 21.2, 6, Y + 0.5, 22.6, 5);
        cam("item_close_energy", none, 13.9, Y + 1.2, 21.2, 12, Y + 0.5, 22.6, 5);
        cam("item_top", none, 11, Y + 7, 23, 11, Y, 22.5, 5);
        cam("item_dense_vacuum", none, 25.5, Y + 1.6, 24.3, 25.5, Y + 0.5, 22.5, 5);
        cam("extra_overview", ThermalDynamicsAutotest::startExtras, 11, Y + 4, 38, 11, Y, 32, 40);
        cam("extra_close_warp", ThermalDynamicsAutotest::chargeExtras, 1.6, Y + 1.9, 33.6, 0, Y + 0.45, 32, 10);
        cam("extra_close_omni", ThermalDynamicsAutotest::chargeExtras, 7.6, Y + 1.9, 33.6, 6, Y + 0.45, 32, 10);
        cam("extra_warp_dense_vacuum", ThermalDynamicsAutotest::chargeExtras, 26.5, Y + 1.6, 33.3, 26.5, Y + 0.5, 31.5, 10);
        steps.add(new Step("diag_warp", l -> diagnoseWarp(l, "server"), mc -> diagnoseWarp(mc.level, "client"), 26.5, Y + 1.6, 33.3, 180, 30, 5, false));
        cam("extra_lux_day", none, 16, Y + 2.5, 36.5, 16, Y + 0.3, 32, 10);
        cam("extra_lux_night", l -> l.setDayTime(18000), 16, Y + 2.5, 36.5, 16, Y + 0.3, 32, 40);
        cam("extra_lux_night_unpowered", l -> l.setBlock(new BlockPos(13, Y, 31), Blocks.AIR.defaultBlockState(), 3), 16, Y + 2.5, 36.5, 16, Y + 0.3, 32, 40);
        cam("extra_lux_night_repowered", l -> l.setBlock(new BlockPos(13, Y, 31), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3), 16, Y + 2.5, 36.5, 16, Y + 0.3, 32, 40);
        cam("attachments_overview", l -> l.setDayTime(6000), 8, Y + 4, 47, 8, Y, 41, 20);
        cam("attachments_close_basic", none, 2.6, Y + 1.8, 44, 0, Y + 0.5, 41.5, 10);
        cam("attachments_close_resonant", none, 18.6, Y + 1.8, 44, 16, Y + 0.5, 41.5, 10);
        cam("attachments_from_north", none, 8, Y + 3, 35, 8, Y, 40, 10);
        cam("relay_and_fluid_servo", none, 22.5, Y + 2.2, 45, 22.5, Y + 0.5, 41, 10);
        cam("covers_overview", none, 9, Y + 2.5, 55, 9, Y + 0.5, 50, 20);
        cam("covers_close", none, 1.8, Y + 2.1, 52.6, 0, Y + 0.8, 50, 10);
        cam("covers_close_2", none, 10.8, Y + 2.1, 52.6, 9, Y + 0.8, 50, 10);
        cam("covers_above", none, 9, Y + 6, 53, 9, Y, 50, 10);
        cam("covers_isolated_south_view", none, 9, Y + 2.5, 61, 9, Y + 1.5, 56, 10);
        cam("covers_isolated_north_view", none, 9, Y + 2.5, 51.5, 9, Y + 1.5, 56, 10);
        cam("covers_isolated_close", none, 1.5, Y + 2.8, 59, 1.5, Y + 1.5, 56, 10);
        steps.add(new Step("diag_fluids", ThermalDynamicsAutotest::diagnoseFluidsServer, ThermalDynamicsAutotest::diagnoseFluidsClient, 15, Y + 4, 19, 180, 30, 5, false));
        cam("viaducts_overview", ThermalDynamicsAutotest::viaductEndPoints, 8, Y + 3.5, 65, 8, Y + 1, 60, 20);
        cam("viaducts_close", none, 3, Y + 3, 63, 3, Y + 1, 60, 10);
        cam("viaducts_longrange_linking", none, 13, Y + 3, 67.5, 13, Y + 1, 64, 10);
        steps.add(new Step("hotbar_items", l -> {
            ServerPlayer p = serverPlayer(l);
            Item[] items = {TDDucts.energyResonant.getItemStack().getItem(), TDDucts.fluidBasic.getItemStack().getItem(), TDDucts.itemFast.getItemStack().getItem(), TDDucts.structure.getItemStack().getItem(),
                    block("transport_duct_basic").asItem(), TDItems.itemServo[4], TDItems.itemFilter[2], TDItems.itemRetriever[1], TDItems.itemRelay};
            for (int i = 0; i < items.length; i++) {
                p.getInventory().setItem(i, new ItemStack(items[i]));
            }
            p.getInventory().setItem(1, TDDucts.itemBasic.getDenseItemStack());
            p.getInventory().selected = 0;
        }, noClient, 10, Y + 3, 47, 180, 30, 10, true));
        steps.add(new Step("hotbar_extra", l -> {
            ServerPlayer p = serverPlayer(l);
            p.getInventory().setItem(0, new ItemStack(block("item_duct_ender").asItem()));
            p.getInventory().setItem(1, new ItemStack(block("item_duct_ender_opaque").asItem()));
            p.getInventory().setItem(2, new ItemStack(block("item_duct_omni").asItem()));
            p.getInventory().setItem(3, new ItemStack(block("item_duct_omni_opaque").asItem()));
            p.getInventory().setItem(4, new ItemStack(block("light_duct").asItem()));
            p.getInventory().setItem(5, TDDucts.itemEnder.getDenseItemStack());
            p.getInventory().setItem(6, TDDucts.itemEnder.getVacuumItemStack());
        }, noClient, 10, Y + 3, 47, 180, 30, 10, true));
        steps.add(new Step("hotbar_cover", l -> serverPlayer(l).getInventory().setItem(0, cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(Blocks.BRICKS)), noClient, 10, Y + 3, 47, 180, 30, 5, true));
        steps.add(new Step("gui_servo_item", l -> open(l, 16, Y, 40, Direction.NORTH), noClient, 17.5, Y + 0.5, 44.5, 180, 30, 15, true));
        steps.add(new Step("gui_filter_item", l -> {
            close(l);
            open(l, 16, Y, 41, Direction.WEST);
        }, noClient, 17.5, Y + 0.5, 44.5, 180, 30, 15, true));
        steps.add(new Step("gui_retriever_item", l -> {
            close(l);
            open(l, 8, Y, 42, Direction.EAST);
        }, noClient, 9.5, Y + 0.5, 45.5, 180, 30, 15, true));
        steps.add(new Step("gui_servo_fluid", l -> {
            close(l);
            open(l, 25, Y, 41, Direction.NORTH);
        }, noClient, 25.5, Y + 0.5, 44.5, 180, 30, 15, true));
        steps.add(new Step("gui_relay", l -> {
            close(l);
            open(l, 22, Y, 41, Direction.EAST);
        }, noClient, 22.5, Y + 0.5, 44.5, 180, 30, 15, true));
        steps.add(new Step("gui_viaduct_directory", l -> {
            close(l);
            DuctUnitTransport t = transport(l, 0, Y + 1, 60);
            if (t != null) {
                TDMenus.open(serverPlayer(l), t);
            }
        }, noClient, 3, Y + 2.5, 62.5, 180, 20, 20, true));
        steps.add(new Step("gui_viaduct_config", l -> {
            close(l);
            DuctUnitTransport t = transport(l, 0, Y + 1, 60);
            if (t != null) {
                TDMenus.openConfig(serverPlayer(l), t);
            }
        }, noClient, 3, Y + 2.5, 62.5, 180, 20, 20, true));
        steps.add(new Step("viaduct_ride_third", l -> {
            close(l);
            DuctUnitTransport t = transport(l, 0, Y + 1, 60);
            if (t != null && !t.sendPlayerToDest(serverPlayer(l), 30, Y + 1, 60)) {
                LOG.warn("viaduct trip did not start");
            }
        }, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), Double.NaN, 0, 0, 0, 0, 25, false));
        steps.add(new Step("viaduct_ride_first", none, thirdPersonOff, Double.NaN, 0, 0, 0, 0, 5, false));
        steps.add(new Step("viaduct_ride_observer", l -> {
            DuctUnitTransport t = transport(l, 0, Y + 1, 60);
            DuctUnitTransport back = transport(l, 30, Y + 1, 60);
            if (back != null && serverPlayer(l).getVehicle() == null) {
                back.sendPlayerToDest(serverPlayer(l), 0, Y + 1, 60);
            }
        }, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT), Double.NaN, 0, 0, 0, 0, 25, false));
        steps.add(new Step("viaduct_ride_end", none, thirdPersonOff, Double.NaN, 0, 0, 0, 0, 5, false));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(this);
        }
    }

    /**
     * EMI screens (with {@code -PwithEmi}): the Cover Crafting category, a dense itemduct's recipes, a Fluxduct fill,
     * information pages and the item index. EMI types are touched only here.
     */
    private static final class EmiSteps {

        static void add(ThermalDynamicsAutotest test) {

            Consumer<ServerLevel> none = l -> {
            };
            test.steps.add(new Step("gui_emi_covers", none, mc -> {
                report(test);
                dev.emi.emi.api.EmiApi.displayRecipeCategory(cofh.thermaldynamics.compat.emi.TDEmiPlugin.covers());
            }, 3, Y + 2.5, 62.5, 180, 20, 30, true));
            test.steps.add(new Step("gui_emi_dense_itemduct", none, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TDDucts.itemBasic.getDenseItemStack())),
                    3, Y + 2.5, 62.5, 180, 20, 15, true));
            test.steps.add(new Step("gui_emi_resonant_fluxduct", none, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(TDDucts.energyResonant.getItemStack())),
                    3, Y + 2.5, 62.5, 180, 20, 15, true));
            for (String page : new String[]{"duct/energy_duct_resonant", "duct/fluid_duct_basic", "duct/item_duct_fast", "duct/item_duct_ender", "duct/light_duct", "servo_resonant", "retriever_basic", "duct/dense"}) {
                test.steps.add(new Step("gui_emi_info_" + page.replace('/', '_'), none, mc -> {
                    dev.emi.emi.api.recipe.EmiRecipe recipe = dev.emi.emi.api.EmiApi.getRecipeManager().getRecipe(new ResourceLocation("thermaldynamics", "/info/" + page));
                    if (recipe == null) {
                        test.report.add("FAIL: no EMI information page " + page);
                    } else {
                        dev.emi.emi.api.EmiApi.displayRecipe(recipe);
                    }
                }, 3, Y + 2.5, 62.5, 180, 20, 15, true));
            }
            test.steps.add(new Step("gui_emi_index_covers_and_dense", none, mc -> {
                mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                dev.emi.emi.api.EmiApi.setSearchText("@thermaldynamics duct");
            }, 3, Y + 2.5, 62.5, 180, 20, 20, true));
            test.steps.add(new Step("gui_emi_index_cover", none, mc -> dev.emi.emi.api.EmiApi.setSearchText("cover"), 3, Y + 2.5, 62.5, 180, 20, 20, true));
            test.steps.add(new Step("emi_done", none, mc -> {
                dev.emi.emi.api.EmiApi.setSearchText("");
                mc.setScreen(null);
            }, 3, Y + 2.5, 62.5, 180, 20, 5, false));
        }

        static void report(ThermalDynamicsAutotest test) {

            dev.emi.emi.api.recipe.EmiRecipeManager manager = dev.emi.emi.api.EmiApi.getRecipeManager();
            int covers = manager.getRecipes(cofh.thermaldynamics.compat.emi.TDEmiPlugin.covers()).size();
            long info = manager.getRecipes(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.INFO).stream().filter(r -> r.getId() != null && r.getId().getNamespace().equals("thermaldynamics")).count();
            long crafting = manager.getRecipes(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.CRAFTING).stream().filter(r -> r.getId() != null && r.getId().getNamespace().equals("thermaldynamics")).count();
            long index = dev.emi.emi.api.EmiApi.getIndexStacks().stream().filter(s -> s.getId() != null && s.getId().getNamespace().equals("thermaldynamics")).count();
            test.report.add("emi: " + covers + " cover recipes, " + info + " information pages, " + crafting + " crafting recipes, " + index + " index stacks (thermaldynamics)");
            List<String> missing = new ArrayList<>();
            for (Item item : Registry.ITEM) {
                ResourceLocation id = Registry.ITEM.getKey(item);
                dev.emi.emi.api.stack.EmiStack stack = item == TDItems.itemCover ? dev.emi.emi.api.stack.EmiStack.of(cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(Blocks.STONE)) : dev.emi.emi.api.stack.EmiStack.of(item);
                if (id.getNamespace().equals("thermaldynamics") && manager.getRecipesByOutput(stack).stream()
                        .noneMatch(r -> r.getCategory() != dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.INFO)) {
                    missing.add(id.getPath());
                }
            }
            test.report.add(missing.isEmpty() ? "emi: every thermaldynamics item has a recipe" : "FAIL: no EMI recipe for " + missing);
            // Subtypes: covers by block, item ducts by DenseType; the index lists dense/vacuum ducts and the stone cover.
            dev.emi.emi.api.stack.EmiStack stone = dev.emi.emi.api.stack.EmiStack.of(cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(Blocks.STONE));
            dev.emi.emi.api.stack.EmiStack dirt = dev.emi.emi.api.stack.EmiStack.of(cofh.thermaldynamics.duct.attachments.cover.CoverHelper.getCoverStack(Blocks.DIRT));
            dev.emi.emi.api.stack.EmiStack plain = dev.emi.emi.api.stack.EmiStack.of(TDDucts.itemBasic.getItemStack());
            dev.emi.emi.api.stack.EmiStack dense = dev.emi.emi.api.stack.EmiStack.of(TDDucts.itemBasic.getDenseItemStack());
            boolean subtypes = !stone.isEqual(dirt) && stone.isEqual(stone.copy()) && !plain.isEqual(dense);
            List<dev.emi.emi.api.stack.EmiStack> indexStacks = dev.emi.emi.api.EmiApi.getIndexStacks();
            boolean listed = indexStacks.stream().anyMatch(dense::isEqual) && indexStacks.stream().anyMatch(stone::isEqual)
                    && indexStacks.stream().noneMatch(s -> s.getItemStack().is(TDItems.itemCover) && !s.getItemStack().hasTag());
            long coversListed = indexStacks.stream().filter(s -> s.getItemStack().is(TDItems.itemCover)).count();
            test.report.add((subtypes && listed ? "emi: " : "FAIL: ") + "subtypes distinct " + subtypes + ", dense duct and stone cover listed (no cover of nothing) " + listed + ", " + coversListed + " covers in the index");
            List<String> denseRecipes = manager.getRecipesByOutput(dense).stream().map(r -> r.getId() + " -> " + r.getOutputs().get(0).getItemStack().getTag()).toList();
            test.report.add("emi: recipes for a Dense Itemduct: " + denseRecipes);
        }

    }

    private void tick(Minecraft mc) {

        if (done) {
            return;
        }
        mc.getToasts().clear();
        if (mc.player == null) {
            if (started && mc.screen instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen create && ++createTicks == 20) {
                try {
                    java.lang.reflect.Field button = net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.class.getDeclaredField("createButton");
                    button.setAccessible(true);
                    ((net.minecraft.client.gui.components.Button) button.get(create)).onPress();
                } catch (ReflectiveOperationException e) {
                    error("pressing Create World", e);
                    finish(mc);
                }
            }
            if (!started && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                started = true;
                mc.options.cloudStatus().set(CloudStatus.OFF);
                mc.options.pauseOnLostFocus = false;
                mc.options.particles().set(ParticleStatus.MINIMAL);
                mc.options.renderDistance().set(6);
                // The create-world screen loads the data pack registries (Thermal's ore features); a bare
                // RegistryAccess.builtinCopy() world would not have them.
                net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, null);
            }
            return;
        }
        if (mc.getSingleplayerServer() == null) {
            return;
        }
        if (++ticks > 20 * 600) {
            report.add("FAIL: did not finish within 10 minutes");
            finish(mc);
            return;
        }
        ServerLevel level = mc.getSingleplayerServer().overworld();
        if (!built) {
            if (mc.screen != null) {
                return;
            }
            built = true;
            mc.getSingleplayerServer().execute(() -> {
                try {
                    buildScene(level);
                    report.add("scene built");
                } catch (Throwable t) {
                    error("building the scene", t);
                }
            });
            return;
        }
        if (step < 0) {
            if (ticks < 60) {
                return;
            }
            next(mc, level);
            return;
        }
        if (step >= steps.size()) {
            finish(mc);
            return;
        }
        Step current = steps.get(step);
        waited++;
        boolean wantsScreen = current.name().startsWith("gui_");
        boolean riding = current.name().startsWith("viaduct_ride");
        if (waited < current.delay() || (!riding && !settled(mc)) || (wantsScreen && mc.screen == null && waited < 100)) {
            if (waited > 20 * 60) {
                report.add(current.name() + ": chunks did not settle, capturing anyway");
            } else {
                return;
            }
        }
        capture(mc, current);
        next(mc, level);
    }

    private void next(Minecraft mc, ServerLevel level) {

        step++;
        waited = 0;
        stable = 0;
        if (step >= steps.size()) {
            return;
        }
        Step s = steps.get(step);
        mc.options.hideGui = !s.gui();
        try {
            s.client().accept(mc);
        } catch (Throwable t) {
            error(s.name() + " (client)", t);
        }
        mc.getSingleplayerServer().execute(() -> {
            try {
                ServerPlayer player = serverPlayer(level);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                if (!Double.isNaN(s.x())) {
                    player.teleportTo(level, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
                }
                s.server().accept(level);
            } catch (Throwable t) {
                error(s.name() + " (server)", t);
            }
        });
    }

    private boolean settled(Minecraft mc) {

        ChunkRenderDispatcher dispatcher = mc.levelRenderer.getChunkRenderDispatcher();
        boolean idle = dispatcher != null && dispatcher.getToBatchCount() == 0 && dispatcher.getToUpload() == 0 && dispatcher.isQueueEmpty();
        stable = idle ? stable + 1 : 0;
        return stable >= SETTLE_TICKS / 3;
    }

    private void capture(Minecraft mc, Step s) {

        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(outDir);
            image.writeToFile(outDir.resolve(String.format("%02d_%s.png", step, s.name())));
            report.add(s.name() + ": captured" + (mc.screen != null ? " (screen " + mc.screen.getClass().getSimpleName() + ")" : "")
                    + (mc.player != null && mc.player.getVehicle() != null ? " (riding " + mc.player.getVehicle().getType() + ")" : ""));
        } catch (IOException e) {
            error(s.name() + " screenshot", e);
        }
    }

    private void error(String what, Throwable t) {

        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        report.add("ERROR " + what + ": " + sw.toString().lines().limit(12).reduce((a, b) -> a + "\n    " + b).orElse(""));
        LOG.error("autotest error in {}", what, t);
    }

    private void finish(Minecraft mc) {

        done = true;
        try {
            Files.createDirectories(outDir);
            Files.write(outDir.resolve("report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.error("could not write the autotest report", e);
        }
        report.addAll(DIAG);
        try {
            Files.write(outDir.resolve("report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
        report.forEach(line -> LOG.info("[autotest] {}", line));
        mc.stop();
    }

}
