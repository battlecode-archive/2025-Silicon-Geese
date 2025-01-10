package genocide;

import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;

    /**
     * Soldiers only (for now): Stores the last scanned tower, which is the
     * one we return to in order to call for backup upon finding a new ruin to conquer
     */
    static MapLocation closestTower;
    static MapLocation ruinTarget;

    public static void wander(RobotController rc) throws GameActionException {
       if (!rc.isMovementReady()) return;

       int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
       int maxDistance = halfSize * halfSize;

       while (rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance) {
           
       }
    }
}
