package gen_o1;

import battlecode.common.*;

public class Surroundings {
    /** round num when `cachedSurroundings` was last updated` */
    public static int lastRoundCached;

    /** Stores the location which `cachedSurroundings` was sensed from */
    public static MapLocation locationCachedFrom;

    /** 9x9 array centered on the location we cached from (which is index 40). index 0 starts at topleft tile */
    public static MapInfo[] cachedSurroundings = new MapInfo[81];

    /** the raw return value of senseNearbyMapInfos. should always be in sync with `cachedSurroundings`. */
    public static MapInfo[] rawSensedSurroundings;

    /** Stores the raw RobotInfo[] returned by senseNearbyRobots, fetched at the beginning of our turn */
    public static RobotInfo[] cachedNearbyRobots;

    public static MapLocation[] cachedNearbyRuins;

    /**
     * updates the static field `cachedSurroundings`.
     * For splashers: <br>
     *  - try to run once per round. cachedSurroundings is then used for
     *  the evaluating attacks thing cuz senseNearbyMapInfos is unreliable
     */
    public static void updateCachedSurroundings(RobotController rc) throws GameActionException {
        MapLocation currLocation = rc.getLocation();

        // necessary evil waste of bytecode SADGE
        // if (cachedSurroundings.length < 81)

        MapInfo[] mis = rc.senseNearbyMapInfos();

        // if we are near the edge of the map, mis will not have max length 69.
        if (mis.length < 69) {
            cachedSurroundings = new MapInfo[81];
        }

        rawSensedSurroundings = mis;

        for (int i = mis.length; --i >= 0;) {
            cachedSurroundings[
                    40
                    - 9*(mis[i].getMapLocation().y - currLocation.y)
                    + mis[i].getMapLocation().x - currLocation.x
                    ] = mis[i];
        }

        lastRoundCached = rc.getRoundNum();
        locationCachedFrom = rc.getLocation();
    }

    public static void updateRawSensedSurroundingsONLY(RobotController rc) {
        rawSensedSurroundings = rc.senseNearbyMapInfos();
    }

    public static void updateCachedNearbyRuins(RobotController rc) throws GameActionException {
        cachedNearbyRuins = rc.senseNearbyRuins(-1);
    }

    /**
     * Literally does nothing other than set <code>cachedNearbyRobots = rc.senseNearbyRobots()</code> (as of now)
     */
    public static void updateCachedNearbyRobots(RobotController rc) {
        cachedNearbyRobots = rc.senseNearbyRobots();
    }

    /**
     * just calls both updateCachedSurroundings and updateCachedNearbyRobots.
     * <br>Probably just call this at the beginning of every round, unless
     * something requires non-updated surroundings info for some reason???
     */
    public static void senseStuff(RobotController rc) throws GameActionException {
        // int i1 = Clock.getBytecodeNum();
        updateCachedSurroundings(rc);

        // if (rc.getRoundNum() == 200) {
        //     System.out.println("bytecode for updateCachedSurr: " + (Clock.getBytecodeNum() - i1));
        // }

        updateCachedNearbyRobots(rc);
    }

    /**
     * Returns the currently cached <code>MapInfo</code> given some distances dx and dy
     * away from the center of the cache.<br>
     * For example, calling getCachedTileAt(-1, -1) returns the tile 1 unit SOUTHWEST
     * from the center of the 9x9 square of cached tiles.
     * <br>
     * This func does not check for out of bounds, dont do that pls
     *
     * @param dx how far right in tiles
     * @param dy how far left in tiles
     */
    public static MapInfo getCachedTileAt(int dx, int dy) {
        return cachedSurroundings[40 + 9*dy + dx];
    }

    /** Returns an int array <code>[# enemy tiles, # empty tiles]</code> within <code>rawSensedSurroundings</code> */
    public static int[] getNumEnemyAndEmptyTiles() {
        int numEnemy = 0;
        int numEmpty = 0;

        for (int i = rawSensedSurroundings.length; --i >= 0;) {
            switch (rawSensedSurroundings[i].getPaint()) {
                case ENEMY_PRIMARY, ENEMY_SECONDARY:
                    numEnemy++;
                    break;
                case EMPTY:
                    numEmpty++;
                    break;
            }
            // if (paintType.isEnemy()) ret[0]++;
            // else if (paintType == PaintType.EMPTY) ret[1]++;
        }

        return new int[] {numEnemy, numEmpty};
    }
}