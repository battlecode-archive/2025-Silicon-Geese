package gen_o1;

import battlecode.common.*;

import static gen_o1.GenericTowerType.PAINT;

public class RobotPlayer {

    static int turnCount = 0;

    public static boolean refilling;

    // if soldier builds a tower, why not request a refill immediately?
    public static boolean overrideRefill;

    public static void run(RobotController rc) throws GameActionException {
        //update globals to make more efficient spaghetti code
        Global.roundNumber = rc.getRoundNum();
        Global.chipCount = rc.getMoney();

        // for initializers (they run once only in the beginning)
        if (turnCount < 1){
            Global.initializeGlobalsAndNav(rc);
            WanderNodes.init(rc.getMapWidth(), rc.getMapHeight());
            Tuning.setBehavior(rc);

            switch (rc.getType()){
                case SPLASHER:
                    Splasher.initSplasher(rc); break;
                case SOLDIER:
                    Soldier.initSoldier(rc); break;
                case MOPPER:
                    Mopper.initMopper(rc); break;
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
        if (rc.getPaint() >= paintRefillStopper) {
            rc.setIndicatorString("68");
            refilling = false;
            return false;
        }

        if (Memory.nearbyRefillTowerLocation == null && Memory.fallbackPaintRefillTowerLocation != null) {
            Memory.nearbyRefillTowerLocation = Memory.fallbackPaintRefillTowerLocation;
            Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
        } else if (Memory.nearbyRefillTowerLocation == null) {
            refilling = false;
            rc.setIndicatorString("78");

            return false;
        }

        int distance = rc.getLocation().distanceSquaredTo(Memory.nearbyRefillTowerLocation);

        if (refilling || rc.getPaint() < paintRefillTrigger || (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {
            rc.setIndicatorString("Trying refill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
            if (rc.canSenseLocation(Memory.nearbyRefillTowerLocation)){
                if (rc.canSenseRobotAtLocation(Memory.nearbyRefillTowerLocation)){
                    Memory.nearbyRefillTower = rc.senseRobotAtLocation(Memory.nearbyRefillTowerLocation);
                    Memory.nearbyRefillTowerLocation = Memory.nearbyRefillTower.getLocation();
                } else {
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
                    Memory.nearbyRefillTowerLocation = Memory.fallbackPaintRefillTowerLocation;

                    // senseRobot here failed,
                    if (Memory.nearbyRefillTowerLocation != null && rc.canSenseLocation(Memory.nearbyRefillTowerLocation) && !rc.canSenseRobotAtLocation(Memory.nearbyRefillTowerLocation)) {
                        System.out.println("RIP TOWER... " + Memory.nearbyRefillTowerLocation);
                        Memory.nearbyRefillTower = null;
                        Memory.nearbyRefillTowerLocation = null;
                    }

                    refilling = false;
                    return false;
                }
            }
            if (rc.isMovementReady() && distance > 2) {
                if (tryToSafelyMove){
                    Navigation.weightedBugNav_wrapper(
                            rc, Memory.nearbyRefillTowerLocation, Global.normalPathfindParams,
                            true, "attRfl: can move + dist>2 + YES safeMove"
                    );

                    refilling = true;
                    rc.setIndicatorString("114");

                    return true;
                } else {

                    boolean bugNavResult = Navigation.weightedBugNav_wrapper(
                            rc, Memory.nearbyRefillTowerLocation, Global.normalPathfindParams,
                            false, "attRfl: can move + dist>2 + NO SafeMove"
                    );

                    if (bugNavResult) {
                        rc.setIndicatorString("Moving to refill!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                        refilling = true;
                        rc.setIndicatorString("128");

                        return true;
                    }
                }
                rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
            }
            else if (!rc.isMovementReady() && distance > 2){
                refilling = true;
                rc.setIndicatorString("137");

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
                Navigation.weightedBugNav_wrapper(
                        rc, bee, Global.normalPathfindParams, true, "attRefill: bobbing (close to refill)"
                );

                if (Memory.nearbyRefillTower.getPaintAmount() < 50 && Memory.nearbyRefillTower.getType() != UnitType.LEVEL_ONE_PAINT_TOWER) {
                    Memory.nearbyRefillTowerLocation = Memory.fallbackPaintRefillTowerLocation == null ? null : Memory.fallbackPaintRefillTowerLocation;
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower == null ? null : Memory.fallbackPaintRefillTower;
                }


                overrideRefill = false;

                if (rc.getPaint() > paintRefillStopper || (Memory.nearbyRefillTower != null && Memory.nearbyRefillTower.getPaintAmount() < 20)){ // try again later cuh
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
     * @throws GameActionException brkoe
     */
    public static void scanRefillTower(RobotController rc) throws GameActionException {
        RobotInfo newTower = null;
        RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo ri : ris) {
            if (ri.getType().isTowerType()) {
                if (ri.getTeam() == rc.getTeam() && Util.specificToGenericTowerType(ri.getType()) == PAINT /*&& ri.getPaintAmount() > 50   try to keep paint tower? */ ) {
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


    //Fuck this too many statements to go through
    public static boolean attemptMopperRefill(RobotController rc, int paintRefillTrigger, int paintRefillStopper, boolean tryToSafelyMove) throws GameActionException {
        if (rc.getPaint() >= paintRefillStopper) {
            refilling = false;
            return false;
        }

        if (Memory.nearbyRefillTowerLocation == null && Memory.fallbackPaintRefillTowerLocation != null) {
            Memory.nearbyRefillTowerLocation = Memory.fallbackPaintRefillTowerLocation;
            Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
        } else if (Memory.nearbyRefillTowerLocation == null) {
            refilling = false;
            return false;
        }

        int distance = rc.getLocation().distanceSquaredTo(Memory.nearbyRefillTowerLocation);

        if (refilling || rc.getPaint() < paintRefillTrigger || (overrideRefill && rc.getPaint() < rc.getType().paintCapacity / 2)) {
            rc.setIndicatorString("Trying refill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
            if (rc.canSenseLocation(Memory.nearbyRefillTowerLocation)){
                if (rc.canSenseRobotAtLocation(Memory.nearbyRefillTowerLocation)){
                    Memory.nearbyRefillTower = rc.senseRobotAtLocation(Memory.nearbyRefillTowerLocation);
                } else {
                    Memory.nearbyRefillTower = Memory.fallbackPaintRefillTower;
                    rc.setIndicatorString("nearbyRefillTower gone!");
                    refilling = true;
                    return true;
                }
            }
            if (rc.isMovementReady() && distance > 2) {
                if (tryToSafelyMove){

                    Navigation.weightedBugNav_wrapper(
                            rc, Memory.nearbyRefillTowerLocation,
                            Global.mopperWanderPathfindParams, true,
                            "mopperRfl: can move + dist>2 + YES SafeMove"
                    );

                    refilling = true;
                    return true;

                } else {

                    boolean bugNavResult = Navigation.weightedBugNav_wrapper(
                            rc, Memory.nearbyRefillTowerLocation, Global.mopperWanderPathfindParams,
                            false, "mopperRfl: can move + dist>2 + NO SafeMove"
                    );

                    if (bugNavResult) {
                        rc.setIndicatorString("Moving to refill!");
                        rc.setIndicatorString("REfill " + Memory.nearbyRefillTowerLocation + " " + Memory.fallbackPaintRefillTowerLocation);
                        refilling = true;
                        return true;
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

                Navigation.weightedBugNav_wrapper(
                        rc, bee, Global.mopperWanderPathfindParams, true, "mopperRfl: bobbing (close to refill)"
                );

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


}