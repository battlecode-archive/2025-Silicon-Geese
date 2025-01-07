package generation_two;

import battlecode.common.GameActionException;
import battlecode.common.GameConstants;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;

    public static void wander(RobotController rc) throws GameActionException {

       int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
       int maxDistance = halfSize * halfSize;

       while (wanderTarget == null || rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance) {
          wanderTarget = new MapLocation(Parameters.rng.nextInt(rc.getMapWidth()), Parameters.rng.nextInt(rc.getMapHeight()));
       }
    }

    public static void bugNav(RobotController rc) throws GameActionException {

    }


}
