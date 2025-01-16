package generation_7_w_splashers;

import battlecode.common.*;

public class Tower {
    static int spawnCounter = 0;
    public static void runTower(RobotController rc) throws GameActionException {
        // Pick a direction to build in.
        Direction dir = Parameters.directions[Parameters.rng.nextInt(Parameters.directions.length)];
        MapLocation nextLoc = rc.getLocation().add(dir);
        // Pick a random robot type to build.

        int robotType = spawnCounter % 5;

        // how to spend resources at a given time?
        // for now save until enough for tower

        // spawn order
        if (rc.getRoundNum() < 30) {
            if (rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            }
        } else if (rc.getNumberTowers() > 4){
            if ((robotType == 0 || robotType == 2) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
                // assign random initial direction
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            } else if ((robotType == 1) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextLoc);
                System.out.println("BUILT A MOPPER");
                spawnCounter += 1;
            } else if ((robotType == 3 || robotType == 4) && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        }

        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            System.out.println("Tower received message: '#" + m.getSenderID() + " " + m.getBytes());
        }

        // TODO: can we attack other bots?

//        if (rc.senseNearbyRobots(-1, Team.B).length > 0) {
//        }
        rc.attack(null);
    }
}
