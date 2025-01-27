package gen_20tuned;

import battlecode.common.*;

import static gen_20tuned.Global.GenericTowerType.*;

public class Util {

    static int prevNumberOfChips = 0;
    static int chipRate = 0;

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

    static boolean[][] resourcePattern = {
            {true, true, false, true, true},
            {true, false, false, false, true},
            {false, false, true, false, false},
            {true, false, false, false, true},
            {true, true, false, true, true}
    };

    public static boolean getTowerPatternColor (MapInfo ruin, MapInfo tile, Global.GenericTowerType towerType){
        MapLocation relLoc = tile.getMapLocation().translate(-ruin.getMapLocation().x, -ruin.getMapLocation().y);

        return switch (towerType) {
            case MONEY -> moneyPattern[2 - relLoc.y][relLoc.x + 2];
            case PAINT -> paintPattern[2 - relLoc.y][relLoc.x + 2];
            default -> defensePattern[2 - relLoc.y][relLoc.x + 2];
        };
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


    /**
     * Returns the tower type to build. Tune distribution here.
     *
     * @param rc
     * @return
     */
    public static Global.GenericTowerType getTypeTowerToBuild(RobotController rc, MapInfo mapInfo) {
        long maxDeltaFromCenterX;
        long maxDeltaFromCenterY;
        if (Global.mapSize < 1000) {
            maxDeltaFromCenterX = Math.round(Global.defenseTowerSpawnDistanceFromCenterSmall * rc.getMapWidth());
            maxDeltaFromCenterY = Math.round(Global.defenseTowerSpawnDistanceFromCenterSmall * rc.getMapHeight());
        }
        else{
            maxDeltaFromCenterX = Math.round(Global.defenseTowerSpawnDistanceFromCenter * rc.getMapWidth());
            maxDeltaFromCenterY = Math.round(Global.defenseTowerSpawnDistanceFromCenter * rc.getMapHeight());
        }
        if (mapInfo != null && Math.abs(mapInfo.getMapLocation().x - Global.mapCenter.x) <= maxDeltaFromCenterX &&
                Math.abs(mapInfo.getMapLocation().y - Global.mapCenter.y) <= maxDeltaFromCenterY) {
            return DEFENSE;
        }
        if (Global.mapSize < Global.maxMapSizeForPaintTowerFirst && rc.getNumberTowers() == 2) return PAINT;

        // table towers | paint | money
        // 2 1 1
        // 3 1 2
        // 4 1 3
        // 5 2 3
        // 6 2 4
        // 7 2 5
        // 8 3 5
        // 9 3 6
        // 10 3 7

        if (rc.getNumberTowers() >= 10 && Global.mapSize <= 1600) return PAINT;

        // ya i know its mod 4 == 0
        if (rc.getNumberTowers() == 4) return PAINT;
        if (rc.getNumberTowers() == 7) return PAINT;
        if (rc.getNumberTowers() == 12) return PAINT;
        if (rc.getNumberTowers() == 16) return PAINT;

        else return MONEY;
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

            return (ri.getTeam() == rc.getTeam())? TileType.ALLY_TOWER : TileType.ENEMY_TOWER;
        }

        // only other possible option
        return mi.isWall()? TileType.WALL : TileType.EMPTY;
    }

    /**
     * Given some location on the map, returns the TRUE, CORRECT color that it should be.
     * (in order to properly build perfectly optimal SRPs)
     * This will always produce the same color given the same coordinates no matter what.
     */
    public static boolean getSRPPaintColor(MapLocation tile, MapLocation center) throws GameActionException{
        MapLocation relLoc = tile.translate(-center.x, -center.y);
        if (relLoc.x < -2 || relLoc.x > 2 || relLoc.y < -2 || relLoc.y > 2) return false;
        return resourcePattern[2 - relLoc.y][relLoc.x + 2];
    }


    // out of use - keeping the function as i dont see a point in removing functionality (trying to keep as modular as possible)
    public static MapLocation getSRPCenter(MapLocation tile) {
        return new MapLocation((tile.x/4)*4 + 2, (tile.y/4)*4 + 2);
    }

    /**
     * Returns true if this `tile` is the center of an SRP pattern.
     */
    public static boolean isSRPCenter(MapLocation tile) {
        return remEuclid(tile.x, 4) == 2 && remEuclid(tile.y, 4) == 2;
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

    /**
     * "Blurs" a location uniformly, basically assigning a chance to return a value thats close to,
     * but not exactly <code>tile</code>.<br>
     * The range of possible values is sampled from a square extending <code>blurSize</code>
     * units in each direction of <code>tile</code>. If some of those are off the map, they
     * will not be picked.
     */
    public static MapLocation blurLocation(RobotController rc, MapLocation tile, int blurSize) {
        int leftBound = Math.max(0, tile.x - blurSize);
        int rightBound = Math.min(rc.getMapWidth(), tile.x + blurSize);

        int bottomBound = Math.max(0, tile.y - blurSize);
        int topBound = Math.min(rc.getMapHeight(), tile.y + blurSize);

        int randX = Global.rng.nextInt(leftBound, rightBound);
        int randY = Global.rng.nextInt(bottomBound, topBound);

        return new MapLocation(randX, randY);
    }

    /**
     * Returns true if it appears that the ruin at this location has some of its requirements
     * filled in with ally paint. This only checks the cloest square from the ruin to us.
     * ALso, assumes <code>ruin</code> is a valid MapLocation that we can see.
     */
    public static boolean isRuinClaimed(RobotController rc, MapLocation ruin) throws GameActionException {
        MapLocation closestTile = ruin.add(ruin.directionTo(rc.getLocation()));
        return rc.senseRobotAtLocation(ruin) != null || (rc.senseRobotAtLocation(ruin) == null && rc.senseMapInfo(closestTile).getPaint().isAlly());
    }
}
