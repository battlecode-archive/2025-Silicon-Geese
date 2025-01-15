package gen_12;

import battlecode.common.*;

import static gen_12.Global.GenericTowerType.*;

public class Util {

    // 0, 0 is topleft
    static boolean[][] moneyPattern = {
            {false, true, true, true, false},
            {true, true, false, true, true},
            {true, false, false, false, true},
            {true, true, false, true, true},
            {false, true, true, true, false}
    };

    static boolean[][] paintPattern = {
            {true, false, false, false, true},
            {false, true, false, true, false},
            {false, false, false, false, false},
            {false, true, false, true, false},
            {true, false, false, false, true}
    };

    static boolean[][] defensePattern = {
        {false, false, true, false, false},
        {false, true, true, true, false},
        {true, true, false, true, true},
        {false, true, true, true, false},
        {false, false, true, false, false},
    };

    public static boolean getTowerPatternColor (RobotController rc, MapInfo ruin, MapInfo tile, Global.GenericTowerType towerType){
        MapLocation relLoc = tile.getMapLocation().translate(-ruin.getMapLocation().x, -ruin.getMapLocation().y);
        if (towerType == MONEY){
            return moneyPattern[2 - relLoc.y][relLoc.x + 2];
        } else if (towerType == PAINT){
            return paintPattern[2 - relLoc.y][relLoc.x + 2];
        } else {
            return defensePattern[2 - relLoc.y][relLoc.x + 2];
        }
    }

    public static Global.GenericTowerType getGenericTowerType(RobotController rc){
        if (rc.getType().isTowerType()){
            if (rc.getType() == UnitType.LEVEL_ONE_MONEY_TOWER || rc.getType() == UnitType.LEVEL_TWO_MONEY_TOWER || rc.getType() == UnitType.LEVEL_THREE_MONEY_TOWER){
                return Global.GenericTowerType.MONEY;
            } else if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || rc.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || rc.getType() == UnitType.LEVEL_THREE_PAINT_TOWER){
                return Global.GenericTowerType.PAINT;
            } else if (rc.getType() == UnitType.LEVEL_ONE_DEFENSE_TOWER || rc.getType() == UnitType.LEVEL_TWO_DEFENSE_TOWER || rc.getType() == UnitType.LEVEL_THREE_DEFENSE_TOWER){
                return Global.GenericTowerType.DEFENSE;
            }
        }

        return NONE;

    }


    // for team a cuz they suck



    /**
     * Returns the tower type to build. Tune distribution here.
     *
     * @param rc
     * @return
     */
    public static Global.GenericTowerType getTypeTowerToBuild(RobotController rc, MapInfo mapInfo) {

        if (rc.getMapHeight() * rc.getMapWidth() < 500 && mapInfo.getMapLocation().distanceSquaredTo(new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2))<36){
            return DEFENSE;
        }

        // first tower will be money
        if (rc.getNumberTowers() < 5){
            if (rc.getNumberTowers() == 4){
                return PAINT;
            } else {
                return MONEY;
            }
        }
        else {
            if (rc.getNumberTowers() < 15){
                return MONEY;
            } else {
                return PAINT;
            }
        }
    }

    /** returns positive remainder */
    public static int remEuclid(int num, int mod) {
        return num >= 0? num % mod : num % mod + mod;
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

    /**
     * Given some location on the map, returns the TRUE, CORRECT color that it should be.
     * (in order to properly build perfectly optimal SRPs)
     * This will always produce the same color given the same coordinates no matter what.
     */
    public static boolean getSRPPaintColor( MapLocation tile) throws GameActionException{
//        if (tile.x <= 4 || tile.x >= rc.getMapWidth()-1-5){
//
//        }
//
//        if (tile.x )


        // special center-square case: return false (primary)
        if (remEuclid(tile.x + 3 * tile.y, 10) == 6) {
            return false;
        }

        return (tile.x + tile.y) % 2 == 0; // sum is odd (sum%2=1): return primary(false)
    }

    public static MapLocation getSRPCenter(MapLocation tile) {
        return new MapLocation((tile.x/4)*4 + 2, (tile.y/4)*4 + 2);
    }

    /**
     * Returns true if this `tile` is the center of an SRP pattern.
     */
    public static boolean isSRPCenter(MapLocation tile) {
        return remEuclid(tile.x + 3 * tile.y, 10) == 6;
    }

    /**
     * Return an array of MapLocations of the centers of all the SRPs that `tile`
     * belongs to. This is because almost every tile belongs to multiple SRPs (overlap)
     * It is not guaranteed that all of these SRPs are fully complete, tho
     */
    public static MapLocation[] getSRPCenters(MapLocation tile) {
        // old: return new MapLocation((tile.x/4)*4 + 2, (tile.y/4)*4 + 2);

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
    }


    public static MapLocation srpFinder3000(RobotController rc, MapInfo[] mapInfos) throws GameActionException{
        MapInfo alreadyMarked = null;
        for (MapInfo mi : mapInfos){
            if (mi.getMark() == PaintType.ALLY_PRIMARY){
                alreadyMarked = mi;
            }
        }


        return null;

    }

}
