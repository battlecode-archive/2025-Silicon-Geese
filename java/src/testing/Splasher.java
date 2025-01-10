package testing;

import battlecode.common.*;

public class Splasher {
    public static void runSplasher(RobotController rc) throws GameActionException {
        MapInfo[] surroundings = rc.senseNearbyMapInfos();
        /*
        for (MapInfo mi : surroundings) {
            System.out.println("PaintType of " + mi.getMapLocation() + ": " + mi.getPaint() + "(round " + rc.getRoundNum() + ")");
        }
        */
        System.out.println("LEN OF surroundings: " + surroundings.length);
    }
}
