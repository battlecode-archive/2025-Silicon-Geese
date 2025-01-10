package generation_3;

import battlecode.common.GameActionException;
import battlecode.common.MapInfo;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

import java.util.HashMap;
import java.util.LinkedList;

public class BoardMemory {

    public static int lastSenseRoundNumber;
    public static MapLocation lastSenseLocation;

    // FUTURE OPTIMIZATION - encode map state in a long linkedlist
    // public static LinkedList<Long> mem;

    public static HashMap<MapLocation, MapInfo> mem = new HashMap<>();

    /**
     * Call this method on every iteration of run&le;robotType&ge;() functions;
     * it doesnt do anything if it determines its not worth it to sense yet
     */
    public static void senseIfShould(RobotController rc) {
        for (MapInfo mi : rc.senseNearbyMapInfos()) {
            mem.put(mi.getMapLocation(), mi);
        }
    }

    /**
     * Returns the proprtion (0 - 1) of squares within sense-range of this robot
     * that are currently of the given type (re-senses).
     */
    public static float proportionOfTypeNearby(RobotController rc, TileType type) throws GameActionException {
        MapInfo[] surroundings = rc.senseNearbyMapInfos();
        int numSqInRange = surroundings.length;
        int numOfType = 0;
        for (MapInfo mi : surroundings) {
            if (Util.getType(rc, mi) == type) {
                numOfType++;
            }
        }
        return ((float) numOfType) / numSqInRange;
    }

}
