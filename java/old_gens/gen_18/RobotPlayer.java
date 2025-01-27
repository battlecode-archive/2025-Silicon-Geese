package gen_18;

import battlecode.common.*;

public class RobotPlayer {

    static int turnCount = 0;

    public static boolean refilling;

    // if soldier builds a tower, why not request a refill immediately?
    public static boolean overrideRefill;



    public static void run(RobotController rc) throws GameActionException {

//        if (rc.getRoundNum() > 10) rc.resign();

        // for initializers (they run once only in the beginning)
        if (turnCount < 1){
            Global.mapCenter = new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2);
            Global.mapSize = rc.getMapHeight()*rc.getMapWidth();
            Navigation.spawnLocation = rc.getLocation();
            Navigation.wanderTarget = Navigation.spawnLocation;

            // offset srp creation based on spawn quadrant?
//            if (Navigation.spawnLocation.x > Global.mapCenter.x){
//                if ((rc.getMapWidth()-1)%4!=2){
//                    Global.srpXOffset = 0;
//                }
//            }
//            else {
//                Global.srpXOffset = 2;
//            }
//
//            if (Navigation.spawnLocation.y > Global.mapCenter.y){
//                if ((rc.getMapHeight()-1)%4!=2){
//                    Global.srpYOffset = 0;
//                }
//            }
//            else {
//                Global.srpYOffset = 2;
//            }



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
        if (rc.getPaint() >= paintRefillStopper || Memory.nearbyRefillTowerLocation == null){
            refilling = false;
            return false;
        }

        int distance = rc.getLocation().distanceSquaredTo(Memory.nearbyRefillTowerLocation);

        if (refilling || rc.getPaint() < paintRefillTrigger || (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {
//                rc.setIndicatorString("Trying refill " + nearbyRefillTower.getLocation().toString());
            if (rc.canSenseLocation(Memory.nearbyRefillTowerLocation)){
                if (rc.canSenseRobotAtLocation(Memory.nearbyRefillTowerLocation)){
                    Memory.nearbyRefillTower = rc.senseRobotAtLocation(Memory.nearbyRefillTowerLocation);
                } else {
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
                    Memory.nearbyRefillTowerLocation = Memory.nearbyRefillTowerLocation;
//                        rc.setIndicatorString("nearbyRefillTower gone!");
                    refilling = false;
                    return false;
                }
            }
            if (rc.isMovementReady() && distance > 2) {
                if (tryToSafelyMove){
                    if (Navigation.bugNavMopperScaredyCat(rc, Memory.nearbyRefillTowerLocation)){
//                        rc.setIndicatorString("moving to refill only ally!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);

                        refilling = true;
                        return true;
                    }
                    else if (Navigation.bugNavAvoidEnemy(rc, Memory.nearbyRefillTowerLocation)){
//                        rc.setIndicatorString("Moving to refill avoid enemy!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                        refilling = true;
                        return true;
                    }
                    else if (Navigation.bugNav(rc, Memory.nearbyRefillTowerLocation)){
//                        rc.setIndicatorString("Moving to refill zero restrictions!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                        refilling = true;
                        return true;
                    }
                    else {
//                        rc.setIndicatorString("failed to move to refill!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                    }
                } else {
                    if (Navigation.bugNav(rc, Memory.nearbyRefillTowerLocation)){
//                         rc.setIndicatorString("Moving to refill!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                        refilling = true;
                         return true;
                    } else {
//                        rc.setIndicatorString("failed to move to refill!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                    }
                }
                rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
            }
            else if (!rc.isMovementReady() && distance > 2){
                refilling = true;
                return true;
            }
            else {
                Memory.nearbyRefillTower = rc.senseRobotAtLocation(Memory.nearbyRefillTowerLocation);
                int transferAmount;
                if (!overrideRefill){
                    transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), Memory.nearbyRefillTower.getPaintAmount());
                } else {
                    transferAmount = Math.min(50, Memory.nearbyRefillTower.getPaintAmount());
                }

                if (rc.canTransferPaint(Memory.nearbyRefillTowerLocation, -transferAmount)) {
                    rc.transferPaint(Memory.nearbyRefillTowerLocation, -transferAmount);
                }

                MapLocation bee = rc.getLocation().subtract(rc.getLocation().directionTo(Memory.nearbyRefillTowerLocation));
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

                if (Memory.nearbyRefillTower.getPaintAmount() < 50 && Memory.nearbyRefillTower.getType() != UnitType.LEVEL_ONE_PAINT_TOWER) {
                    Memory.nearbyRefillTowerLocation = Memory.fallbackPaintRefillTowerLocation == null ? null : Memory.fallbackPaintRefillTowerLocation;
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower == null ? null : Memory.fallbackPaintRefillTower;
                }


                overrideRefill = false;

                if (rc.getPaint() > paintRefillStopper){
                    refilling = false;
                }

                return false;
            }
//                System.out.println("failed refil");
        }
        else {
            refilling = false;
            overrideRefill = false;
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
        RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo ri : ris) {
            if (ri.getType().isTowerType()) {
                if (ri.getTeam() == rc.getTeam() && ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER /*&& ri.getPaintAmount() > 50   try to keep paint tower? */ ) {
                    Memory.fallbackPaintRefillTowerLocation = ri.getLocation();
                    Memory.fallbackPaintRefillTower = ri;
                    newTower = ri;
                }
                else if (newTower == null && ri.getTeam() == rc.getTeam()) {
                    // TODO: what if we only refill from money towers if they're low enough that they cant contribute more units?
                    if (ri.getPaintAmount() > 50) {
                        newTower = ri;
                    }
                }
            }
        }

        if (newTower != null) {
            Memory.nearbyRefillTowerLocation = newTower.getLocation();
            Memory.nearbyRefillTower = newTower;
        }
    }

    public static boolean canAttackSafely(RobotController rc, MapLocation loc) throws GameActionException {
        if (rc.getPaint() <= Global.attackPaintThreshold) return false;
        return rc.canAttack(loc);
    }

}
