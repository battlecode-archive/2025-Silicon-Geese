package splashers_v0_1;

import battlecode.common.*;

public class RobotPlayer {

    static int turnCount = 0;

    static RobotInfo nearbyRefillTower;

    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws GameActionException {
        Navigation.spawnLocation = rc.getLocation();
        Navigation.wanderTarget = Navigation.spawnLocation;

        if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) {
            Tower.spawnCounter = 1;
        }

        while (true) {
            turnCount += 1;  // We have now been alive for one more turn!

            runGeneric(rc);

            // Try/catch blocks stop unhandled exceptions, which cause your robot to explode.
            try {
                switch (rc.getType()){
                    case SOLDIER: Soldier.runSoldier(rc); break;
                    case MOPPER: Mopper.runMopper(rc); break;
                    case SPLASHER:
                        Splasher.initSplasher(rc);
                        Splasher.runSplasher(rc);
                        break;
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

    public static boolean attemptRefill(RobotController rc) throws GameActionException {
        if (nearbyRefillTower != null) {
            System.out.println("I KNOW A TOWERR");
            if (rc.getPaint() < rc.getType().paintCapacity / 4) {
//                System.out.println(nearbyRefillTower.getID() + " " + nearbyRefillTower.);
                if (!rc.canTransferPaint(nearbyRefillTower.getLocation(), -1)) {
                    if (rc.isMovementReady() && rc.getLocation().distanceSquaredTo(nearbyRefillTower.getLocation()) > 2) {
                        if (Navigation.bugNav(rc, nearbyRefillTower.getLocation())) {
                            return true;
                        }
//                        Direction dir = rc.getLocation().directionTo(nearbyRefillTower.getLocation());
//                        if (rc.canMove(dir)) {
//                            rc.move(dir);
//                            return true;
//                        }
                    }
                } else {
                    nearbyRefillTower = rc.senseRobotAtLocation(nearbyRefillTower.getLocation());
                    int transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), nearbyRefillTower.getPaintAmount());
                    rc.transferPaint(nearbyRefillTower.getLocation(), -transferAmount);
                    if (nearbyRefillTower.getPaintAmount() < 50) {
                        nearbyRefillTower = null;
                    }
                    return true;
                }
            }
        }
        return false;
    }

    public static void scanRefillTower(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        if (turnCount % 1 == 0) {
            for (MapInfo mapInfo : nearbyTiles) {
                if (mapInfo.hasRuin() && rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
                    RobotInfo ri = rc.senseRobotAtLocation(mapInfo.getMapLocation());
                    if (ri.getTeam() == rc.getTeam() && ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER && ri.getPaintAmount() > 50) {
                        nearbyRefillTower = ri;
                        return;
                    } else if (nearbyRefillTower == null && ri.getTeam() == rc.getTeam()) {
                        if (ri.getPaintAmount() > 50) {
                            nearbyRefillTower = ri;
                        }
                    } else {
                        nearbyRefillTower = null;
                    }
                }
            }
        }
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
