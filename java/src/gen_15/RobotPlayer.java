package gen_15;

import battlecode.common.*;

public class RobotPlayer {

    static int turnCount = 0;

    // if soldier builds a tower, why not request a refill immediately?
    public static boolean overrideRefill;

    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws GameActionException {
        Navigation.spawnLocation = rc.getLocation();
        Navigation.wanderTarget = Navigation.spawnLocation;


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

    public static boolean attemptRefill(RobotController rc, boolean tryToSafelyMove) throws GameActionException {

        if (Memory.nearbyRefillTower == null) {
            Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
        }
        if (Memory.nearbyRefillTower != null) {
            rc.setIndicatorString("[attRfl]: " + Memory.nearbyRefillTower);
            int distance = rc.getLocation().distanceSquaredTo(Memory.nearbyRefillTower);

            RobotInfo towerWeAreUsing = null;

            // System.out.println((rc.getPaint() < rc.getType().paintCapacity / 4) + " || " +  (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2));
            if (rc.getPaint() < rc.getType().paintCapacity / 4 || (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {

                // update reference to tower
                if (rc.canSenseRobotAtLocation(Memory.nearbyRefillTower)){
                    towerWeAreUsing = rc.senseRobotAtLocation(Memory.nearbyRefillTower);
                } else {
                    Memory.nearbyRefillTower = Memory.nearbyRefillTower == null? Memory.fallbackPaintRefillTower : Memory.nearbyRefillTower;
                    //return false;
                }

                System.out.println("[attRfl]: nbyTwr: " + Memory.nearbyRefillTower);
                // if ((towerWeAreUsing.getPaintAmount() > 0 || towerWeAreUsing.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) && !rc.canTransferPaint(Memory.nearbyRefillTower, -1)) {
                if (rc.isMovementReady() && distance > 2) {
                    if (tryToSafelyMove){
                        if (Navigation.bugNavMopperScaredyCat(rc, Memory.nearbyRefillTower)){
                            rc.setIndicatorString("moving to refill only ally!");
                            return true;
                        }
                        else if (Navigation.bugNavAvoidEnemy(rc, Memory.nearbyRefillTower)){
                            rc.setIndicatorString("Moving to refill avoid enemy!");
                            return true;
                        }
                        else if (Navigation.weightedBugNav(rc, Memory.nearbyRefillTower)){
                            rc.setIndicatorString("Moving to refill zero restrictions!");
                            return true;
                        }
                        else {
                            rc.setIndicatorString("failed to move to refill!");
                        }
                    } else {
                        if (Navigation.weightedBugNav(rc, Memory.nearbyRefillTower)){
                            rc.setIndicatorString("Moving to refill!");
                            return true;
                        } else {
                            rc.setIndicatorString("failed to move to refill!");
                        }
                    }

                }
                /*} else { */

                if (towerWeAreUsing == null) return true;

                int transferAmount;
                if (!overrideRefill){
                    transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), towerWeAreUsing.getPaintAmount());
                } else {
                    transferAmount = Math.min(50, towerWeAreUsing.getPaintAmount());
                }

                if (rc.canTransferPaint(towerWeAreUsing.getLocation(), -transferAmount)) {
                    rc.transferPaint(towerWeAreUsing.getLocation(), -transferAmount);                    }
                if (towerWeAreUsing.getPaintAmount() < 50 && towerWeAreUsing.getType() != UnitType.LEVEL_ONE_PAINT_TOWER) {
                    System.out.println("fdsfsafsd <<><><><><<><><><><<><S");
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
                }
                overrideRefill = false;
                return false;
                // }
                // System.out.println("failed refil");
            }
            else {
                overrideRefill = false;
            }
        }

        return false;
    }


    /**
     * Scans for nearby towers and updates the current designated refill tower if it should. Meant to run last.
     * @param rc robot controller
     */
    public static void scanRefillTower(RobotController rc) throws GameActionException {
        RobotInfo newTower = null;
        RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo ri : ris) {
            if (ri.getType().isTowerType()) {
                if (ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER /*&& ri.getPaintAmount() > 50   try to keep paint tower? */ ) {
                    Memory.fallbackPaintRefillTower = ri.getLocation();
                    newTower = ri;
                } else if (newTower == null) {
                    // TODO: what if we only refill from money towers if there low enough that they cant contribute more units?
                    if (ri.getPaintAmount() > 50) {
                        newTower = ri;
                    }
                }
            }
        }

        if (newTower != null) {
            Memory.nearbyRefillTower = newTower.getLocation();
        }
    }

    public static boolean canAttackSafely(RobotController rc, MapLocation loc) throws GameActionException {
        if (rc.getPaint() <= 5) return false;
        return rc.canAttack(loc);
    }
}
