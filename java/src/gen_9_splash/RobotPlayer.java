package gen_9_splash;

import battlecode.common.*;

public class RobotPlayer {


    static int turnCount = 0;

    static RobotInfo nearbyRefillTower;
    static MapLocation spawnTile;

    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws GameActionException {
        Navigation.spawnLocation = rc.getLocation();
        Navigation.wanderTarget = Navigation.spawnLocation;

        spawnTile = rc.getLocation();

//        if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) {
//            Tower.spawnCounter = 1;
//        }

        while (true) {
            turnCount += 1;  // We have now been alive for one more turn!

            runGeneric(rc);

            // Try/catch blocks stop unhandled exceptions, which cause your robot to explode.
            try {
                switch (rc.getType()){
                    case SOLDIER: Soldier.runSoldier(rc); break;
                    case MOPPER: Mopper.runMopper(rc); break;
                    case SPLASHER: Splasher.runSplasher(rc); break;
                    default: Tower.runTower(rc); break;
                    }
                }
             catch (GameActionException e) {

                System.out.println("GameActionException");
                e.printStackTrace();


                System.out.println("Exception");
                e.printStackTrace();

            } finally {

                Clock.yield();
            }

        }

    }

    public static boolean attemptRefillMopperEdition(RobotController rc) throws GameActionException {
        if (nearbyRefillTower != null) {
//            System.out.println("I KNOW A TOWERR");
            int distance = rc.getLocation().distanceSquaredTo(nearbyRefillTower.getLocation());
//            int minimumCapacity = distance > 50 ?
            if (rc.getPaint() > rc.getType().paintCapacity / 2) {
//                System.out.println(nearbyRefillTower.getID() + " " + nearbyRefillTower.);
                if (rc.canSenseLocation(nearbyRefillTower.getLocation())){
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                }
                if (nearbyRefillTower.getPaintAmount() > 0 && !rc.canTransferPaint(nearbyRefillTower.getLocation(), 1)) {
                    if (rc.isMovementReady() && distance > 2) {
                        if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())) {
                            rc.setIndicatorString("Moving to refill!");
                            System.out.println("Moving to refill!");
                            return true;
                        } else {
                            rc.setIndicatorString("Failed to move to refill!");
                            System.out.println("Failed to move to refill!");
                        }
//                        Direction dir = rc.getLocation().directionTo(nearbyRefillTower.getLocation());
//                        if (rc.canMove(dir)) {
//                            rc.move(dir);
//                            return true;
//                        }
                    } else {
                        return true;
                    }
                } else {
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    int transferAmount = Math.min(nearbyRefillTower.getType().paintCapacity - nearbyRefillTower.getPaintAmount(), rc.getPaint()-10);
                    if (rc.canTransferPaint(nearbyRefillTower.getLocation(), transferAmount)) {
                        rc.transferPaint(nearbyRefillTower.getLocation(), transferAmount);

                    }
                    if (nearbyRefillTower.getPaintAmount() > 900) {
                        nearbyRefillTower = null;
                    }
                    return true;
                }
                System.out.println("failed refil");

            }
        }
//        if (nearbyRefillTower == null) {
//            System.out.println("AHH");
//        }
//        System.out.println(nearbyRefillTower == null);
        return false;
    }

    public static boolean attemptRefill(RobotController rc) throws GameActionException {
        if (nearbyRefillTower != null) {
//            System.out.println("I KNOW A TOWERR");
            int distance = rc.getLocation().distanceSquaredTo(nearbyRefillTower.getLocation());
//            int minimumCapacity = distance > 50 ?
            if (rc.getPaint() < rc.getType().paintCapacity / 4) {
//                System.out.println(nearbyRefillTower.getID() + " " + nearbyRefillTower.);
                if (rc.canSenseLocation(nearbyRefillTower.getLocation())){
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                }
                if (nearbyRefillTower.getPaintAmount() > 0 && !rc.canTransferPaint(nearbyRefillTower.getLocation(), -1)) {
                    if (rc.isMovementReady() && distance > 2) {
                        if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())) {
                            rc.setIndicatorString("Moving to refill!");
                            System.out.println("Moving to refill!");
                            return true;
                        } else {
                            rc.setIndicatorString("Failed to move to refill!");
                            System.out.println("Failed to move to refill!");
                        }
//                        Direction dir = rc.getLocation().directionTo(nearbyRefillTower.getLocation());
//                        if (rc.canMove(dir)) {
//                            rc.move(dir);
//                            return true;
//                        }
                    } else {
                        return true;
                    }
                } else {
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    int transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), nearbyRefillTower.getPaintAmount());
                    if (rc.canTransferPaint(nearbyRefillTower.getLocation(), -transferAmount)) {
                        rc.transferPaint(nearbyRefillTower.getLocation(), -transferAmount);

                    }
                    if (nearbyRefillTower.getPaintAmount() < 50) {
                        nearbyRefillTower = null;
                    }
                    return true;
                }
                System.out.println("failed refil");

            }
        }
//        if (nearbyRefillTower == null) {
//            System.out.println("AHH");
//        }
//        System.out.println(nearbyRefillTower == null);
        return false;
    }

    public static void scanRefillTower(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        RobotInfo newTower = null;
        for (MapInfo mapInfo : nearbyTiles) {
            if (mapInfo.hasRuin() && rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
                RobotInfo ri = rc.senseRobotAtLocation(mapInfo.getMapLocation());
                if (ri.getTeam() == rc.getTeam() && ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER && ri.getPaintAmount() > 50) {
                    newTower = ri;
                } else if (newTower == null && ri.getTeam() == rc.getTeam()) {
                    if (ri.getPaintAmount() > 50) {
                        newTower = ri;
                    }
                }
            }
        }

        if (newTower != null) {
            nearbyRefillTower = newTower;
        }
//        else if {
//            nearbyRefillTower;
//        }
    }


    public static void runGeneric (RobotController rc) throws GameActionException {
    }


    public static void updateEnemyRobots(RobotController rc) throws GameActionException{
        // Sensing methods can be passed in a radius of -1 to automatically 
        // use the largest possible value.
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0){
            rc.setIndicatorString("There are nearby enemy robots! Scary!");
            // Save an array of locations with enemy robots in them for possible future use.
            MapLocation[] enemyLocations = new MapLocation[enemyRobots.length];
            for (int i = 0; i < enemyRobots.length; i++){
                enemyLocations[i] = enemyRobots[i].getLocation();
            }
            RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
            // Occasionally try to tell nearby allies how many enemy robots we see.
            if (rc.getRoundNum() % 20 == 0){
                for (RobotInfo ally : allyRobots){
                    if (rc.canSendMessage(ally.location, enemyRobots.length)){
                        rc.sendMessage(ally.location, enemyRobots.length);
                    }
                }
            }
        }
    }
}
