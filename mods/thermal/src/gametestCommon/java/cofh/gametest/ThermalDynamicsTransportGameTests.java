package cofh.gametest;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportBase;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportLinking;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportLongRange;
import cofh.thermaldynamics.duct.entity.EntityTransport;
import cofh.thermaldynamics.duct.entity.GridTransport;
import cofh.thermaldynamics.duct.entity.TransportHandler;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.duct.tiles.TileTransportDuct;
import cofh.thermaldynamics.gui.DirectoryEntry;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.gui.container.ContainerTransport;
import cofh.thermaldynamics.gui.container.ContainerTransportConfig;
import cofh.thermaldynamics.init.TDSounds;
import cofh.thermaldynamics.multiblock.Route;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Arrays;
import java.util.List;

/**
 * Server checks for the classic (1.12) Thermal Dynamics Viaducts: transport grids and routes, a traveller riding
 * from one end point to another (directly and across a linked Long Range Viaduct line), the directory and naming
 * menus, recipes, and saving.
 */
public class ThermalDynamicsTransportGameTests implements FabricGameTest {

    private static final int UP = 1;
    private static final int EAST = 5;
    private static final int WEST = 4;

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Block block(String path) {

        return Registry.BLOCK.get(new ResourceLocation(ThermalDynamics.MOD_ID, path));
    }

    private static TileGrid tile(GameTestHelper helper, BlockPos pos) {

        BlockEntity tile = helper.getBlockEntity(pos);
        if (!(tile instanceof TileGrid grid)) {
            throw new GameTestAssertException("No duct at " + pos);
        }
        return grid;
    }

    private static DuctUnitTransportBase unit(GameTestHelper helper, BlockPos pos) {

        DuctUnitTransportBase unit = tile(helper, pos).getDuct(DuctToken.TRANSPORT);
        if (unit == null) {
            throw new GameTestAssertException("No Viaduct unit at " + pos);
        }
        return unit;
    }

    private static DuctUnitTransport endPoint(GameTestHelper helper, BlockPos pos) {

        if (!(unit(helper, pos) instanceof DuctUnitTransport transport)) {
            throw new GameTestAssertException("Not a Viaduct at " + pos);
        }
        return transport;
    }

    /** What a wrench does to an unconnected side of a Viaduct: makes it the end point's exit. */
    private static void makeEndPoint(GameTestHelper helper, BlockPos pos, int side) {

        TileGrid tile = tile(helper, pos);
        DuctUnitTransport unit = endPoint(helper, pos);
        assertTrue(unit.onWrench(null, side), "Wrenching the free side of the Viaduct at " + pos + " was not accepted");
        if (unit.getGrid() != null) {
            unit.getGrid().destroyAndRecreate();
        }
        tile.callBlockUpdate();
    }

    private static void placeLine(GameTestHelper helper, int y, String... ducts) {

        for (int i = 0; i < ducts.length; i++) {
            helper.setBlock(new BlockPos(1 + i, y, 1), block(ducts[i]));
        }
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void viaductsAreRegistered(GameTestHelper helper) {

        for (String id : List.of("transport_duct_basic", "transport_duct_long_range", "transport_duct_linking", "transport_duct_frame")) {
            assertTrue(block(id) != Blocks.AIR, "Missing block thermaldynamics:" + id);
        }
        assertTrue(TDDucts.transportBasic.isLargeTube() && TDDucts.transportFrame.isLargeTube(), "Viaducts are not large tubes");
        assertTrue(Registry.ENTITY_TYPE.get(TransportHandler.ID_TRANSPORT) == TransportHandler.TRANSPORT, "The Viaduct vehicle is not registered");
        assertTrue(Registry.SOUND_EVENT.get(TDSounds.ID_DUCT_TRANSPORT_WOOSH) == TDSounds.ductTransportWoosh, "The woosh sound is not registered");
        assertTrue(Registry.MENU.get(TDContainers.ID_TRANSPORT) == TDContainers.TRANSPORT && Registry.MENU.get(TDContainers.ID_TRANSPORT_CONFIG) == TDContainers.TRANSPORT_CONFIG, "The Viaduct menus are not registered");
        assertTrue(DuctToken.TOKENS[4] == DuctToken.TRANSPORT, "The transport token does not have 1.12's id 4");
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE)
    public void viaductRecipesLoad(GameTestHelper helper) {

        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("transport_duct_frame", "transport_duct_long_range", "transport_duct_basic", "transport_duct_linking")) {
            assertTrue(recipes.byKey(new ResourceLocation(ThermalDynamics.MOD_ID, id)).isPresent(), "Recipe thermaldynamics:" + id + " did not load");
        }
        helper.succeed();
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void viaductsFormAGridWithRoutesBetweenEndPoints(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(5, 2, 1);
        helper.runAfterDelay(3, () -> {
            GridTransport grid = unit(helper, a).getGrid();
            assertTrue(grid != null && grid == unit(helper, b).getGrid() && grid.size() == 5, "The Viaducts did not form one transport grid");
            assertTrue(!unit(helper, a).isOutput(), "A Viaduct without a forced side is an end point");
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
        });
        helper.runAfterDelay(7, () -> {
            DuctUnitTransport start = endPoint(helper, a);
            DuctUnitTransport end = endPoint(helper, b);
            assertTrue(start.isOutput() && end.isOutput(), "Wrenched Viaducts are not end points");
            assertTrue(start.getStuffedSide() == UP, "The end point does not exit through its forced side");
            assertTrue(start.getRenderConnectionType(UP).renderDuct(), "The forced side does not render a connection");
            assertTrue(start.getGrid() != null && start.getGrid() == end.getGrid(), "The end points are not in one grid");

            Route<DuctUnitTransportBase, GridTransport> route = start.getCache().outputRoutes.stream().filter(r -> r.endPoint == end).findFirst().orElse(null);
            assertTrue(route != null, "No route between the end points");
            byte[] directions = route.pathDirections.toByteArray();
            assertTrue(Arrays.equals(directions, new byte[]{EAST, EAST, EAST, EAST}), "Unexpected route " + Arrays.toString(directions));

            List<DirectoryEntry> directory = start.getDirectory();
            assertTrue(directory.size() == 1 && directory.get(0).x == end.x() && directory.get(0).z == end.z(), "The directory does not list exactly the other end point: " + directory);
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void travellerRidesToTheDestinationAndIsDroppedOut(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(5, 2, 1);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(3, () -> {
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
        });
        helper.runAfterDelay(7, () -> {
            DuctUnitTransport start = endPoint(helper, a);
            BlockPos dest = helper.absolutePos(b);
            assertTrue(!start.sendPlayerToDest(player, dest.getX() + 1, dest.getY(), dest.getZ()), "A trip to a position without an end point started");
            assertTrue(start.sendPlayerToDest(player, dest.getX(), dest.getY(), dest.getZ()), "The trip did not start");
            assertTrue(player.getVehicle() instanceof EntityTransport, "The traveller is not riding a Viaduct vehicle");
            EntityTransport transport = (EntityTransport) player.getVehicle();
            assertTrue(helper.absolutePos(a).equals(transport.getDuctPos()), "The vehicle did not start in the origin");

            helper.succeedWhen(() -> {
                assertTrue(transport.isRemoved(), "The vehicle is still travelling");
                assertTrue(!player.isPassenger(), "The traveller is still riding");
                double dx = player.getX() - (dest.getX() + 0.5), dy = player.getY() - (dest.getY() + 1), dz = player.getZ() - (dest.getZ() + 0.5);
                assertTrue(dx * dx + dy * dy + dz * dz < 0.01, "The traveller was dropped at " + player.position() + ", not above the destination " + dest);
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void linkingViaductsJoinNetworksAcrossLongRangeViaducts(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_linking", "transport_duct_long_range", "transport_duct_long_range",
                "transport_duct_long_range", "transport_duct_linking", "transport_duct_basic");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos linkA = new BlockPos(2, 2, 1);
        BlockPos longRange = new BlockPos(3, 2, 1);
        BlockPos linkB = new BlockPos(6, 2, 1);
        BlockPos b = new BlockPos(7, 2, 1);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(3, () -> {
            assertTrue(unit(helper, longRange) instanceof DuctUnitTransportLongRange && unit(helper, longRange).getGrid() == null, "Long Range Viaducts formed a grid");
            assertTrue(unit(helper, a).getGrid() != unit(helper, b).getGrid(), "The networks joined before they were linked");
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
            DuctUnitTransportLinking linking = (DuctUnitTransportLinking) unit(helper, linkA);
            linking.link(player);
            assertTrue(linking.isLinked(EAST) && helper.absolutePos(linkB).equals(linking.getLinkedPos(EAST)), "The Linking Viaduct did not link to the far end");
            assertTrue(((DuctUnitTransportLinking) unit(helper, linkB)).isLinked(WEST), "The far Linking Viaduct was not linked back");
        });
        helper.runAfterDelay(8, () -> {
            DuctUnitTransport start = endPoint(helper, a);
            assertTrue(start.getGrid() != null && start.getGrid() == unit(helper, b).getGrid(), "Linking did not join the networks");
            BlockPos dest = helper.absolutePos(b);
            assertTrue(start.sendPlayerToDest(player, dest.getX(), dest.getY(), dest.getZ()), "The long range trip did not start");
            EntityTransport transport = (EntityTransport) player.getVehicle();
            assertTrue(transport != null, "The traveller is not riding");

            // As in 1.12, the traveller stops to charge (20 ticks) on entering the long range line, then crosses it at
            // double speed.
            helper.runAfterDelay(8, () -> assertTrue(transport.pause > 0, "The traveller did not stop to charge at the Linking Viaduct"));
            helper.runAfterDelay(30, () -> helper.succeedWhen(() -> {
                assertTrue(!player.isPassenger(), "The traveller is still riding");
                double dx = player.getX() - (dest.getX() + 0.5), dy = player.getY() - (dest.getY() + 1), dz = player.getZ() - (dest.getZ() + 0.5);
                assertTrue(dx * dx + dy * dy + dz * dz < 0.01, "The traveller was dropped at " + player.position() + ", not above the destination " + dest);
            }));
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void viaductMenusAndNaming(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_basic", "transport_duct_basic");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(3, 2, 1);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(3, () -> {
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
        });
        helper.runAfterDelay(7, () -> {
            DuctUnitTransport start = endPoint(helper, a);
            DuctUnitTransport end = endPoint(helper, b);
            ContainerTransport directory = new ContainerTransport(1, player.getInventory(), start);
            assertTrue(directory.slots.isEmpty(), "The directory menu has slots");

            ContainerTransportConfig config = new ContainerTransportConfig(2, player.getInventory(), end);
            assertTrue(config.slots.size() == 37, "The naming menu has " + config.slots.size() + " slots, expected 37");
            config.iconSlot.set(new ItemStack(Items.DIAMOND, 5));
            assertTrue(end.data.item.is(Items.DIAMOND) && end.data.item.getCount() == 1, "The icon slot did not set the end point's icon");
            end.setName("Base");

            DirectoryEntry entry = start.getDirectory().get(0);
            assertTrue("Base".equals(entry.name) && entry.icon.is(Items.DIAMOND), "The directory does not show the end point's name and icon: " + entry);
            helper.succeed();
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void viaductsAndVehiclesSurviveSaving(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_basic", "transport_duct_linking", "transport_duct_long_range", "transport_duct_linking");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(2, 2, 1);
        BlockPos linkA = new BlockPos(3, 2, 1);
        helper.runAfterDelay(3, () -> {
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
            ((DuctUnitTransportLinking) unit(helper, linkA)).link(null);
        });
        helper.runAfterDelay(7, () -> {
            DuctUnitTransport end = endPoint(helper, a);
            end.setName("Spawn");
            end.setIcon(new ItemStack(Items.COMPASS));

            TileGrid tile = tile(helper, a);
            TileGrid copy = (TileGrid) BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), tile.saveWithFullMetadata());
            assertTrue(copy instanceof TileTransportDuct, "The Viaduct did not reload as a Viaduct");
            DuctUnitTransport copyUnit = (DuctUnitTransport) copy.getDuct(DuctToken.TRANSPORT);
            assertTrue(copyUnit != null && "Spawn".equals(copyUnit.data.name) && copyUnit.data.item.is(Items.COMPASS), "The end point's name and icon were not saved");
            assertTrue(copy.getConnectionType(UP) == cofh.thermaldynamics.duct.ConnectionType.FORCED, "The forced side was not saved");

            TileGrid linkTile = tile(helper, linkA);
            TileGrid linkCopy = (TileGrid) BlockEntity.loadStatic(linkTile.getBlockPos(), linkTile.getBlockState(), linkTile.saveWithFullMetadata());
            DuctUnitTransportLinking linkUnit = (DuctUnitTransportLinking) linkCopy.getDuct(DuctToken.TRANSPORT);
            assertTrue(linkUnit != null && linkUnit.isLinked(EAST), "The Linking Viaduct's link was not saved");

            Route<DuctUnitTransportBase, GridTransport> route = end.getCache().outputRoutes.stream().filter(r -> r.endPoint != end).findFirst().orElseThrow();
            Route<DuctUnitTransportBase, GridTransport> path = route.copy();
            path.pathDirections.add((byte) UP);
            EntityTransport vehicle = new EntityTransport(end, path, (byte) 0, DuctUnitTransport.SPEED);
            CompoundTag saved = new CompoundTag();
            vehicle.saveWithoutId(saved);
            EntityTransport loaded = TransportHandler.TRANSPORT.create(helper.getLevel());
            assertTrue(loaded != null, "The vehicle type cannot create vehicles");
            loaded.load(saved);
            assertTrue(helper.absolutePos(a).equals(loaded.getDuctPos()) && loaded.direction == vehicle.direction && loaded.step == vehicle.step, "The vehicle's position was not saved");
            assertTrue(loaded.getPath() != null && Arrays.equals(loaded.getPath().toByteArray(), vehicle.getPath().toByteArray()), "The vehicle's route was not saved");
            helper.succeed();
        });
    }

    private static void assertNear(Entity entity, double x, double y, double z, String what) {

        double dx = entity.getX() - x, dy = entity.getY() - y, dz = entity.getZ() - z;
        assertTrue(dx * dx + dy * dy + dz * dz < 0.01, what + " is at " + entity.position() + ", not (" + x + ", " + y + ", " + z + ")");
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void riderIsShrunkWhileRidingAndRestoredAfter(GameTestHelper helper) {

        placeLine(helper, 2, "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic", "transport_duct_basic");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(5, 2, 1);
        Player player = helper.makeMockPlayer();
        float width = player.getBbWidth(), height = player.getBbHeight(), eyes = player.getEyeHeight();
        helper.runAfterDelay(3, () -> {
            makeEndPoint(helper, a, UP);
            makeEndPoint(helper, b, UP);
        });
        helper.runAfterDelay(7, () -> {
            BlockPos dest = helper.absolutePos(b);
            assertTrue(endPoint(helper, a).sendPlayerToDest(player, dest.getX(), dest.getY(), dest.getZ()), "The trip did not start");
            EntityTransport transport = (EntityTransport) player.getVehicle();
            assertTrue(transport != null, "The traveller is not riding");
            // 1.12's EntityTransport#updateRider: 0.25 by 0.25 blocks, eyes 0.35 up.
            assertTrue(player.getBbWidth() == EntityTransport.DEFAULT_WIDTH && player.getBbHeight() == EntityTransport.DEFAULT_HEIGHT, "The rider is " + player.getBbWidth() + " x " + player.getBbHeight() + " while riding");
            assertTrue(player.getEyeHeight() == EntityTransport.RIDER_EYE_HEIGHT, "The rider's eye height is " + player.getEyeHeight() + " while riding");
            assertTrue(transport.originalWidth == width && transport.originalHeight == height, "The vehicle did not keep the rider's own size");
            assertNear(player, transport.getX(), transport.getY() - EntityTransport.RIDER_EYE_HEIGHT, transport.getZ(), "The rider");

            helper.succeedWhen(() -> {
                assertTrue(!player.isPassenger(), "The traveller is still riding");
                assertTrue(player.getBbWidth() == width && player.getBbHeight() == height && player.getEyeHeight() == eyes, "The rider's size was not restored: " + player.getBbWidth() + " x " + player.getBbHeight() + ", eyes " + player.getEyeHeight());
            });
        });
    }

    @GameTest (template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void dimensionalLinkCarriesATravellerToTheNetherAndBack(GameTestHelper helper) {

        ServerLevel overworld = helper.getLevel();
        ServerLevel nether = overworld.getServer().getLevel(Level.NETHER);
        assertTrue(nether != null, "No nether");
        placeLine(helper, 2, "transport_duct_basic", "transport_duct_linking");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos linkA = new BlockPos(2, 2, 1);
        BlockPos absA = helper.absolutePos(a);

        BlockPos linkB = new BlockPos(absA.getX(), 64, absA.getZ());
        BlockPos b = linkB.east();
        ChunkPos chunk = new ChunkPos(linkB);
        ChunkPos chunk2 = new ChunkPos(b);
        nether.setChunkForced(chunk.x, chunk.z, true);
        nether.setChunkForced(chunk2.x, chunk2.z, true);
        for (BlockPos pos : BlockPos.betweenClosed(linkB.offset(-1, -1, -1), b.offset(1, 2, 1))) {
            nether.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        nether.setBlock(linkB, block("transport_duct_linking").defaultBlockState(), Block.UPDATE_ALL);
        nether.setBlock(b, block("transport_duct_basic").defaultBlockState(), Block.UPDATE_ALL);

        Player player = helper.makeMockPlayer();
        ArmorStand[] traveller = new ArmorStand[1];
        Runnable cleanUp = () -> {
            if (traveller[0] != null) {
                Entity there = nether.getEntity(traveller[0].getUUID());
                if (there != null) {
                    there.discard();
                }
            }
            nether.setBlock(linkB, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            nether.setBlock(b, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            nether.setChunkForced(chunk.x, chunk.z, false);
            nether.setChunkForced(chunk2.x, chunk2.z, false);
        };

        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    makeEndPoint(helper, a, UP);
                    DuctUnitTransport farEnd = (DuctUnitTransport) ((TileGrid) nether.getBlockEntity(b)).getDuct(DuctToken.TRANSPORT);
                    assertTrue(farEnd != null && farEnd.onWrench(null, UP), "Could not make the nether Viaduct an end point");
                    if (farEnd.getGrid() != null) {
                        farEnd.getGrid().destroyAndRecreate();
                    }
                    // Use the overworld Linking Viaduct, then the nether one.
                    DuctUnitTransportLinking near = (DuctUnitTransportLinking) unit(helper, linkA);
                    DuctUnitTransportLinking far = (DuctUnitTransportLinking) ((TileGrid) nether.getBlockEntity(linkB)).getDuct(DuctToken.TRANSPORT);
                    near.link(player);
                    assertTrue(near.getDimensionalLinkPos() == null, "One use linked the Linking Viaduct");
                    far.link(player);
                    assertTrue(far.getDimensionalLinkPos() != null && far.getDimensionalLinkPos().equals(GlobalPos.of(Level.OVERWORLD, helper.absolutePos(linkA))), "The nether Linking Viaduct did not link to the overworld one");
                    assertTrue(near.getDimensionalLink(false) == far, "The overworld Linking Viaduct is not linked back");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    DuctUnitTransport start = endPoint(helper, a);
                    List<DirectoryEntry> directory = start.getDirectory();
                    assertTrue(directory.size() == 1 && directory.get(0).dimension.equals(Level.NETHER.location()) && directory.get(0).x == b.getX() && directory.get(0).y == b.getY(), "The directory does not list the nether end point: " + directory);

                    ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 3, 1));
                    traveller[0] = stand;
                    assertTrue(start.sendEntityToDest(stand, b.getX(), b.getY(), b.getZ(), Level.NETHER), "The trip to the nether did not start");
                    assertTrue(stand.getVehicle() instanceof EntityTransport && stand.getBbWidth() == EntityTransport.DEFAULT_WIDTH, "The traveller is not riding, shrunk");
                })
                .thenWaitUntil(() -> {
                    Entity there = nether.getEntity(traveller[0].getUUID());
                    assertTrue(there instanceof ArmorStand && !there.isPassenger(), "The traveller has not arrived in the nether");
                    assertNear(there, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, "The traveller in the nether");
                    assertTrue(there.getBbWidth() == 0.5F, "The traveller's size was not restored in the nether");
                    assertTrue(traveller[0].isRemoved(), "The overworld traveller is still there");
                })
                .thenExecute(() -> {
                    ArmorStand there = (ArmorStand) nether.getEntity(traveller[0].getUUID());
                    DuctUnitTransport farEnd = (DuctUnitTransport) ((TileGrid) nether.getBlockEntity(b)).getDuct(DuctToken.TRANSPORT);
                    assertTrue(farEnd.sendEntityToDest(there, absA.getX(), absA.getY(), absA.getZ(), Level.OVERWORLD), "The trip back did not start");
                })
                .thenWaitUntil(() -> {
                    Entity back = overworld.getEntity(traveller[0].getUUID());
                    assertTrue(back instanceof ArmorStand && !back.isPassenger() && !back.isRemoved(), "The traveller has not come back");
                    assertNear(back, absA.getX() + 0.5, absA.getY() + 1, absA.getZ() + 0.5, "The traveller back in the overworld");
                })
                .thenExecute(() -> {
                    Entity back = overworld.getEntity(traveller[0].getUUID());
                    if (back != null) {
                        back.discard();
                    }
                    cleanUp.run();
                })
                .thenSucceed();
    }

}
