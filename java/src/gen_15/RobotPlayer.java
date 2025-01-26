package gen_15;

import battlecode.common.*;

public class RobotPlayer {

    static int turnCount = 0;

    static RobotInfo nearbyRefillTower;
    static RobotInfo fallbackPaintRefillTower;

    public static boolean refilling;

    // if soldier builds a tower, why not request a refill immediately?
    public static boolean overrideRefill;



    public static void run(RobotController rc) throws GameActionException {
        Navigation.spawnLocation = rc.getLocation();
        Navigation.wanderTarget = Navigation.spawnLocation;

//        if (rc.getRoundNum() > 10) rc.resign();

        // for initializers (they run once only in the beginning)
        if (turnCount < 1){
            switch (rc.getType()){
                case SPLASHER:
                    Splasher.initSplasher(rc); break;
                case SOLDIER:
                    Soldier.initSoldier(rc, false); break;
                case MOPPER:
                    break;
                default: Tower.initTower(rc); break;
            }
        }

        while (true) {
            try {
                switch (rc.getType()){
                    case SPLASHER:
                        Splasher.runSplasher(rc); break;
                    case SOLDIER:
                        Soldier.runSoldier(rc); break;
                    case MOPPER:
                        Mopper.runMopper(rc); break;
                    default: Tower.runTower(rc); break;
                }
            }
            catch (GameActionException e) {

                System.out.println("GameActionException");
                e.printStackTrace();


                System.out.println("Exception");
                e.printStackTrace();

            } finally {
                turnCount += 1;
                Clock.yield();
            }
        }
    }

    public static boolean attemptRefill(RobotController rc, int paintRefillTrigger, int paintRefillStopper, boolean tryToSafelyMove) throws GameActionException {
        if (nearbyRefillTower != null) {

            int distance = rc.getLocation().distanceSquaredTo(nearbyRefillTower.getLocation());

            if (refilling || rc.getPaint() < paintRefillTrigger || (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {
//                rc.setIndicatorString("Trying refill " + nearbyRefillTower.getLocation().toString());
                if (rc.canSenseLocation(nearbyRefillTower.getLocation())){
                    if (rc.canSenseRobotAtLocation(nearbyRefillTower.getLocation())){
                        nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    } else {
                        nearbyRefillTower = fallbackPaintRefillTower;
//                        rc.setIndicatorString("nearbyRefillTower gone!");
                        refilling = false;
                        return false;
                    }
                }
                if ((nearbyRefillTower.getPaintAmount() > 0 || nearbyRefillTower.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) && distance > 2) {
                    if (rc.isMovementReady() && distance > 2) {
                        if (tryToSafelyMove){
                            if (Navigation.bugNavMopperScaredyCat(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("moving to refill only ally!");
                                refilling = true;
                                return true;
                            }
                            else if (Navigation.bugNavAvoidEnemy(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("Moving to refill avoid enemy!");
                                refilling = true;
                                return true;
                            }
                            else if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())){
                                rc.setIndicatorString("Moving to refill zero restrictions!");
                                refilling = true;
                                return true;
                            }
                            else {
                                rc.setIndicatorString("failed to move to refill!");
                            }
                        } else {
                            if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())){
                                 rc.setIndicatorString("Moving to refill!");
                                refilling = true;
                                 return true;
                            } else {
                                rc.setIndicatorString("failed to move to refill!");
                            }
                        }
                    } else {
                        refilling = true;
                        return true;
                    }
                } else {
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    int transferAmount;
                    if (!overrideRefill){
                        transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), nearbyRefillTower.getPaintAmount());
                    } else {
                        transferAmount = Math.min(50, nearbyRefillTower.getPaintAmount());
                    }

                    if (rc.canTransferPaint(nearbyRefillTower.getLocation(), -transferAmount)) {
                        rc.transferPaint(nearbyRefillTower.getLocation(), -transferAmount);
                    }

                    MapLocation bee = rc.getLocation().subtract(rc.getLocation().directionTo(nearbyRefillTower.getLocation()));
                    if (tryToSafelyMove){
                        if (Navigation.bugNavMopperScaredyCat(rc, bee)){
                            rc.setIndicatorString("moving away refill!");
                        }
                        else if (Navigation.bugNavAvoidEnemy(rc, bee)){
                            rc.setIndicatorString("moving away refill!");
                        }
                        else if (Navigation.bugNav(rc, bee)){
                            rc.setIndicatorString("moving away refill!");
                        }
                        else {
                            rc.setIndicatorString("moving away refill!");
                        }
                    } else {
                        if (Navigation.bugNav(rc, bee)){
                            rc.setIndicatorString("moving away refill!");
                        } else {
                            rc.setIndicatorString("moving away refill!");
                        }
                    }

                    if (nearbyRefillTower.getPaintAmount() < 50 && nearbyRefillTower.getType() != UnitType.LEVEL_ONE_PAINT_TOWER) {
                        nearbyRefillTower = fallbackPaintRefillTower == null ? null : fallbackPaintRefillTower;
                    }


                    overrideRefill = false;

                    if (rc.getPaint() > paintRefillStopper){
                        refilling = false;
                    }

                    return false;
                }
//                System.out.println("failed refil");
            }else {
                refilling = false;
                overrideRefill = false;
            }
        }

        refilling = false;
        return false;
    }


    /**
     * Scans for nearby towers and updates the current designated refill tower if it should. Meant to run last.
     * @param rc robot controller
     * @throws GameActionException
     */
    public static void scanRefillTower(RobotController rc) throws GameActionException {
        RobotInfo newTower = null;
        RobotInfo[] ris = rc.senseNearbyRobots();
        for (RobotInfo ri : ris) {
            if (ri.getType().isTowerType()) {
                if (ri.getTeam() == rc.getTeam() && ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER /*&& ri.getPaintAmount() > 50   try to keep paint tower? */ ) {
                    fallbackPaintRefillTower = ri;
                    newTower = ri;
                }
                else if (newTower == null && ri.getTeam() == rc.getTeam()) {
                    // TODO: what if we only refill from money towers if there low enough that they cant contribute more units?
                    if (ri.getPaintAmount() > 50) {
                        newTower = ri;
                    }
                }
            }
        }

        if (newTower != null) {
            nearbyRefillTower = newTower;
        }
    }

    public static boolean canAttackSafely(RobotController rc, MapLocation loc) throws GameActionException {
        if (rc.getPaint() <= Global.attackPaintThreshold) return false;
        return rc.canAttack(loc);
    }

}
