package generation_one;

import battlecode.common.GameActionException;
import battlecode.common.GameConstants;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;
    public static void wander(RobotController rc) throws GameActionException {
       if (!rc.isMovementReady()) return;

       int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
       int maxDistance = halfSize * halfSize;

       while (rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance) {
           
       }
    }
}
