package generation_5;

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


    public static void attemptRefill(RobotController rc) throws GameActionException {

    }

    public static void scanRefillTower(RobotController rc) throws GameActionException {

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
