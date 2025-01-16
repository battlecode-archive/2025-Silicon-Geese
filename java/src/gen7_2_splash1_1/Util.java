package gen7_2_splash1_1;

import battlecode.common.*;

public class Util {


    // not working rn because patterns are different for each tower
    // so if there is a way that we can tell soldiers which tower is being built
    // then it could work otherwise

    // maybe somehow hash the location of ruin as an id to the tower it would become
    public static boolean getRuinPaintMarkNeeded(MapInfo toBePainted, MapInfo ruin) {
        MapLocation relativeLoc = new MapLocation(toBePainted.getMapLocation().x - ruin.getMapLocation().x, toBePainted.getMapLocation().y - ruin.getMapLocation().y);

        if (!toBePainted.getMapLocation().isWithinDistanceSquared(ruin.getMapLocation(), 8)){
            return false;
        }

        if (relativeLoc.x == relativeLoc.y) {
            return true;
        } else if (relativeLoc.x == -relativeLoc.y) {
            return true;
        } else {
            return false;
        }

    }

    public static boolean checkIfLastTileInPattern(MapInfo toBePainted, MapInfo ruin) {
        MapLocation relativeLoc = new MapLocation(toBePainted.getMapLocation().x - ruin.getMapLocation().x, toBePainted.getMapLocation().y - ruin.getMapLocation().y);
        return relativeLoc.x == 2 && relativeLoc.y == 2;
    }

    // its a function so that we can tune distribution later
    // rn wont contain tuning
    public static UnitType getTypeTowerToBuild(RobotController rc) {

        if (rc.getMoney() > 3000) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }

        double towerType = Parameters.rng.nextDouble();
        if (towerType < .4) return UnitType.LEVEL_ONE_PAINT_TOWER;
        else return UnitType.LEVEL_ONE_MONEY_TOWER;
    }

    /**
     * Given some location on the map, returns the TRUE, CORRECT color that it should be.
     * (in order to properly build perfectly optimal SRPs)
     * This will always produce the same color given the same coordinates no matter what.
     */
    public static boolean getSRPPaintColor(MapLocation tile) {
        // special center-square case: return false (primary)
        if (remEuclid(tile.x + 3 * tile.y, 10) == 6) {
            return false;
        }

        return (tile.x + tile.y) % 2 == 0; // sum is odd (sum%2=1): return primary(false)
    }

    /**
     * returns true if a splasher whose attack is centered at `tile` should
     * attack with secondary color instead of primary. Use secondary when
     * x%4 and y%4 are one of these pairs: (1,1), (3,1), (3,3), (1,3)
     */
    public static boolean shouldSplasherUseSecondaryColor(MapLocation tile) {
        int xMod4 = tile.x % 4;
        int yMod4 = tile.y % 4;
        return (
            (xMod4 == 1 && yMod4 == 1) ||
            (xMod4 == 3 && yMod4 == 1) ||
            (xMod4 == 1 && yMod4 == 3) ||
            (xMod4 == 3 && yMod4 == 3)
        );
    }

    /**
     * Return an array of MapLocations of the centers of all the SRPs that `tile`
     * belongs to. This is because almost every tile belongs to multiple SRPs (overlap)
     * It is not guaranteed that all of these SRPs are fully complete, tho
     */
    public static MapLocation getSRPCenter(MapLocation tile) {
        return new MapLocation((tile.x/4)*4 + 2, (tile.y/4)*4 + 2);

        /*
        // hardcoded. deal with it
        return switch (remEuclid(tile.x - 3 * tile.y, 10)) {
            case 0 -> new MapLocation[]{
                    tile.add(Direction.NORTHWEST),
                    tile.add(Direction.NORTHEAST).add(Direction.NORTHEAST),
                    tile.add(Direction.SOUTH).add(Direction.SOUTH),
            };
            case 1 -> new MapLocation[]{
                    tile.add(Direction.WEST).add(Direction.NORTHWEST),
                    tile.add(Direction.NORTH).add(Direction.NORTHEAST),
                    tile.add(Direction.EAST).add(Direction.SOUTHEAST),
                    tile.add(Direction.SOUTH).add(Direction.SOUTHWEST),
            };
            case 2 -> new MapLocation[]{
                    tile.add(Direction.SOUTHEAST),
                    tile.add(Direction.SOUTHWEST).add(Direction.SOUTHWEST),
                    tile.add(Direction.NORTH).add(Direction.NORTH),
            };
            case 3 -> new MapLocation[]{
                    tile.add(Direction.SOUTH),
                    tile.add(Direction.NORTH).add(Direction.NORTHWEST),
            };
            case 4 -> new MapLocation[]{
                    tile.add(Direction.SOUTHWEST),
                    tile.add(Direction.NORTHWEST).add(Direction.NORTHWEST),
                    tile.add(Direction.EAST).add(Direction.EAST)
            };
            case 5 -> new MapLocation[]{
                    tile.add(Direction.WEST).add(Direction.SOUTHWEST),
                    tile.add(Direction.EAST),
            };
            case 6 -> new MapLocation[]{
                    tile.add(Direction.CENTER)
            };
            case 7 -> new MapLocation[]{
                    tile.add(Direction.WEST),
                    tile.add(Direction.EAST).add(Direction.NORTHEAST),
            };
            case 8 -> new MapLocation[]{
                    tile.add(Direction.WEST).add(Direction.WEST),
                    tile.add(Direction.NORTHEAST),
                    tile.add(Direction.SOUTHEAST).add(Direction.SOUTHEAST)
            };
            default -> // 9
                    new MapLocation[]{
                            tile.add(Direction.NORTH),
                            tile.add(Direction.SOUTH).add(Direction.SOUTHEAST),
                    };
        };
        */
    }

    /** returns positive remainder */
    public static int remEuclid(int num, int mod) {
        return num >= 0? num % mod : num % mod + mod;
    }

    public static TileType getTileType(RobotController rc, MapInfo mi) throws GameActionException {

        if (mi == null) return null;

        MapLocation ml = mi.getMapLocation();

        switch (mi.getPaint()) {
            case ALLY_PRIMARY: return TileType.ALLY_PRIMARY;
            case ALLY_SECONDARY: return TileType.ALLY_SECONDARY;
            case ENEMY_PRIMARY, ENEMY_SECONDARY: return TileType.ENEMY_COLOR;
            default: break;
        }

        // should be an unpaintable tile here
        if (mi.hasRuin()) {
            RobotInfo ri = rc.senseRobotAtLocation(ml);
            if (ri == null) {
                return TileType.RUIN;
            }

            // code reaches here -> must be a tower
            // sense nearby robots on our team.
            // if none of them are at `ml`, then we know its an enemy tower
            // vice versa for our towers
            RobotInfo[] nearbyAllyRobots = rc.senseNearbyRobots(20, rc.getTeam());
            for (RobotInfo r : nearbyAllyRobots) {
                if (r.getLocation().equals(ml)) {
                    return TileType.ALLY_TOWER;
                }
            }
            return TileType.ENEMY_TOWER;
        }

        // only other possible option
        return mi.isWall()? TileType.WALL : TileType.EMPTY;
    }

}
