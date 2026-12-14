package cofh.thermaldynamics.duct.item;

import net.minecraft.network.FriendlyByteBuf;
import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.Route;
import cofh.thermaldynamics.multiblock.RouteCache;
import cofh.thermaldynamics.util.TickHandlerClient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class TravelingItem {

    public ItemStack stack;

    public byte progress;
    public byte direction;
    public byte oldDirection;
    public Route myPath;
    public boolean goingToStuff = false;
    public int startX;
    public int startY;
    public int startZ;
    public int destX;
    public int destY;
    public int destZ;
    public boolean mustGoToDest = false;
    public boolean hasDest = false;
    public boolean reRoute = false;
    public StackMap.ItemEntry stackItemEntry;

    public boolean shouldDie = false;
    public int step;

    public TravelingItem(ItemStack theItem, IGridTile<DuctUnitItem, GridItem> start, Route itemPath, byte oldDirection, byte speed) {

        this(theItem, start.x(), start.y(), start.z(), itemPath, oldDirection, speed);
    }

    public TravelingItem(ItemStack theItem, int xCoord, int yCoord, int zCoord, Route itemPath, byte oldDirection, byte speed) {

        progress = 0;
        direction = itemPath.getNextDirection();
        myPath = itemPath;

        startX = xCoord;
        startY = yCoord;
        startZ = zCoord;
        stack = theItem;
        this.oldDirection = oldDirection;
        this.step = speed;

        if (myPath != null && myPath.endPoint != null) {
            destX = myPath.endPoint.x();
            destY = myPath.endPoint.y();
            destZ = myPath.endPoint.z();
            hasDest = true;
        }
    }

    // Client Only
    public TravelingItem(byte progress, byte direction, byte oldDirection, ItemStack theItem, DuctUnitItem homeTile, byte step) {

        this.progress = progress;
        this.direction = direction;
        this.oldDirection = oldDirection;
        stack = theItem;
        this.step = step;
    }

    public TravelingItem(CompoundTag theNBT) {

        stack = ItemStack.of(theNBT.getCompound("stack"));

        progress = theNBT.getByte("progress");
        direction = theNBT.getByte("direction");
        oldDirection = theNBT.getByte("oldDir");
        goingToStuff = theNBT.getBoolean("gts");

        if (theNBT.contains("destX")) {
            hasDest = true;
            destX = theNBT.getInt("destX");
            destY = theNBT.getInt("destY");
            destZ = theNBT.getInt("destZ");
            mustGoToDest = theNBT.getBoolean("mustGo");
        }

        step = theNBT.getByte("step");

        startX = theNBT.getInt("startX");
        startY = theNBT.getInt("startY");
        startZ = theNBT.getInt("startZ");

        if (theNBT.contains("route", 7)) {
            myPath = new Route(theNBT.getByteArray("route"));
        }
    }

    public static TravelingItem fromPacket(FriendlyByteBuf payload, DuctUnitItem homeTile) {

        return new TravelingItem(payload.readByte(), payload.readByte(), payload.readByte(), payload.readItem(), homeTile, payload.readByte());
    }

    public void tickForward(DuctUnitItem homeTile) {

        progress += step;

        if (myPath == null) {
            bounceItem(homeTile);
        } else if (progress >= homeTile.getDuctLength()) {
            progress %= homeTile.getDuctLength();
            advanceTile(homeTile);
        } else if (progress >= homeTile.getPipeHalfLength() && progress - step < homeTile.getPipeHalfLength()) {
            if (reRoute || homeTile.getRenderConnectionType(direction) == BlockDuct.ConnectionType.NONE) {
                bounceItem(homeTile);
            }
        }
    }

    public void advanceTile(DuctUnitItem homeTile) {

        DuctUnitItem newHome = homeTile.getConnectedSide(direction);
        if (newHome != null) {
            if (newHome.ductCache[direction ^ 1] != null) {
                homeTile.removeItem(this, false);
                newHome.transferItem(this);
                if (myPath.hasNextDirection()) {
                    oldDirection = direction;
                    direction = myPath.getNextDirection();
                } else {
                    reRoute = true;
                }
            }
        } else if (homeTile.isOutput(direction) && homeTile.parent.getConnectionType(direction).allowTransfer) {
            stack.setCount(homeTile.insertIntoInventory(stack.copy(), direction));

            if (stack.getCount() > 0) {
                bounceItem(homeTile);
                return;
            }
            homeTile.removeItem(this, true);
        } else if (homeTile.isInput(direction) && goingToStuff) {
            if (homeTile.canStuffItem()) {
                goingToStuff = false;
                homeTile.stuffItem(this);
                homeTile.removeItem(this, true);
            } else {
                goingToStuff = false;
                bounceItem(homeTile);
            }
        } else {
            bounceItem(homeTile);
        }
    }

    public void bounceItem(DuctUnitItem homeTile) {

        RouteCache<DuctUnitItem, GridItem> routes = homeTile.getCache();

        reRoute = false;

        if (hasDest) {
            for (Route<DuctUnitItem, GridItem> aRoute : routes.outputRoutes) {
                if (aRoute.endPoint.isNode() && aRoute.endPoint.x() == destX && aRoute.endPoint.y() == destY && aRoute.endPoint.z() == destZ) {
                    for (byte side = 0; side < 6; side++) {
                        if (aRoute.endPoint.canRouteItem(stack, side) != -1) {
                            myPath = aRoute.copy();
                            myPath.pathDirections.add(side);
                            oldDirection = (byte) (direction ^ 1);
                            direction = myPath.getNextDirection();
                            homeTile.hasChanged = true;
                            return;
                        }
                    }
                }
            }
            if (homeTile.ticksExisted < DuctUnitItem.MAX_TICKS_EXISTED_BEFORE_FIND_ALT) {
                return;
            }
        }

        if (!hasDest || (!mustGoToDest && hasDest)) {
            for (Route<DuctUnitItem, GridItem> aRoute : routes.outputRoutes) {
                if (aRoute.endPoint.isNode()) {
                    for (byte side = 0; side < 6; side++) {
                        if (aRoute.endPoint.canRouteItem(stack, side) != -1) {
                            myPath = aRoute.copy();
                            myPath.pathDirections.add(side);
                            oldDirection = (byte) (direction ^ 1);
                            direction = myPath.getNextDirection();
                            homeTile.hasChanged = true;
                            hasDest = true;
                            destX = myPath.endPoint.x();
                            destY = myPath.endPoint.y();
                            destZ = myPath.endPoint.z();
                            return;
                        }
                    }
                }
            }
        }

        if (homeTile.ticksExisted <= DuctUnitItem.MAX_TICKS_EXISTED_BEFORE_STUFF) {
            return;
        }

        // Failed to find an exit
        if (homeTile.acceptingStuff()) {
            byte d = homeTile.getStuffedSide();
            if (d == direction) {
                homeTile.stuffItem(this);
                homeTile.removeItem(this, true);
            } else {
                myPath = new Route(homeTile);
                myPath.pathDirections.add(myPath.endPoint.getStuffedSide());
                oldDirection = (byte) (direction ^ 1);
                direction = myPath.getNextDirection();
                homeTile.hasChanged = true;
            }
        } else {
            Route stuffedRoute = getStuffedRoute(routes);
            if (stuffedRoute != null) {
                goingToStuff = true;
                myPath = stuffedRoute;
                myPath.pathDirections.add(myPath.endPoint.getStuffedSide());
                oldDirection = (byte) (direction ^ 1);
                direction = myPath.getNextDirection();
                homeTile.hasChanged = true;
            } else if (homeTile.ticksExisted == DuctUnitItem.MAX_TICKS_EXISTED_BEFORE_DUMP) {
                Utils.dropItemStackIntoWorld(stack, homeTile.world(), Vec3.atCenterOf(homeTile.pos()));
                homeTile.removeItem(this, true);
            }
        }
    }

    public Route getStuffedRoute(RouteCache<?, ?> homeTile) {

        if (homeTile.stuffableRoutes.isEmpty()) {
            return null;
        }
        Route backup = null;
        for (Route aRoute : homeTile.stuffableRoutes) {
            if (aRoute.endPoint.acceptingStuff()) {
                if (backup == null) {
                    backup = aRoute.copy();
                }
                if (aRoute.endPoint.x() == startX && aRoute.endPoint.y() == startY && aRoute.endPoint.z() == startZ) {
                    return aRoute.copy();
                }
            }
        }
        return backup;
    }

    public void tickClientForward(DuctUnitItem homeTile) {

        progress += step;

        if (progress >= homeTile.getDuctLength()) {
            progress %= homeTile.getDuctLength();

            if (shouldDie) {
                homeTile.removeItem(this, true);
            } else {
                homeTile.removeItem(this, false);
                shouldDie = true;
                BlockEntity newTile = homeTile.parent.getAdjacentTileEntity(direction);
                if (newTile instanceof IDuctHolder) {
                    DuctUnitItem itemDuct = ((IDuctHolder) newTile).getDuct(DuctToken.ITEMS);
                    if (itemDuct != null) {
                        oldDirection = direction;
                        itemDuct.myItems.add(this);
                        if (!TickHandlerClient.tickBlocks.contains(itemDuct) && !TickHandlerClient.tickBlocksToAdd.contains(itemDuct)) {
                            TickHandlerClient.tickBlocksToAdd.add(itemDuct);
                        }
                    }
                }
            }
        }
    }

    public void writePacket(FriendlyByteBuf myPayload) {

        myPayload.writeByte(progress);
        myPayload.writeByte(direction);
        myPayload.writeByte(oldDirection);
        myPayload.writeItem(stack);
        myPayload.writeByte(step);
    }

    public void toNBT(CompoundTag theNBT) {

        theNBT.put("stack", stack.save(new CompoundTag()));

        theNBT.putByte("progress", progress);
        theNBT.putByte("direction", direction);
        theNBT.putByte("oldDir", oldDirection);
        theNBT.putBoolean("gts", goingToStuff);

        theNBT.putInt("step", step);

        if (hasDest) {
            theNBT.putInt("destX", destX);
            theNBT.putInt("destY", destY);
            theNBT.putInt("destZ", destZ);
            theNBT.putBoolean("mustGo", mustGoToDest);
        }
        theNBT.putInt("startX", startX);
        theNBT.putInt("startY", startY);
        theNBT.putInt("startZ", startZ);

        if (myPath != null) {
            theNBT.putByteArray("route", myPath.toByteArray());
        }
    }

    // DOWN, UP, NORTH, SOUTH, WEST, EAST

    public BlockPos getDest() {

        if (myPath == null) {
            return null;
        }
        if (myPath.dest == null) {
            if (myPath.endPoint == null) {
                if (!hasDest) {
                    return null;
                }
                myPath.dest = (new BlockPos(destX, destY, destZ).relative(Direction.values()[getLastSide()]));
            } else {
                myPath.dest = (new BlockPos(myPath.endPoint.x(), myPath.endPoint.y(), myPath.endPoint.z())).relative(Direction.values()[getLastSide()]);
            }

        }
        return myPath.dest;
    }

    public StackMap.ItemEntry getStackEntry() {

        if (stack.isEmpty()) {
            return null;
        }
        if (stackItemEntry == null || stackItemEntry.side != getLastSide()) {
            stackItemEntry = new StackMap.ItemEntry(stack, getLastSide());
        }
        return stackItemEntry;
    }

    public int getLastSide() {

        return myPath.pathDirections.isEmpty() ? direction : myPath.getLastSide();
    }

}
