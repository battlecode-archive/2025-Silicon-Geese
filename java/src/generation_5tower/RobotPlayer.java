package generation_5tower;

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






}
