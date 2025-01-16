package refactor_att2;

import battlecode.common.GameActionException;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import battlecode.common.UnitType;
import refactor_att1.Navigation;

public class Refill {

    /** stores a good location to retreat/refill at */
    public static RobotInfo nearbyRefillTower;

    /** Used to trigger a refill right after finishing a new tower (so we can chain) */
    public static boolean overrideRefill;

    /**
     * Attempt to refill if at a good tower.
     *
     * Returns true if we are currently "retreating" (moving toward that refill tower), false if we are not.
     */
    public static boolean attemptRefill(RobotController rc, boolean tryToSafelyMove) throws GameActionException {
        if (nearbyRefillTower != null) {
            rc.setIndicatorString("[attemptRefill] target@" + nearbyRefillTower.getLocation());
            int distance = rc.getLocation().distanceSquaredTo(nearbyRefillTower.getLocation());

            // if low paint
            if (rc.getPaint() < rc.getType().paintCapacity / 4 ||
                (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {

                // get updated instance of tower object
                if (rc.canSenseLocation(nearbyRefillTower.getLocation())){
                    if (rc.canSenseRobotAtLocation(nearbyRefillTower.getLocation())){
                        nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                        if (nearbyRefillTower == null) {
                            return false;
                        }
                    } else {
                        nearbyRefillTower = null;
                        return false;
                    }
                }

                // if refillTower has paint/can generate more, AND cant transfer paint to us (IDFK WHY THIS IS HERE)
                if ((nearbyRefillTower.getPaintAmount() > 0 || nearbyRefillTower.getType() == UnitType.LEVEL_ONE_PAINT_TOWER)
                        && !rc.canTransferPaint(nearbyRefillTower.getLocation(), -1)) {

                    if (rc.isMovementReady() && distance > 2) {
                        if (tryToSafelyMove){
                            if (refactor_att1.Navigation.bugNavMopperScaredyCat(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("going to refill (allyOnly) @ " + nearbyRefillTower.getLocation());
                                return true;
                            }
                            else if (refactor_att1.Navigation.bugNavAvoidEnemy(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("going to refill (avoidEnemy) @ " + nearbyRefillTower.getLocation());
                                return true;
                            } else if (refactor_att1.Navigation.bugNav(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("going to refill (no restrict.) @ " + nearbyRefillTower.getLocation());
                                return true;
                            } else {
                                rc.setIndicatorString("attemptRefill: FAILED to move to refill!");
                            }
                        } else {
                            if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("[trySafelyMove=false]: going to refill @ " + nearbyRefillTower.getLocation());
                                return true;
                            } else {
                                rc.setIndicatorString("[trySafelyMove=false] going to refill @ " + nearbyRefillTower.getLocation() + " FAILED");
                            }
                        }

                    } else {
                        return true;
                    }
                }
                else {
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    if (nearbyRefillTower == null) {
                        return false;
                    }

                    int transferAmount;
                    if (!overrideRefill){
                        transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), nearbyRefillTower.getPaintAmount());
                    } else {
                        transferAmount = Math.min(50, nearbyRefillTower.getPaintAmount());
                    }

                    if (rc.canTransferPaint(nearbyRefillTower.getLocation(), -transferAmount)) {
                        rc.transferPaint(nearbyRefillTower.getLocation(), -transferAmount);                    }
                    if (nearbyRefillTower.getPaintAmount() < 50 && nearbyRefillTower.getType() != UnitType.LEVEL_ONE_PAINT_TOWER) {
                        nearbyRefillTower = null;
                        return false;
                    }
                    overrideRefill = false;
                    return true;
                }
            }
            else {
                overrideRefill = false;
            }
        }

        return false;
    }

    /**
     * Scans for nearby towers and updates the current designated refill tower if it should. Meant to run last.
     */
    public static void scanRefillTower(RobotController rc) throws GameActionException {
        RobotInfo newTower = null;
        for (RobotInfo ri : Surroundings.cachedNearbyRobots) {
            // if is an ally tower:
            if (ri.getType().isTowerType() && ri.getTeam() == rc.getTeam()) {
                if (ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER /*&& ri.getPaintAmount() > 50   try to keep paint tower? */ ) {
                    newTower = ri;
                    break; // good enough i think
                } else if (newTower == null && ri.getPaintAmount() > 50) {
                    newTower = ri;
                }
            }
        }

        if (newTower != null) {
            nearbyRefillTower = newTower;
        }
    }
}
